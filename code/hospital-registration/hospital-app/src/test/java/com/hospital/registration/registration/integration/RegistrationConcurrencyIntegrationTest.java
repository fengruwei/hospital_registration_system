package com.hospital.registration.registration.integration;

import com.hospital.registration.auth.infrastructure.security.JwtUtil;
import com.hospital.registration.common.api.Result;
import com.hospital.registration.common.enums.PaymentStatus;
import com.hospital.registration.common.enums.RegStatus;
import com.hospital.registration.common.enums.ScheduleStatus;
import com.hospital.registration.common.enums.SourceStatus;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.testcontainers.containers.GenericContainer;
import org.testcontainers.containers.MySQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.utility.DockerImageName;
import org.testcontainers.containers.wait.strategy.Wait;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * 号源并发抢占集成测试。
 */
@Testcontainers(disabledWithoutDocker = true)
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class RegistrationConcurrencyIntegrationTest {

    private static final int REQUEST_COUNT = 100;
    private static final long PATIENT_USER_ID = 4L;

    @Container
    private static final MySQLContainer<?> MYSQL =
            new MySQLContainer<>(DockerImageName.parse("mysql:8.0"))
                    .withDatabaseName("hospital_test")
                    .withUsername("test")
                    .withPassword("test");

    @Container
    private static final GenericContainer<?> REDIS =
            new GenericContainer<>(DockerImageName.parse("redis:7-alpine"))
                    .withExposedPorts(6379)
                    .withCommand("redis-server", "--save", "", "--appendonly", "no")
                    .waitingFor(Wait.forListeningPort());

    @DynamicPropertySource
    static void registerContainerProperties(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", MYSQL::getJdbcUrl);
        registry.add("spring.datasource.username", MYSQL::getUsername);
        registry.add("spring.datasource.password", MYSQL::getPassword);
        registry.add("spring.data.redis.host", REDIS::getHost);
        registry.add("spring.data.redis.port", () -> REDIS.getMappedPort(6379));
        registry.add("spring.task.scheduling.enabled", () -> false);
    }

    @LocalServerPort
    private int port;

    @Autowired
    private TestRestTemplate restTemplate;

    @Autowired
    private JwtUtil jwtUtil;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    private Long scheduleId;
    private final List<Long> tempUserIds = new ArrayList<>();

    @AfterEach
    void cleanUp() {
        if (scheduleId == null) {
            return;
        }
        jdbcTemplate.update(
                "DELETE FROM t_payment WHERE registration_id IN " +
                        "(SELECT id FROM t_registration WHERE schedule_id = ?)",
                scheduleId);
        jdbcTemplate.update("DELETE FROM t_registration WHERE schedule_id = ?", scheduleId);
        jdbcTemplate.update("DELETE FROM t_source WHERE schedule_id = ?", scheduleId);
        jdbcTemplate.update("DELETE FROM t_schedule WHERE id = ?", scheduleId);
        scheduleId = null;
        for (Long userId : tempUserIds) {
            jdbcTemplate.update("DELETE FROM t_user_role WHERE user_id = ?", userId);
            jdbcTemplate.update("DELETE FROM t_user WHERE id = ?", userId);
        }
        tempUserIds.clear();
    }

    @Test
    @DisplayName("100 个并发请求抢 1 个号源时仅成功 1 个")
    void create_withOneHundredConcurrentRequests_singleSource() throws Exception {
        runConcurrentRegistration(1);
    }

    @Test
    @DisplayName("100 个并发请求抢 5 个号源时仅成功 5 个")
    void create_withOneHundredConcurrentRequests_multipleSources() throws Exception {
        runConcurrentRegistration(5);
    }

    private void runConcurrentRegistration(int totalSources) throws Exception {
        scheduleId = createSchedule(totalSources);
        List<Long> patientIds = createPatients(REQUEST_COUNT);

        ExecutorService executor = Executors.newFixedThreadPool(REQUEST_COUNT);
        CountDownLatch ready = new CountDownLatch(REQUEST_COUNT);
        CountDownLatch start = new CountDownLatch(1);
        List<Future<Integer>> futures = new ArrayList<>(REQUEST_COUNT);
        try {
            for (int i = 0; i < REQUEST_COUNT; i++) {
                int index = i;
                futures.add(executor.submit(() -> {
                    ready.countDown();
                    start.await();
                    String patientToken = jwtUtil.generate(
                            patientIds.get(index),
                            "patient_concurrent_" + index,
                            List.of("PATIENT"));
                    return createRegistration(
                            patientToken, scheduleId, "idem-" + UUID.randomUUID());
                }));
            }
            assertTrue(ready.await(10, TimeUnit.SECONDS), "并发请求线程未全部就绪");
            start.countDown();

            long successCount = 0;
            for (Future<Integer> future : futures) {
                if (future.get(30, TimeUnit.SECONDS) == 0) {
                    successCount++;
                }
            }
            assertEquals(totalSources, successCount);
        } finally {
            executor.shutdownNow();
        }

        Integer registrationCount = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM t_registration WHERE schedule_id = ?",
                Integer.class, scheduleId);
        Integer distinctSourceCount = jdbcTemplate.queryForObject(
                "SELECT COUNT(DISTINCT source_id) FROM t_registration WHERE schedule_id = ?",
                Integer.class, scheduleId);
        Integer availableCount = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM t_source WHERE schedule_id = ? AND status = ?",
                Integer.class, scheduleId, SourceStatus.AVAILABLE.getCode());

        assertEquals(totalSources, registrationCount);
        assertEquals(totalSources, distinctSourceCount);
        assertEquals(0, availableCount);
    }

    @Test
    @DisplayName("同一患者并发提交多个不同幂等键时只生成一条有效预约")
    void create_samePatientConcurrentRequests_onlyOneRegistration() throws Exception {
        scheduleId = createSchedule(5);
        String token = jwtUtil.generate(
                PATIENT_USER_ID, "patient_zhang", List.of("PATIENT"));

        ExecutorService executor = Executors.newFixedThreadPool(REQUEST_COUNT);
        CountDownLatch ready = new CountDownLatch(REQUEST_COUNT);
        CountDownLatch start = new CountDownLatch(1);
        List<Future<Integer>> futures = new ArrayList<>(REQUEST_COUNT);
        try {
            for (int i = 0; i < REQUEST_COUNT; i++) {
                futures.add(executor.submit(() -> {
                    ready.countDown();
                    start.await();
                    return createRegistration(
                            token, scheduleId, "idem-" + UUID.randomUUID());
                }));
            }
            assertTrue(ready.await(10, TimeUnit.SECONDS), "并发请求线程未全部就绪");
            start.countDown();
            for (Future<Integer> future : futures) {
                future.get(30, TimeUnit.SECONDS);
            }
        } finally {
            executor.shutdownNow();
        }

        Integer registrationCount = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM t_registration WHERE schedule_id = ?",
                Integer.class, scheduleId);
        Integer availableCount = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM t_source WHERE schedule_id = ? AND status = ?",
                Integer.class, scheduleId, SourceStatus.AVAILABLE.getCode());

        assertEquals(1, registrationCount);
        assertEquals(4, availableCount);
    }

    @Test
    @DisplayName("支付成功占用号源，取消后退款并释放号源")
    void paymentAndCancel_closesSourcePaymentAndReleases() {
        scheduleId = createSchedule(1);
        String token = jwtUtil.generate(
                PATIENT_USER_ID, "patient_zhang", List.of("PATIENT"));
        ResponseEntity<Result> created = createRegistrationResponse(
                token, scheduleId, "idem-" + UUID.randomUUID());
        assertEquals(0, created.getBody().getCode());
        @SuppressWarnings("unchecked")
        Map<String, Object> data = (Map<String, Object>) created.getBody().getData();
        Long registrationId = ((Number) data.get("id")).longValue();
        String orderNo = (String) data.get("orderNo");

        Integer locked = jdbcTemplate.queryForObject(
                "SELECT status FROM t_source WHERE schedule_id = ?",
                Integer.class, scheduleId);
        assertEquals(SourceStatus.LOCKED.getCode(), locked);

        HttpHeaders payHeaders = headers(token);
        ResponseEntity<Result> paid = restTemplate.exchange(
                url("/api/registration/pay?orderNo=" + orderNo),
                HttpMethod.POST,
                new HttpEntity<>(payHeaders),
                Result.class);
        assertEquals(0, paid.getBody().getCode());
        assertEquals(SourceStatus.OCCUPIED.getCode(), jdbcTemplate.queryForObject(
                "SELECT status FROM t_source WHERE schedule_id = ?",
                Integer.class, scheduleId));
        assertEquals(PaymentStatus.SUCCESS.getCode(), jdbcTemplate.queryForObject(
                "SELECT status FROM t_payment WHERE registration_id = ?",
                Integer.class, registrationId));

        ResponseEntity<Result> cancelled = restTemplate.exchange(
                url("/api/registration/cancel/" + registrationId),
                HttpMethod.POST,
                new HttpEntity<>(headers(token)),
                Result.class);
        assertEquals(0, cancelled.getBody().getCode());
        assertEquals(SourceStatus.AVAILABLE.getCode(), jdbcTemplate.queryForObject(
                "SELECT status FROM t_source WHERE schedule_id = ?",
                Integer.class, scheduleId));
        assertEquals(PaymentStatus.REFUNDED.getCode(), jdbcTemplate.queryForObject(
                "SELECT status FROM t_payment WHERE registration_id = ?",
                Integer.class, registrationId));
        assertNotNull(jdbcTemplate.queryForObject(
                "SELECT refund_time FROM t_payment WHERE registration_id = ?",
                java.time.LocalDateTime.class, registrationId));
        assertEquals(RegStatus.CANCELLED.getCode(), jdbcTemplate.queryForObject(
                "SELECT status FROM t_registration WHERE id = ?",
                Integer.class, registrationId));
    }

    @Test
    @DisplayName("匿名请求返回 401，患者访问管理员接口返回 403")
    void security_enforcesAuthenticationAndRole() {
        ResponseEntity<String> anonymous = restTemplate.getForEntity(
                url("/api/admin/depts"), String.class);
        assertEquals(401, anonymous.getStatusCode().value());

        String patientToken = jwtUtil.generate(
                PATIENT_USER_ID, "patient_zhang", List.of("PATIENT"));
        HttpHeaders headers = new HttpHeaders();
        headers.setBearerAuth(patientToken);
        ResponseEntity<String> forbidden = restTemplate.exchange(
                url("/api/admin/depts"),
                HttpMethod.GET,
                new HttpEntity<>(headers),
                String.class);
        assertEquals(403, forbidden.getStatusCode().value());
    }

    @Test
    @DisplayName("RBAC 权限码缺失时管理员角色也不能访问受保护接口")
    void security_enforcesPermissionCode() {
        String permissionlessAdmin = jwtUtil.generate(
                9999L, "admin_without_permissions", List.of("ADMIN"));
        HttpHeaders headers = new HttpHeaders();
        headers.setBearerAuth(permissionlessAdmin);

        ResponseEntity<String> forbidden = restTemplate.exchange(
                url("/api/admin/system-configs"),
                HttpMethod.GET,
                new HttpEntity<>(headers),
                String.class);

        assertEquals(403, forbidden.getStatusCode().value());
    }

    private Long createSchedule(int totalSources) {
        jdbcTemplate.update(
                "INSERT INTO t_schedule " +
                        "(dept_id, doctor_id, work_date, period, total_num, reg_fee, status) " +
                        "VALUES (?, ?, ?, ?, ?, ?, ?)",
                1L, 1L, LocalDate.now().plusDays(30), 1, totalSources, 20.00,
                ScheduleStatus.NORMAL.getCode());
        Long createdScheduleId = jdbcTemplate.queryForObject(
                "SELECT LAST_INSERT_ID()", Long.class);
        for (int sourceNo = 1; sourceNo <= totalSources; sourceNo++) {
            jdbcTemplate.update(
                    "INSERT INTO t_source (schedule_id, source_no, status) VALUES (?, ?, ?)",
                    createdScheduleId, sourceNo, SourceStatus.AVAILABLE.getCode());
        }
        return createdScheduleId;
    }

    private List<Long> createPatients(int count) {
        List<Long> ids = new ArrayList<>(count);
        for (int i = 0; i < count; i++) {
            jdbcTemplate.update(
                    "INSERT INTO t_user " +
                            "(username, password, real_name, user_type, status) " +
                            "VALUES (?, ?, ?, 0, 1)",
                    "load_patient_" + scheduleId + "_" + i,
                    "$2a$10$rvDTpspt1SoW8anBueLUGOFf9P5LSPHAAJ/Y2zHu6UdQLSJJSf2Q2",
                    "并发患者" + i);
            Long userId = jdbcTemplate.queryForObject(
                    "SELECT LAST_INSERT_ID()", Long.class);
            jdbcTemplate.update(
                    "INSERT INTO t_user_role (user_id, role_id) VALUES (?, 1)",
                    userId);
            ids.add(userId);
            tempUserIds.add(userId);
        }
        return ids;
    }

    private int createRegistration(String token, Long targetScheduleId, String idempotencyKey) {
        ResponseEntity<Result> response = createRegistrationResponse(
                token, targetScheduleId, idempotencyKey);
        return response.getBody() == null ? -1 : response.getBody().getCode();
    }

    private ResponseEntity<Result> createRegistrationResponse(
            String token, Long targetScheduleId, String idempotencyKey) {
        HttpHeaders headers = new HttpHeaders();
        headers.setBearerAuth(token);
        headers.setContentType(MediaType.APPLICATION_JSON);
        headers.set("X-Request-Nonce", UUID.randomUUID().toString());
        headers.set("Idempotency-Key", idempotencyKey);
        HttpEntity<Map<String, Long>> request = new HttpEntity<>(
                Map.of("scheduleId", targetScheduleId), headers);
        return restTemplate.postForEntity(
                url("/api/registration/create"), request, Result.class);
    }

    private HttpHeaders headers(String token) {
        HttpHeaders headers = new HttpHeaders();
        headers.setBearerAuth(token);
        headers.set("X-Request-Nonce", UUID.randomUUID().toString());
        return headers;
    }

    private String url(String path) {
        return "http://localhost:" + port + path;
    }
}
