package com.fraud.detection.dto.task;

import com.fraud.detection.dto.user.UserResponse;

import java.util.List;

public record TaskOptionsDto(List<UserResponse> investigators, List<String> providerIds) {
}
