package com.hospital.registration.registration.integration;

import com.hospital.registration.auth.infrastructure.security.JwtUtil;
import com.hospital.registration.common.api.Result;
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
                    return createRegistration(token, scheduleId);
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

    private int createRegistration(String token, Long targetScheduleId) {
        HttpHeaders headers = new HttpHeaders();
        headers.setBearerAuth(token);
        headers.setContentType(MediaType.APPLICATION_JSON);
        headers.set("X-Request-Nonce", UUID.randomUUID().toString());
        HttpEntity<Map<String, Long>> request = new HttpEntity<>(
                Map.of("scheduleId", targetScheduleId), headers);
        ResponseEntity<Result> response = restTemplate.postForEntity(
                url("/api/registration/create"), request, Result.class);
        return response.getBody() == null ? -1 : response.getBody().getCode();
    }

    private String url(String path) {
        return "http://localhost:" + port + path;
    }
}
