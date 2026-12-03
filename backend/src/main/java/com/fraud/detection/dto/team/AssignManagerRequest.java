package com.fraud.detection.dto.team;

/**
 * Assigns (or removes, when {@code managerId} is null) the manager for a user.
 */
public record AssignManagerRequest(Long managerId) {
}
