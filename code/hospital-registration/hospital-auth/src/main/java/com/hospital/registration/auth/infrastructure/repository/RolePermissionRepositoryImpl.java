package com.hospital.registration.auth.infrastructure.repository;

import com.hospital.registration.auth.domain.repository.RolePermissionRepository;
import com.hospital.registration.auth.infrastructure.mapper.UserMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

import java.util.List;

/**
 * 角色/权限查询仓储实现。
 */
@Repository
@RequiredArgsConstructor
public class RolePermissionRepositoryImpl implements RolePermissionRepository {

    private final UserMapper userMapper;

    @Override
    public List<String> findRoleCodesByUserId(Long userId) {
        return userMapper.selectRoleCodesByUserId(userId);
    }

    @Override
    public List<String> findPermCodesByUserId(Long userId) {
        return userMapper.selectPermCodesByUserId(userId);
    }
}
