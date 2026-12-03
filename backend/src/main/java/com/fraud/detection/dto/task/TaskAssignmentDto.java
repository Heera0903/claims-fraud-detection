package com.fraud.detection.dto.task;

import com.fraud.detection.entity.TaskAssignment;

import java.time.Instant;
import java.util.List;

public record TaskAssignmentDto(
        Long id,
        Long investigatorId,
        String investigatorUsername,
        Long assignedById,
        String assignedByUsername,
        Instant createdAt,
        List<TaskProviderDto> providers
) {

    public static TaskAssignmentDto from(TaskAssignment assignment) {
        List<TaskProviderDto> providers = assignment.getProviders().stream()
                .map(p -> new TaskProviderDto(p.getId(), p.getProviderId()))
                .toList();
        return new TaskAssignmentDto(
                assignment.getId(),
                assignment.getInvestigator().getId(),
                assignment.getInvestigator().getUsername(),
                assignment.getAssignedBy().getId(),
                assignment.getAssignedBy().getUsername(),
                assignment.getCreatedAt(),
                providers
        );
    }
}
