package com.hospital.registration.auth.domain.repository;

import com.hospital.registration.auth.domain.entity.User;

import java.util.List;
import java.util.Optional;

/**
 * 用户仓储接口（定义在领域层，依赖倒置，由 infrastructure 实现）。
 */
public interface UserRepository {

    Optional<User> findByUsername(String username);

    Optional<User> findById(Long id);

    void save(User user);

    /** 为用户绑定角色 */
    void assignRole(Long userId, String roleCode);

    List<User> listAll();
}
