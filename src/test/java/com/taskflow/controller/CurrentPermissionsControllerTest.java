
package com.taskflow.controller;

import com.taskflow.service.AdminAccessService;
import com.taskflow.service.ProjectAccessService;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class CurrentPermissionsControllerTest {

    private AdminAccessService adminAccessService;

    private ProjectAccessService projectAccessService;

    private CurrentPermissionsController controller;

    private Authentication authentication;

    private final String email = "test@example.com";

    // ========================================
    // PRZYGOTOWANIE TESTÓW
    // ========================================

    @BeforeEach
    void setUp() {

        adminAccessService =
                mock(AdminAccessService.class);

        projectAccessService =
                mock(ProjectAccessService.class);

        authentication =
                mock(Authentication.class);

        controller =
                new CurrentPermissionsController(
                        adminAccessService,
                        projectAccessService
                );

        when(authentication.getName())
                .thenReturn(email);

        // Symulujemy użytkownika bez bazy danych.

        ProjectAccessService.CurrentUserInfo user =
                mock(ProjectAccessService.CurrentUserInfo.class);

        when(user.id()).thenReturn(11L);

        when(user.fullName())
                .thenReturn("Testowy Członek");

        when(projectAccessService.getCurrentUser(email))
                .thenReturn(user);
    }

    // ========================================
    // TEST 1: OWNER MOŻE EDYTOWAĆ PROJEKT
    // ========================================

    @Test
    void ownerShouldBeAbleToEditProject() {

        when(adminAccessService.isAdmin(authentication))
                .thenReturn(false);

        when(projectAccessService.getMyProjects(email))
                .thenReturn(List.of(
                        new ProjectAccessService.MyProjectInfo(
                                6L,
                                "Projekt testowy",
                                "OWNER"
                        )
                ));

        ResponseEntity<
                CurrentPermissionsController.PermissionsResponse
                > response =
                controller.getPermissions(authentication);

        assertEquals(200,
                response.getStatusCode().value());

        assertNotNull(response.getBody());

        var permissions = response.getBody();

        assertFalse(permissions.admin());

        assertEquals(1, permissions.projects().size());

        var project = permissions.projects().get(0);

        assertEquals("OWNER", project.role());

        assertTrue(project.canEditProject());

        assertTrue(project.canManageMembers());
    }

    // ========================================
    // TEST 2: MEMBER NIE MOŻE EDYTOWAĆ
    // ========================================

    @Test
    void memberShouldNotBeAbleToEditProject() {

        when(adminAccessService.isAdmin(authentication))
                .thenReturn(false);

        when(projectAccessService.getMyProjects(email))
                .thenReturn(List.of(
                        new ProjectAccessService.MyProjectInfo(
                                6L,
                                "Projekt testowy",
                                "MEMBER"
                        )
                ));

        var response =
                controller.getPermissions(authentication);

        assertNotNull(response.getBody());

        var project =
                response.getBody().projects().get(0);

        assertEquals("MEMBER", project.role());

        assertFalse(project.canEditProject());

        assertFalse(project.canManageMembers());
    }

    // ========================================
    // TEST 3: ADMIN ZARZĄDZA UŻYTKOWNIKAMI
    // ========================================

    @Test
    void adminShouldManageUsers() {

        when(adminAccessService.isAdmin(authentication))
                .thenReturn(true);

        when(projectAccessService.getMyProjects(email))
                .thenReturn(List.of());

        var response =
                controller.getPermissions(authentication);

        assertNotNull(response.getBody());

        var permissions = response.getBody();

        assertTrue(permissions.admin());

        assertTrue(permissions.canManageUsers());

        assertEquals(11L, permissions.userId());

        assertEquals(
                "Testowy Członek",
                permissions.fullName()
        );
    }

    // ========================================
    // TEST 4: ZWYKŁY UŻYTKOWNIK NIE JEST ADMIN
    // ========================================

    @Test
    void regularUserShouldNotManageUsers() {

        when(adminAccessService.isAdmin(authentication))
                .thenReturn(false);

        when(projectAccessService.getMyProjects(email))
                .thenReturn(List.of());

        var response =
                controller.getPermissions(authentication);

        assertNotNull(response.getBody());

        assertFalse(response.getBody().admin());

        assertFalse(
                response.getBody().canManageUsers()
        );
    }

    // ========================================
    // TEST 5: RÓŻNE ROLE W RÓŻNYCH PROJEKTACH
    // ========================================

    @Test
    void shouldHandleDifferentRolesInProjects() {

        when(adminAccessService.isAdmin(authentication))
                .thenReturn(false);

        when(projectAccessService.getMyProjects(email))
                .thenReturn(List.of(

                        new ProjectAccessService.MyProjectInfo(
                                1L,
                                "Projekt A",
                                "OWNER"
                        ),

                        new ProjectAccessService.MyProjectInfo(
                                2L,
                                "Projekt B",
                                "MEMBER"
                        )
                ));

        var response =
                controller.getPermissions(authentication);

        assertNotNull(response.getBody());

        var projects = response.getBody().projects();

        assertEquals(2, projects.size());

        var owner = projects.stream()
                .filter(p -> p.projectId().equals(1L))
                .findFirst()
                .orElseThrow();

        var member = projects.stream()
                .filter(p -> p.projectId().equals(2L))
                .findFirst()
                .orElseThrow();

        assertTrue(owner.canEditProject());

        assertTrue(owner.canManageMembers());

        assertFalse(member.canEditProject());

        assertFalse(member.canManageMembers());
    }

    // ========================================
    // TEST 6: UŻYTKOWNIK BEZ PROJEKTÓW
    // ========================================

    @Test
    void userWithoutProjectsShouldHaveEmptyList() {

        when(adminAccessService.isAdmin(authentication))
                .thenReturn(false);

        when(projectAccessService.getMyProjects(email))
                .thenReturn(List.of());

        var response =
                controller.getPermissions(authentication);

        assertNotNull(response.getBody());

        assertTrue(
                response.getBody().projects().isEmpty()
        );

        assertFalse(
                response.getBody().canManageUsers()
        );
    }
}
