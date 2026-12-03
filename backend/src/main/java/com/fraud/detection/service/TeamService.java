package com.fraud.detection.service;

import com.fraud.detection.dto.team.ActivityDto;
import com.fraud.detection.dto.team.InvestigatorPerformanceDto;
import com.fraud.detection.dto.team.TeamMemberSelectDto;
import com.fraud.detection.entity.InvestigationCase;
import com.fraud.detection.entity.User;
import com.fraud.detection.entity.UserActivity;
import com.fraud.detection.exception.BadRequestException;
import com.fraud.detection.exception.ResourceNotFoundException;
import com.fraud.detection.repository.InvestigationCaseRepository;
import com.fraud.detection.repository.UserActivityRepository;
import com.fraud.detection.repository.UserRepository;
import org.springframework.data.domain.PageRequest;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Comparator;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * Manager-facing views: investigator performance and the team activity feed.
 * Managers only see their own team; admins see everyone.
 */
@Service
public class TeamService {

    private static final Set<String> COMPLETED_STATUSES =
            Set.of(InvestigationCase.Status.APPROVED.name(), InvestigationCase.Status.REJECTED.name());

    private final UserRepository userRepository;
    private final InvestigationCaseRepository caseRepository;
    private final UserActivityRepository activityRepository;

    public TeamService(UserRepository userRepository,
                       InvestigationCaseRepository caseRepository,
                       UserActivityRepository activityRepository) {
        this.userRepository = userRepository;
        this.caseRepository = caseRepository;
        this.activityRepository = activityRepository;
    }

    @Transactional(readOnly = true)
    public List<InvestigatorPerformanceDto> investigatorPerformance() {
        User current = currentUser();
        if (current == null) {
            return List.of();
        }
        return investigatorsVisibleTo(current).stream()
                .map(this::performanceOf)
                .sorted((a, b) -> a.username().compareToIgnoreCase(b.username()))
                .toList();
    }

    @Transactional(readOnly = true)
    public List<ActivityDto> activityFeed(int limit) {
        return scopedActivityFeed(currentUser(), limit);
    }

    // ---------------------------------------------------------------
    // Team membership management (manager self-service)
    // ---------------------------------------------------------------

    @Transactional(readOnly = true)
    public List<TeamMemberSelectDto> listTeamMembers() {
        User manager = requireManager(currentUser());
        Set<Long> teamIds = userRepository.findByManagerIdAndEnabledTrue(manager.getId()).stream()
                .map(User::getId)
                .collect(Collectors.toSet());
        return userRepository.findByRoleAndEnabledTrue(User.Role.INVESTIGATOR).stream()
                .map(u -> TeamMemberSelectDto.from(u, teamIds.contains(u.getId())))
                .sorted(Comparator.comparing(TeamMemberSelectDto::username, String.CASE_INSENSITIVE_ORDER))
                .toList();
    }

    @Transactional
    public void addToMyTeam(Long investigatorId) {
        User manager = requireManager(currentUser());
        User investigator = userRepository.findById(investigatorId)
                .orElseThrow(() -> new ResourceNotFoundException("Investigator not found: " + investigatorId));
        if (investigator.getRole() != User.Role.INVESTIGATOR || !investigator.isEnabled()) {
            throw new BadRequestException("Only enabled investigators can be added to a team.");
        }
        if (manager.getId().equals(investigator.getManagerId())) {
            throw new BadRequestException("'" + investigator.getUsername() + "' is already on your team.");
        }
        if (investigator.getManagerId() != null) {
            throw new BadRequestException("'" + investigator.getUsername()
                    + "' is already assigned to another manager.");
        }
        investigator.setManagerId(manager.getId());
        userRepository.save(investigator);
        recordActivity("TEAM_ASSIGNED",
                "Added investigator '" + investigator.getUsername() + "' to your team.");
    }

    @Transactional
    public void removeFromMyTeam(Long investigatorId) {
        User manager = requireManager(currentUser());
        User investigator = userRepository.findById(investigatorId)
                .orElseThrow(() -> new ResourceNotFoundException("Investigator not found: " + investigatorId));
        if (!manager.getId().equals(investigator.getManagerId())) {
            throw new BadRequestException("'" + investigator.getUsername() + "' is not on your team.");
        }
        investigator.setManagerId(null);
        userRepository.save(investigator);
        recordActivity("TEAM_REMOVED",
                "Removed investigator '" + investigator.getUsername() + "' from your team.");
    }

    private User requireManager(User current) {
        if (current == null || current.getRole() != User.Role.MANAGER) {
            throw new AccessDeniedException("Only managers can manage team membership.");
        }
        return current;
    }

    private void recordActivity(String type, String description) {
        UserActivity activity = new UserActivity();
        activity.setUserId(null);
        activity.setUsername(currentUsername());
        activity.setActivityType(type);
        activity.setDescription(description);
        activityRepository.save(activity);
    }

    private String currentUsername() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        return authentication == null ? "system" : authentication.getName();
    }

    @Transactional(readOnly = true)
    public List<ActivityDto> scopedActivityFeed(User current, int limit) {
        int safeLimit = Math.max(1, Math.min(limit <= 0 ? 50 : limit, 200));
        PageRequest page = PageRequest.of(0, safeLimit);

        if (current == null) {
            return List.of();
        }

        if (current.getRole() == User.Role.MANAGER) {
            List<Long> teamIds = investigatorsVisibleTo(current).stream()
                    .map(User::getId).toList();
            if (teamIds.isEmpty()) {
                return List.of();
            }
            return activityRepository.findByUserIdInOrderByCreatedAtDesc(teamIds, page)
                    .stream().map(ActivityDto::from).toList();
        }

        if (current.getRole() == User.Role.INVESTIGATOR) {
            return activityRepository.findByUserIdOrderByCreatedAtDesc(current.getId(), page)
                    .stream().map(ActivityDto::from).toList();
        }

        return activityRepository.findAllByOrderByCreatedAtDesc(page)
                .stream().map(ActivityDto::from).toList();
    }

    private List<User> investigatorsVisibleTo(User current) {
        if (current.getRole() == User.Role.MANAGER) {
            return userRepository.findByManagerIdAndEnabledTrue(current.getId());
        }
        return userRepository.findAll().stream()
                .filter(u -> u.isEnabled() && u.getRole() == User.Role.INVESTIGATOR)
                .toList();
    }

    private InvestigatorPerformanceDto performanceOf(User investigator) {
        long assigned = caseRepository.countByAssignedToId(investigator.getId());
        long completed = caseRepository.countByAssignedToIdAndStatusIn(investigator.getId(), COMPLETED_STATUSES);
        long pending = assigned - completed;
        return new InvestigatorPerformanceDto(
                investigator.getId(),
                investigator.getUsername(),
                investigator.getEmail(),
                assigned,
                Math.max(0, pending),
                completed,
                investigator.getLastLoginAt(),
                investigator.getLoginCount()
        );
    }

    private User currentUser() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null) {
            return null;
        }
        return userRepository.findByUsername(authentication.getName()).orElse(null);
    }
}
