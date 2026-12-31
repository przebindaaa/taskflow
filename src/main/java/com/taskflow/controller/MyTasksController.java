
package com.taskflow.controller;

import com.taskflow.model.Task;
import com.taskflow.repository.TaskRepository;
import com.taskflow.service.ProjectAccessService;

import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.security.access.AccessDeniedException;

import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/me/tasks")
public class MyTasksController {

    private final TaskRepository taskRepository;
    private final ProjectAccessService projectAccessService;

    public MyTasksController(
            TaskRepository taskRepository,
            ProjectAccessService projectAccessService) {

        this.taskRepository = taskRepository;
        this.projectAccessService = projectAccessService;
    }

    // ========================================
    // ZADANIA Z MOICH PROJEKTÓW
    // ========================================

    @GetMapping
    @Transactional(readOnly = true)
    public ResponseEntity<List<Task>> getMyTasks(
            Authentication authentication) {

        // Sprawdzamy obecność zalogowanego
        // użytkownika.
        if (authentication == null ||
                !authentication.isAuthenticated() ||
                "anonymousUser".equals(
                        authentication.getPrincipal()
                )) {

            throw new AccessDeniedException(
                    "Użytkownik nie jest zalogowany."
            );
        }

        String email = authentication.getName();

        // Pobieramy identyfikatory projektów,
        // do których należy aktualny użytkownik.
        Set<Long> allowedProjectIds =
                projectAccessService
                        .getMyProjects(email)
                        .stream()
                        .map(
                                ProjectAccessService
                                        .MyProjectInfo::projectId
                        )
                        .collect(Collectors.toSet());

        // Użytkownik bez projektów
        // nie widzi żadnych zadań.
        if (allowedProjectIds.isEmpty()) {

            return ResponseEntity.ok(
                    List.of()
            );
        }

        // Zwracamy tylko zadania należące
        // do dostępnych projektów.
        List<Task> visibleTasks =
                taskRepository.findAll()
                        .stream()
                        .filter(task ->
                                task.getProjectId() != null
                                        &&
                                        allowedProjectIds.contains(
                                                task.getProjectId()
                                        )
                        )
                        .toList();

        return ResponseEntity.ok(visibleTasks);
    }
}
