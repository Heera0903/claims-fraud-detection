package com.fraud.detection.service;

import com.fraud.detection.dto.team.ManagerTeamDto;
import com.fraud.detection.dto.team.TeamMemberDto;
import com.fraud.detection.dto.user.UserRequest;
import com.fraud.detection.dto.user.UserResponse;
import com.fraud.detection.entity.User;
import com.fraud.detection.entity.UserActivity;
import com.fraud.detection.exception.BadRequestException;
import com.fraud.detection.exception.ResourceNotFoundException;
import com.fraud.detection.repository.UserActivityRepository;
import com.fraud.detection.repository.UserRepository;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
public class UserService {

    private final UserRepository userRepository;
    private final UserActivityRepository activityRepository;
    private final PasswordEncoder passwordEncoder;

    public UserService(UserRepository userRepository,
                       UserActivityRepository activityRepository,
                       PasswordEncoder passwordEncoder) {
        this.userRepository = userRepository;
        this.activityRepository = activityRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Transactional(readOnly = true)
    public List<UserResponse> listUsers() {
        Map<Long, String> managerNames = managerNameIndex();
        return userRepository.findAll().stream()
                .map(u -> UserResponse.from(u, managerNames.get(u.getManagerId())))
                .toList();
    }

    @Transactional
    public UserResponse createUser(UserRequest request) {
        validateRole(request.role());
        if (userRepository.existsByUsername(request.username())) {
            throw new BadRequestException("Username already exists: " + request.username());
        }
        if (userRepository.existsByEmail(request.email())) {
            throw new BadRequestException("Email already exists: " + request.email());
        }
        if (!StringUtils.hasText(request.password())) {
            throw new BadRequestException("Password is required when creating a user");
        }

        User user = new User();
        user.setUsername(request.username());
        user.setEmail(request.email());
        user.setPasswordHash(passwordEncoder.encode(request.password()));
        user.setRole(request.roleAsEnum());
        user.setEnabled(request.enabled() == null || request.enabled());
        user.setManagerId(resolveManagerId(request));
        User saved = userRepository.save(user);

        recordActivity("USER_CREATED",
                "Created " + saved.getRole().name().toLowerCase() + " user '" + saved.getUsername() + "'.");
        return UserResponse.from(saved);
    }

    @Transactional
    public UserResponse updateUser(Long id, UserRequest request) {
        validateRole(request.role());
        User user = userRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("User not found: " + id));

        userRepository.findByUsername(request.username())
                .filter(other -> !other.getId().equals(id))
                .ifPresent(other -> {
                    throw new BadRequestException("Username already exists: " + request.username());
                });
        userRepository.findByEmail(request.email())
                .filter(other -> !other.getId().equals(id))
                .ifPresent(other -> {
                    throw new BadRequestException("Email already exists: " + request.email());
                });

        user.setUsername(request.username());
        user.setEmail(request.email());
        user.setRole(request.roleAsEnum());
        user.setEnabled(request.enabled() == null || request.enabled());
        user.setManagerId(resolveManagerId(request));
        if (StringUtils.hasText(request.password())) {
            user.setPasswordHash(passwordEncoder.encode(request.password()));
        }
        User saved = userRepository.save(user);

        recordActivity("USER_UPDATED",
                "Updated " + saved.getRole().name().toLowerCase() + " user '" + saved.getUsername() + "'.");
        return UserResponse.from(saved);
    }

