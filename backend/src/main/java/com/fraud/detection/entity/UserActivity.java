package com.fraud.detection.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.Instant;

/**
 * A single team activity event used for the manager's activity feed
 * (logins, assignments, notes, report submissions and reviews).
 */
@Entity
@Table(name = "user_activities", indexes = {
        @Index(name = "idx_activity_created", columnList = "created_at"),
        @Index(name = "idx_activity_user", columnList = "user_id")
})
@Getter
@Setter
@NoArgsConstructor
public class UserActivity {

    public enum Type {
        LOGIN,
        CASE_ASSIGNED,
        CASE_STARTED,
        NOTE_ADDED,
        CASE_DELETED,
        REPORT_SUBMITTED,
        REPORT_APPROVED,
        REPORT_REJECTED,
        USER_CREATED,
        USER_UPDATED,
        USER_DELETED,
        TEAM_ASSIGNED,
        TEAM_REMOVED,
        ANALYSIS_COMPLETED,
        HIGH_RISK_DETECTED
    }

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "user_id")
    private Long userId;

    @Column(name = "username", length = 50)
    private String username;

    @Column(name = "activity_type", nullable = false, length = 30)
    private String activityType;

    @Column(name = "description", length = 500)
    private String description;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @PrePersist
    void onCreate() {
        createdAt = Instant.now();
    }
}
