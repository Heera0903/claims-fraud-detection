package com.fraud.detection.controller;

import com.fraud.detection.dto.team.ActivityDto;
import com.fraud.detection.service.TeamService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * Role-scoped activity feed:
 * investigators see their own activity, managers see their team's activity,
 * admins see everything.
 */
@RestController
@RequestMapping("/api/activity")
public class ActivityController {

    private final TeamService teamService;

    public ActivityController(TeamService teamService) {
        this.teamService = teamService;
    }

    @GetMapping
    public List<ActivityDto> activityFeed(@RequestParam(defaultValue = "50") int limit) {
        return teamService.activityFeed(limit);
    }
}
