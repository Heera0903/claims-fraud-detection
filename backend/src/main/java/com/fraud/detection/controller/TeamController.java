package com.fraud.detection.controller;

import com.fraud.detection.dto.team.ActivityDto;
import com.fraud.detection.dto.team.InvestigatorPerformanceDto;
import com.fraud.detection.dto.team.TeamMemberSelectDto;
import com.fraud.detection.service.TeamService;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * Manager-facing team views: investigator performance and activity feed.
 */
@RestController
@RequestMapping("/api/team")
public class TeamController {

    private final TeamService teamService;

    public TeamController(TeamService teamService) {
        this.teamService = teamService;
    }

    @GetMapping("/investigators")
    public List<InvestigatorPerformanceDto> investigatorPerformance() {
        return teamService.investigatorPerformance();
    }

    @GetMapping("/activity")
    public List<ActivityDto> activityFeed(@RequestParam(defaultValue = "50") int limit) {
        return teamService.activityFeed(limit);
    }

    @GetMapping("/members")
    public List<TeamMemberSelectDto> listMembers() {
        return teamService.listTeamMembers();
    }

    @PostMapping("/members/{investigatorId}")
    @ResponseStatus(HttpStatus.OK)
    public void addMember(@PathVariable Long investigatorId) {
        teamService.addToMyTeam(investigatorId);
    }

    @DeleteMapping("/members/{investigatorId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void removeMember(@PathVariable Long investigatorId) {
        teamService.removeFromMyTeam(investigatorId);
    }
}
