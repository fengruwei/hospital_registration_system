package com.hospital.registration.auth.infrastructure.repository;

import com.hospital.registration.auth.domain.entity.User;
import com.hospital.registration.auth.infrastructure.mapper.UserMapper;
import com.hospital.registration.auth.infrastructure.mapper.UserRoleMapper;
import com.hospital.registration.common.util.BizUtils;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * 用户仓储敏感字段保护测试。
 */
@ExtendWith(MockitoExtension.class)
class UserRepositoryImplTest {

    @Mock
    private UserMapper userMapper;

    @Mock
    private UserRoleMapper userRoleMapper;

    @InjectMocks
    private UserRepositoryImpl repository;

    @Test
    @DisplayName("保存用户时手机号和身份证号脱敏并生成不可逆索引")
    void save_protectsSensitiveFields() {
        User user = new User();
        user.setUsername("patient_new");
        user.setPassword("hash");
        user.setRealName("新患者");
        user.setPhone("13800000004");
        user.setIdCard("11010119900101123X");

        repository.save(user);

        assertEquals("138****0004", user.getPhone());
        assertEquals(BizUtils.sha256Hex("13800000004"), user.getPhoneHash());
        assertEquals("110***********123X", user.getIdCard());
        assertEquals(BizUtils.sha256Hex("11010119900101123X"), user.getIdCardHash());
        assertNotEquals("13800000004", user.getPhone());
        verify(userMapper).insert(user);
    }

    @Test
    @DisplayName("已脱敏值不重复计算索引，保留已有不可逆索引")
    void save_preservesExistingHashForMaskedValue() {
        User user = new User();
        user.setId(1L);
        user.setPhone("138****0004");
        user.setPhoneHash("existing-hash");
        when(userMapper.updateById(user)).thenReturn(1);

        repository.save(user);

        assertEquals("138****0004", user.getPhone());
        assertEquals("existing-hash", user.getPhoneHash());
        verify(userMapper).updateById(user);
    }
}
