package com.fraud.detection.dto.team;

public record TeamMemberSelectDto(
        Long id,
        String username,
        String email,
        boolean onTeam
) {
    public static TeamMemberSelectDto from(com.fraud.detection.entity.User user, boolean onTeam) {
        return new TeamMemberSelectDto(user.getId(), user.getUsername(), user.getEmail(), onTeam);
    }
}
