package com.fraud.detection.dto.cases;

import com.fraud.detection.entity.CaseTimelineEvent;

import java.time.Instant;

public record TimelineEventDto(
        Long id,
        String eventType,
        String title,
        String description,
        String actorName,
        Instant createdAt
) {

    public static TimelineEventDto from(CaseTimelineEvent event) {
        return new TimelineEventDto(
                event.getId(),
                event.getEventType(),
                event.getTitle(),
                event.getDescription(),
                event.getActorName(),
                event.getCreatedAt()
        );
    }
}
