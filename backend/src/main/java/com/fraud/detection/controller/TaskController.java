package com.fraud.detection.controller;

import com.fraud.detection.dto.task.TaskAssignmentCreateRequest;
import com.fraud.detection.dto.task.TaskAssignmentDto;
import com.fraud.detection.dto.task.TaskOptionsDto;
import com.fraud.detection.service.TaskService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * Task assignment. Investigators see only their own assignments; managers and
 * admins see all assignments and can create/delete them.
 */
@RestController
@RequestMapping("/api/tasks")
public class TaskController {

    private final TaskService taskService;

    public TaskController(TaskService taskService) {
        this.taskService = taskService;
    }

    @GetMapping
    public List<TaskAssignmentDto> list(Authentication authentication) {
        if (hasAnyRole(authentication, "ADMIN", "MANAGER")) {
            return taskService.listAll();
        }
        return taskService.listForInvestigator(authentication.getName());
    }

    @GetMapping("/options")
    @PreAuthorize("hasAnyRole('ADMIN', 'MANAGER')")
    public TaskOptionsDto options() {
        return taskService.options();
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAnyRole('ADMIN', 'MANAGER')")
    public TaskAssignmentDto create(@Valid @RequestBody TaskAssignmentCreateRequest request,
                                    Authentication authentication) {
        return taskService.create(request, authentication.getName());
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @PreAuthorize("hasAnyRole('ADMIN', 'MANAGER')")
    public void delete(@PathVariable Long id) {
        taskService.delete(id);
    }

    private boolean hasAnyRole(Authentication authentication, String... roles) {
        if (authentication == null) {
            return false;
        }
        for (String role : roles) {
            if (authentication.getAuthorities().stream()
                    .anyMatch(a -> a.getAuthority().equals("ROLE_" + role))) {
                return true;
            }
        }
        return false;
    }
}
