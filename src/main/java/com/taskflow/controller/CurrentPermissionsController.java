
package com.taskflow.controller;

import com.taskflow.service.AdminAccessService;
import com.taskflow.service.ProjectAccessService;

import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/me/permissions")
public class CurrentPermissionsController {

    private final AdminAccessService adminAccessService;
    private final ProjectAccessService projectAccessService;

    public CurrentPermissionsController(
            AdminAccessService adminAccessService,
            ProjectAccessService projectAccessService) {

        this.adminAccessService = adminAccessService;
        this.projectAccessService = projectAccessService;
    }

    // ========================================
    // INFORMACJE O UPRAWNIENIACH
    // ========================================

    public record ProjectPermission(
            Long projectId,
            String projectName,
            String role,
            boolean canEditProject,
            boolean canManageMembers
    ) {
    }

    public record PermissionsResponse(
            Long userId,
            String fullName,
            boolean admin,
            boolean canManageUsers,
            List<ProjectPermission> projects
    ) {
    }

    // ========================================
    // GET /api/me/permissions
    // ========================================

    @GetMapping
    public ResponseEntity<PermissionsResponse> getPermissions(
            Authentication authentication) {

        String email = authentication.getName();

        // Pobieramy aktualnego użytkownika
        // bezpośrednio z konta logowania.
        ProjectAccessService.CurrentUserInfo user =
                projectAccessService.getCurrentUser(email);

        // Sprawdzamy uprawnienia ADMIN.
        boolean isAdmin =
                adminAccessService.isAdmin(authentication);

        // Pobieramy role w projektach.
        List<ProjectPermission> projects =
                projectAccessService.getMyProjects(email)
                        .stream()
                        .map(project -> {

                            boolean isOwner =
                                    "OWNER".equals(
                                            project.role()
                                    );

                            return new ProjectPermission(
                                    project.projectId(),
                                    project.projectName(),
                                    project.role(),
                                    isOwner,
                                    isOwner
                            );
                        })
                        .toList();

        PermissionsResponse response =
                new PermissionsResponse(
                        user.id(),
                        user.fullName(),
                        isAdmin,
                        isAdmin,
                        projects
                );

        return ResponseEntity.ok(response);
    }
}
