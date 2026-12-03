package com.fraud.detection.dto.cases;

import com.fraud.detection.entity.User;

public record InvestigatorSelectDto(
        Long id,
        String username,
        String email
) {

    public static InvestigatorSelectDto from(User user) {
        return new InvestigatorSelectDto(user.getId(), user.getUsername(), user.getEmail());
    }
}