    @Transactional
    public void deleteUser(Long id) {
        User user = userRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("User not found: " + id));
        user.setEnabled(false);
        userRepository.save(user);
        recordActivity("USER_DELETED", "Disabled user '" + user.getUsername() + "'.");
    }

    // ---------------------------------------------------------------
    // Manager - Team assignment (admin)
    // ---------------------------------------------------------------

    @Transactional(readOnly = true)
    public List<UserResponse> listManagers() {
        return userRepository.findByRoleAndEnabledTrue(User.Role.MANAGER).stream()
                .map(UserResponse::from)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<UserResponse> listInvestigators() {
        Map<Long, String> managerNames = managerNameIndex();
        return userRepository.findByRoleAndEnabledTrue(User.Role.INVESTIGATOR).stream()
                .map(u -> UserResponse.from(u, managerNames.get(u.getManagerId())))
                .toList();
    }

    @Transactional(readOnly = true)
    public List<ManagerTeamDto> teamOverview() {
        List<User> managers = userRepository.findByRoleAndEnabledTrue(User.Role.MANAGER);
        List<ManagerTeamDto> teams = new ArrayList<>();
        for (User manager : managers) {
            List<TeamMemberDto> members = userRepository.findByManagerIdAndEnabledTrue(manager.getId()).stream()
                    .map(u -> new TeamMemberDto(u.getId(), u.getUsername(), u.getEmail()))
                    .toList();
            teams.add(new ManagerTeamDto(manager.getId(), manager.getUsername(), manager.getEmail(), members));
        }
        return teams;
    }

    @Transactional
    public UserResponse assignManager(Long investigatorId, Long managerId) {
        User investigator = userRepository.findById(investigatorId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found: " + investigatorId));
        if (investigator.getRole() != User.Role.INVESTIGATOR) {
            throw new BadRequestException("Only investigators can be assigned to a manager.");
        }

        User manager = null;
        if (managerId != null) {
            manager = userRepository.findById(managerId)
                    .orElseThrow(() -> new ResourceNotFoundException("Manager not found: " + managerId));
            if (manager.getRole() != User.Role.MANAGER) {
                throw new BadRequestException("The target user must be a MANAGER.");
            }
        }

        Long previousManagerId = investigator.getManagerId();
        investigator.setManagerId(managerId);
        User saved = userRepository.save(investigator);

        if (managerId == null) {
            recordActivity("TEAM_REMOVED",
                    "Removed investigator '" + saved.getUsername() + "' from their manager team.");
        } else {
            recordActivity("TEAM_ASSIGNED",
                    "Assigned investigator '" + saved.getUsername() + "' to manager '" + manager.getUsername() + "'.");
        }
        return UserResponse.from(saved, managerId == null ? null : manager.getUsername());
    }

    @Transactional(readOnly = true)
    public long countUsers() {
        return userRepository.count();
    }

    @Transactional(readOnly = true)
    public long countByRole(User.Role role) {
        return userRepository.findByRoleAndEnabledTrue(role).size();
    }

    // ---------------------------------------------------------------
    // Helpers
    // ---------------------------------------------------------------

    private Long resolveManagerId(UserRequest request) {
        Long managerId = request.managerId();
        if (managerId == null) {
            return null;
        }
        if (request.roleAsEnum() != User.Role.INVESTIGATOR) {
            throw new BadRequestException("Only investigators can have a manager assigned.");
        }
        User manager = userRepository.findById(managerId)
                .orElseThrow(() -> new ResourceNotFoundException("Manager not found: " + managerId));
        if (manager.getRole() != User.Role.MANAGER) {
            throw new BadRequestException("The target user must be a MANAGER.");
        }
        return managerId;
    }

    private Map<Long, String> managerNameIndex() {
        return userRepository.findAll().stream()
                .filter(u -> u.getRole() == User.Role.MANAGER)
                .collect(Collectors.toMap(User::getId, User::getUsername, (a, b) -> a));
    }

    private void recordActivity(String type, String description) {
        UserActivity activity = new UserActivity();
        activity.setUserId(null);
        activity.setUsername(currentUsername());
        activity.setActivityType(type);
        activity.setDescription(truncate(description, 500));
        activityRepository.save(activity);
    }

    private String currentUsername() {
        org.springframework.security.core.Authentication authentication =
                org.springframework.security.core.context.SecurityContextHolder.getContext().getAuthentication();
        return authentication == null ? "admin" : authentication.getName();
    }

    private static String truncate(String text, int max) {
        if (text == null || text.length() <= max) {
            return text;
        }
        return text.substring(0, max);
    }

    private void validateRole(String role) {
        try {
            User.Role.valueOf(role.toUpperCase());
        } catch (IllegalArgumentException ex) {
            throw new BadRequestException(
                    "Invalid role '" + role + "'. Valid roles: ADMIN, MANAGER, INVESTIGATOR");
        }
    }
}
