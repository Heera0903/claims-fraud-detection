package com.fraud.detection.service;

import com.fraud.detection.dto.task.TaskAssignmentCreateRequest;
import com.fraud.detection.dto.task.TaskAssignmentDto;
import com.fraud.detection.dto.task.TaskOptionsDto;
import com.fraud.detection.dto.user.UserResponse;
import com.fraud.detection.entity.TaskAssignment;
import com.fraud.detection.entity.TaskAssignmentProvider;
import com.fraud.detection.entity.User;
import com.fraud.detection.exception.BadRequestException;
import com.fraud.detection.exception.ResourceNotFoundException;
import com.fraud.detection.repository.ProviderRiskResultRepository;
import com.fraud.detection.repository.TaskAssignmentRepository;
import com.fraud.detection.repository.UserRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.util.List;

@Service
public class TaskService {

    private final TaskAssignmentRepository taskAssignmentRepository;
    private final UserRepository userRepository;
    private final ProviderRiskResultRepository providerRiskResultRepository;

    public TaskService(TaskAssignmentRepository taskAssignmentRepository,
                       UserRepository userRepository,
                       ProviderRiskResultRepository providerRiskResultRepository) {
        this.taskAssignmentRepository = taskAssignmentRepository;
        this.userRepository = userRepository;
        this.providerRiskResultRepository = providerRiskResultRepository;
    }

    @Transactional
    public TaskAssignmentDto create(TaskAssignmentCreateRequest request, String assignedByUsername) {
        User investigator = userRepository.findById(request.investigatorId())
                .orElseThrow(() -> new BadRequestException(
                        "Investigator not found: " + request.investigatorId()));
        if (investigator.getRole() != User.Role.INVESTIGATOR) {
            throw new BadRequestException(
                    "Assignments can only be created for users with the INVESTIGATOR role");
        }
        if (!investigator.isEnabled()) {
            throw new BadRequestException(
                    "Investigator account is disabled: " + investigator.getUsername());
        }

        User assignedBy = userRepository.findByUsername(assignedByUsername)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "User not found: " + assignedByUsername));

        List<String> providerIds = request.providerIds() == null
                ? List.of()
                : request.providerIds().stream()
                .map(String::trim)
                .filter(StringUtils::hasText)
                .distinct()
                .toList();
        if (providerIds.isEmpty()) {
            throw new BadRequestException("At least one provider ID is required");
        }
        for (String providerId : providerIds) {
            if (!providerRiskResultRepository.existsByProviderId(providerId)) {
                throw new BadRequestException("Provider not found: " + providerId);
            }
        }

        TaskAssignment assignment = new TaskAssignment();
        assignment.setInvestigator(investigator);
        assignment.setAssignedBy(assignedBy);
        for (String providerId : providerIds) {
            TaskAssignmentProvider provider = new TaskAssignmentProvider();
            provider.setProviderId(providerId);
            assignment.addProvider(provider);
        }
        return TaskAssignmentDto.from(taskAssignmentRepository.save(assignment));
    }

    @Transactional(readOnly = true)
    public List<TaskAssignmentDto> listAll() {
        return taskAssignmentRepository.findAllByOrderByCreatedAtDesc().stream()
                .map(TaskAssignmentDto::from).toList();
    }

    @Transactional(readOnly = true)
    public List<TaskAssignmentDto> listForInvestigator(String username) {
        User investigator = userRepository.findByUsername(username)
                .orElseThrow(() -> new ResourceNotFoundException("User not found: " + username));
        return taskAssignmentRepository
                .findByInvestigatorIdOrderByCreatedAtDesc(investigator.getId()).stream()
                .map(TaskAssignmentDto::from).toList();
    }

    @Transactional(readOnly = true)
    public TaskOptionsDto options() {
        List<UserResponse> investigators = userRepository
                .findByRoleAndEnabled(User.Role.INVESTIGATOR, true).stream()
                .map(UserResponse::from).toList();
        List<String> providerIds = providerRiskResultRepository.findDistinctProviderIds();
        return new TaskOptionsDto(investigators, providerIds);
    }

    @Transactional
    public void delete(Long id) {
        TaskAssignment assignment = taskAssignmentRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Assignment not found: " + id));
        taskAssignmentRepository.delete(assignment);
    }
}
