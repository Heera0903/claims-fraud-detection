package com.fraud.detection.repository;

import com.fraud.detection.entity.TaskAssignment;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface TaskAssignmentRepository extends JpaRepository<TaskAssignment, Long> {

    List<TaskAssignment> findAllByOrderByCreatedAtDesc();

    List<TaskAssignment> findByInvestigatorIdOrderByCreatedAtDesc(Long investigatorId);
}
