package com.fraud.detection.controller;

import com.fraud.detection.dto.team.AssignManagerRequest;
import com.fraud.detection.dto.team.ManagerTeamDto;
import com.fraud.detection.dto.user.UserRequest;
import com.fraud.detection.dto.user.UserResponse;
import com.fraud.detection.service.UserService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * User management. Secured at the security layer to ADMIN only.
 */
@RestController
@RequestMapping("/api/users")
public class UserController {

    private final UserService userService;

    public UserController(UserService userService) {
        this.userService = userService;
    }

    @GetMapping
    public List<UserResponse> listUsers() {
        return userService.listUsers();
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public UserResponse createUser(@Valid @RequestBody UserRequest request) {
        return userService.createUser(request);
    }

    @PutMapping("/{id}")
    public UserResponse updateUser(@PathVariable Long id, @Valid @RequestBody UserRequest request) {
        return userService.updateUser(id, request);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteUser(@PathVariable Long id) {
        userService.deleteUser(id);
    }

    @GetMapping("/managers")
    public List<UserResponse> listManagers() {
        return userService.listManagers();
    }

    @GetMapping("/investigators")
    public List<UserResponse> listInvestigators() {
        return userService.listInvestigators();
    }

    @GetMapping("/teams")
    public List<ManagerTeamDto> teamOverview() {
        return userService.teamOverview();
    }

    @PutMapping("/{id}/manager")
    public UserResponse assignManager(@PathVariable Long id,
                                      @RequestBody(required = false) AssignManagerRequest request) {
        return userService.assignManager(id, request == null ? null : request.managerId());
    }
}
