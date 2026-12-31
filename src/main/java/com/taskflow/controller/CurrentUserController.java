
package com.taskflow.controller;

import com.taskflow.service.ProjectAccessService;
import com.taskflow.service.ProjectAccessService.CurrentUserInfo;
import com.taskflow.service.ProjectAccessService.MyProjectInfo;

import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/me")
public class CurrentUserController {

    private final ProjectAccessService projectAccessService;

    public CurrentUserController(
            ProjectAccessService projectAccessService) {

        this.projectAccessService = projectAccessService;
    }

    // ========================================
    // KTO JEST ZALOGOWANY?
    // ========================================

    @GetMapping
    public ResponseEntity<CurrentUserInfo> getCurrentUser(
            Authentication authentication) {

        CurrentUserInfo user =
                projectAccessService.getCurrentUser(
                        authentication.getName()
                );

        return ResponseEntity.ok(user);
    }

    // ========================================
    // DO JAKICH PROJEKTÓW NALEŻĘ?
    // ========================================

    @GetMapping("/projects")
    public ResponseEntity<List<MyProjectInfo>> getMyProjects(
            Authentication authentication) {

        List<MyProjectInfo> projects =
                projectAccessService.getMyProjects(
                        authentication.getName()
                );

        return ResponseEntity.ok(projects);
    }
}
