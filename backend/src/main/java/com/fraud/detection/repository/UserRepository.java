package com.fraud.detection.repository;

import com.fraud.detection.entity.User;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface UserRepository extends JpaRepository<User, Long> {

    Optional<User> findByUsername(String username);

    Optional<User> findByEmail(String email);

    boolean existsByUsername(String username);

    boolean existsByEmail(String email);

    List<User> findByRoleAndEnabled(User.Role role, boolean enabled);

    List<User> findByRoleAndEnabledTrue(User.Role role);

    List<User> findByManagerIdAndEnabledTrue(Long managerId);
}
