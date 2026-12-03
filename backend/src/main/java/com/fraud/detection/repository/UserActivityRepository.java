package com.fraud.detection.repository;

import com.fraud.detection.entity.UserActivity;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Collection;
import java.util.List;

public interface UserActivityRepository extends JpaRepository<UserActivity, Long> {

    List<UserActivity> findAllByOrderByCreatedAtDesc(Pageable pageable);

    List<UserActivity> findByUserIdOrderByCreatedAtDesc(Long userId, Pageable pageable);

    List<UserActivity> findByUserIdInOrderByCreatedAtDesc(Collection<Long> userIds, Pageable pageable);
}
