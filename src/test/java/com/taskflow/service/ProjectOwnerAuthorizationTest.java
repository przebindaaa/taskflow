
package com.taskflow.service;

import com.taskflow.model.Project;

import com.taskflow.repository.LoginAccountRepository;
import com.taskflow.repository.ProjectMemberRepository;
import com.taskflow.repository.ProjectRepository;
import com.taskflow.repository.TaskRepository;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class ProjectOwnerAuthorizationTest {

    private ProjectRepository projectRepository;
    private TaskRepository taskRepository;
    private ProjectMemberRepository memberRepository;
    private LoginAccountRepository loginAccountRepository;
    private ProjectAccessService projectAccessService;

    private ProjectService projectService;

    private static final Long PROJECT_ID = 6L;
    private static final Long OTHER_PROJECT_ID = 5L;

    private static final String EMAIL =
            "owner-security-test@example.com";

    @BeforeEach
    void setUp() {

        projectRepository =
                mock(ProjectRepository.class);

        taskRepository =
                mock(TaskRepository.class);

        memberRepository =
                mock(ProjectMemberRepository.class);

        loginAccountRepository =
                mock(LoginAccountRepository.class);

        projectAccessService =
                mock(ProjectAccessService.class);

        projectService = new ProjectService(
                projectRepository,
                taskRepository,
                memberRepository,
                loginAccountRepository,
                projectAccessService
        );

        loginAs(EMAIL);
    }

    @AfterEach
    void tearDown() {
        SecurityContextHolder.clearContext();
    }

    // ========================================
    // METODY POMOCNICZE
    // ========================================

    private void loginAs(String email) {

        var authentication =
                new UsernamePasswordAuthenticationToken(
                        email,
                        null,
                        List.of()
                );

        SecurityContextHolder.getContext()
                .setAuthentication(authentication);
    }

    private Project createProject(
            Long id,
            String name
    ) {

        Project project = new Project();
        project.setId(id);
        project.setName(name);
        project.setDescription("Opis projektu");

        return project;
    }

    private Project prepareExistingProject(Long id) {

        Project project = createProject(
                id,
                "Oryginalna nazwa"
        );

        when(projectRepository.findById(id))
                .thenReturn(Optional.of(project));

        return project;
    }

    private Project updateData() {

        return createProject(
                null,
                "Nowa nazwa"
        );
    }

    private void denyOwnerAccess(Long id) {

        doThrow(
                new AccessDeniedException(
                        "Brak roli OWNER."
                )
        ).when(projectAccessService)
                .requireProjectOwner(
                        EMAIL,
                        id
                );
    }

    private void verifyNothingSavedOrDeleted() {

        verify(projectRepository, never())
                .save(any(Project.class));

        verify(projectRepository, never())
                .delete(any(Project.class));

        verify(projectRepository, never())
                .flush();
    }

    // ========================================
    // TEST 1 - MEMBER NIE EDYTUJE PROJEKTU
    // ========================================

    @Test
    void memberShouldNotUpdateProject() {

        Project project =
                prepareExistingProject(PROJECT_ID);

        denyOwnerAccess(PROJECT_ID);

        assertThrows(
                AccessDeniedException.class,
                () -> projectService.updateProject(
                        PROJECT_ID,
                        updateData()
                )
        );

        assertEquals(
                "Oryginalna nazwa",
                project.getName()
        );

        verify(projectAccessService)
                .requireProjectOwner(
                        EMAIL,
                        PROJECT_ID
                );

        verifyNothingSavedOrDeleted();
    }

    // ========================================
    // TEST 2 - MEMBER NIE USUWA PROJEKTU
    // ========================================

    @Test
    void memberShouldNotDeleteProject() {

        prepareExistingProject(PROJECT_ID);

        denyOwnerAccess(PROJECT_ID);

        assertThrows(
                AccessDeniedException.class,
                () -> projectService.deleteProject(
                        PROJECT_ID
                )
        );

        verify(projectAccessService)
                .requireProjectOwner(
                        EMAIL,
                        PROJECT_ID
                );

        // Odmowa następuje przed sprawdzaniem
        // powiązań projektu z zadaniami.

        verifyNoInteractions(
                taskRepository,
                memberRepository
        );

        verifyNothingSavedOrDeleted();
    }

    // ========================================
    // TEST 3 - BRAK LOGOWANIA A EDYCJA
    // ========================================

    @Test
    void unauthenticatedUserShouldNotUpdateProject() {

        Project project =
                prepareExistingProject(PROJECT_ID);

        SecurityContextHolder.clearContext();

        assertThrows(
                AccessDeniedException.class,
                () -> projectService.updateProject(
                        PROJECT_ID,
                        updateData()
                )
        );

        assertEquals(
                "Oryginalna nazwa",
                project.getName()
        );

        verifyNoInteractions(projectAccessService);

        verifyNothingSavedOrDeleted();
    }

    // ========================================
    // TEST 4 - BRAK LOGOWANIA A USUWANIE
    // ========================================

    @Test
    void unauthenticatedUserShouldNotDeleteProject() {

        prepareExistingProject(PROJECT_ID);

        SecurityContextHolder.clearContext();

        assertThrows(
                AccessDeniedException.class,
                () -> projectService.deleteProject(
                        PROJECT_ID
                )
        );

        verifyNoInteractions(projectAccessService);

        verifyNothingSavedOrDeleted();
    }

    // ========================================
    // TEST 5 - PROJEKT NIE ISTNIEJE
    // ========================================

    @Test
    void missingProjectShouldNotBeUpdated() {

        when(projectRepository.findById(PROJECT_ID))
                .thenReturn(Optional.empty());

        Project result = projectService.updateProject(
                PROJECT_ID,
                updateData()
        );

        assertNull(result);

        verifyNoInteractions(projectAccessService);

        verifyNothingSavedOrDeleted();
    }

    // ========================================
    // TEST 6 - PROJEKT NIE ISTNIEJE
    // ========================================

    @Test
    void missingProjectShouldNotBeDeleted() {

        when(projectRepository.findById(PROJECT_ID))
                .thenReturn(Optional.empty());

        boolean deleted = projectService.deleteProject(
                PROJECT_ID
        );

        assertFalse(deleted);

        verifyNoInteractions(projectAccessService);

        verifyNothingSavedOrDeleted();
    }

    // ========================================
    // TEST 7 - OWNER MOZE EDYTOWAC
    // ========================================

    @Test
    void ownerShouldUpdateProject() {

        Project project =
                prepareExistingProject(PROJECT_ID);

        when(projectRepository.save(project))
                .thenReturn(project);

        Project result = projectService.updateProject(
                PROJECT_ID,
                updateData()
        );

        assertSame(project, result);

        assertEquals(
                "Nowa nazwa",
                result.getName()
        );

        verify(projectAccessService)
                .requireProjectOwner(
                        EMAIL,
                        PROJECT_ID
                );

        verify(projectRepository, times(1))
                .save(project);
    }

    // ========================================
    // TEST 8 - UPRAWNIENIA DO WLASCIWEGO ID
    // ========================================

    @Test
    void shouldCheckOwnerAccessForActualProjectId() {

        prepareExistingProject(OTHER_PROJECT_ID);

        // Symulujemy brak uprawnienia OWNER
        // do projektu o identyfikatorze 5.

        denyOwnerAccess(OTHER_PROJECT_ID);

        assertThrows(
                AccessDeniedException.class,
                () -> projectService.deleteProject(
                        OTHER_PROJECT_ID
                )
        );

        verify(projectAccessService)
                .requireProjectOwner(
                        EMAIL,
                        OTHER_PROJECT_ID
                );

        verify(projectAccessService, never())
                .requireProjectOwner(
                        EMAIL,
                        PROJECT_ID
                );

        verifyNothingSavedOrDeleted();
    }
}
