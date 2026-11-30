package com.hospital.registration.auth.infrastructure.repository;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.hospital.registration.auth.domain.entity.User;
import com.hospital.registration.auth.domain.repository.UserRepository;
import com.hospital.registration.auth.infrastructure.mapper.UserMapper;
import com.hospital.registration.auth.infrastructure.mapper.UserRoleMapper;
import com.hospital.registration.common.exception.BizException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

/**
 * 用户仓储实现（基础设施层）。
 */
@Repository
@RequiredArgsConstructor
public class UserRepositoryImpl implements UserRepository {

    private final UserMapper userMapper;
    private final UserRoleMapper userRoleMapper;

    @Override
    public Optional<User> findByUsername(String username) {
        return Optional.ofNullable(userMapper.selectOne(
                new LambdaQueryWrapper<User>().eq(User::getUsername, username)));
    }

    @Override
    public Optional<User> findById(Long id) {
        return Optional.ofNullable(userMapper.selectById(id));
    }

    @Override
    public void save(User user) {
        if (user.getId() == null) {
            userMapper.insert(user);
        } else {
            if (userMapper.updateById(user) != 1) {
                throw BizException.of(409, "用户信息已变更，请重试");
            }
        }
    }

    @Override
    public void assignRole(Long userId, String roleCode) {
        Long roleId = userRoleMapper.selectRoleIdByCode(roleCode);
        if (roleId == null) {
            throw BizException.of(500, "角色未初始化: " + roleCode);
        }
        userRoleMapper.insert(userId, roleId);
    }

    @Override
    public List<User> listAll() {
        return userMapper.selectList(null);
    }
}
