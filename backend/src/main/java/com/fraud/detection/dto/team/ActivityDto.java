package com.fraud.detection.dto.team;

import com.fraud.detection.entity.UserActivity;

import java.time.Instant;

public record ActivityDto(
        Long id,
        Long userId,
        String username,
        String activityType,
        String description,
        Instant createdAt
) {

    public static ActivityDto from(UserActivity activity) {
        return new ActivityDto(
                activity.getId(),
                activity.getUserId(),
                activity.getUsername(),
                activity.getActivityType(),
                activity.getDescription(),
                activity.getCreatedAt()
        );
    }
}
