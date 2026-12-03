package com.fraud.detection.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "task_assignment_providers", uniqueConstraints = {
        @UniqueConstraint(name = "uk_task_provider", columnNames = {"assignment_id", "provider_id"})
})
@Getter
@Setter
@NoArgsConstructor
public class TaskAssignmentProvider {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "assignment_id", nullable = false)
    private TaskAssignment assignment;

    @Column(name = "provider_id", nullable = false, length = 50)
    private String providerId;
}
