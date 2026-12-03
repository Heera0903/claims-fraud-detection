package com.fraud.detection.dto.team;

import java.util.List;

public record ManagerTeamDto(
        Long managerId,
        String managerName,
        String managerEmail,
        List<TeamMemberDto> investigators
) {
}
