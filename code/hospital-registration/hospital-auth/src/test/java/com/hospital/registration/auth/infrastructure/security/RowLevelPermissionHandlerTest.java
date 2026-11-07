package com.hospital.registration.auth.infrastructure.security;

import net.sf.jsqlparser.schema.Table;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

/**
 * 行级数据权限处理器测试（C1 复杂度核心）。
 * <p>验证管理员全量、医生按 doctor_id、患者按 user_id 的行级隔离规则。</p>
 */
class RowLevelPermissionHandlerTest {

    private RowLevelPermissionHandler handler;

    @BeforeEach
    void setUp() {
        handler = new RowLevelPermissionHandler();
    }

    private LoginUser user(String... roles) {
        LoginUser u = new LoginUser();
        u.setUserId(1L);
        u.setDoctorId(2L);
        u.setRoles(List.of(roles));
        return u;
    }

    @Test
    @DisplayName("管理员：不追加过滤条件（全量可见）")
    void admin_noFilter() {
        UserContext.set(user("ADMIN"));
        try {
            assertNull(handler.getSqlSegment(new Table("t_registration"), null, "selectList"));
        } finally {
            UserContext.clear();
        }
    }

    @Test
    @DisplayName("医生：挂号单按 doctor_id 过滤")
    void doctor_filterByDoctorId() {
        UserContext.set(user("DOCTOR"));
        try {
            var expr = handler.getSqlSegment(new Table("t_registration"), null, "selectList");
            assertEquals("doctor_id = 2", expr.toString());
        } finally {
            UserContext.clear();
        }
    }

    @Test
    @DisplayName("患者：挂号单按 user_id 过滤")
    void patient_filterByUserId() {
        UserContext.set(user("PATIENT"));
        try {
            var expr = handler.getSqlSegment(new Table("t_registration"), null, "selectList");
            assertEquals("user_id = 1", expr.toString());
        } finally {
            UserContext.clear();
        }
    }

    @Test
    @DisplayName("患者：消息表按 user_id 过滤")
    void patient_filterMessage() {
        UserContext.set(user("PATIENT"));
        try {
            var expr = handler.getSqlSegment(new Table("t_message"), null, "selectList");
            assertEquals("user_id = 1", expr.toString());
        } finally {
            UserContext.clear();
        }
    }

    @Test
    @DisplayName("未登录：不追加过滤条件")
    void noUser_noFilter() {
        UserContext.clear();
        assertNull(handler.getSqlSegment(new Table("t_registration"), null, "selectList"));
    }
}
