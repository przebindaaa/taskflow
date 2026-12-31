
package com.taskflow.service;

import com.taskflow.model.AppUser;
import com.taskflow.model.LoginAccount;
import com.taskflow.model.Project;
import com.taskflow.model.ProjectMember;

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
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

class ProjectServiceTest {

    private ProjectRepository projectRepository;
    private TaskRepository taskRepository;
    private ProjectMemberRepository memberRepository;
    private LoginAccountRepository loginAccountRepository;
    private ProjectAccessService projectAccessService;

    private ProjectService projectService;

    private static final Long PROJECT_ID = 6L;

    private static final String EMAIL =
            "project-test@example.com";

    // ========================================
    // PRZYGOTOWANIE TESTOW
    // ========================================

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

        var authentication =
                new UsernamePasswordAuthenticationToken(
                        EMAIL,
                        null,
                        List.of()
                );

        SecurityContextHolder.getContext()
                .setAuthentication(authentication);
    }

    @AfterEach
    void tearDown() {
        SecurityContextHolder.clearContext();
    }

    // ========================================
    // METODY POMOCNICZE
    // ========================================

    private Project newProject(
            String name,
            String description
    ) {

        Project project = new Project();

        project.setName(name);
        project.setDescription(description);

        return project;
    }

    private Project existingProject() {

        Project project = newProject(
                "Projekt testowy",
                "Opis projektu"
        );

        project.setId(PROJECT_ID);

        when(projectRepository.findById(PROJECT_ID))
                .thenReturn(Optional.of(project));

        return project;
    }

    private void prepareEnabledAccount() {

        LoginAccount account =
                mock(LoginAccount.class);

        AppUser user =
                mock(AppUser.class);

        when(loginAccountRepository
                .findByUser_EmailIgnoreCase(EMAIL))
                .thenReturn(Optional.of(account));

        when(account.isEnabled())
                .thenReturn(true);

        when(account.getUser())
                .thenReturn(user);
    }

    private void verifyNoProjectCreation() {

        verify(projectRepository, never())
                .saveAndFlush(any(Project.class));

        verify(memberRepository, never())
                .saveAndFlush(any(ProjectMember.class));
    }

    // ========================================
    // TEST 1 - UTWORZENIE PROJEKTU
    // ========================================

    @Test
    void shouldCreateProjectAndOwnerMembership() {

        prepareEnabledAccount();

        Project input = newProject(
                "   Nowy projekt   ",
                "Opis"
        );

        when(projectRepository.saveAndFlush(
                any(Project.class)
        )).thenAnswer(invocation ->
                invocation.getArgument(0)
        );

        Project result =
                projectService.addProject(input);

        assertNotNull(result);

        assertEquals(
                "Nowy projekt",
                result.getName()
        );

        assertNull(result.getId());

        verify(projectRepository, times(1))
                .saveAndFlush(input);

        verify(memberRepository, times(1))
                .saveAndFlush(any(ProjectMember.class));
    }

    // ========================================
    // TEST 2 - PUSTA NAZWA
    // ========================================

    @Test
    void shouldRejectBlankProjectName() {

        Project input = newProject(
                "   ",
                "Opis"
        );

        assertThrows(
                IllegalArgumentException.class,
                () -> projectService.addProject(input)
        );

        verifyNoProjectCreation();

        verifyNoInteractions(
                loginAccountRepository
        );
    }

    // ========================================
    // TEST 3 - NAZWA PONAD 100 ZNAKOW
    // ========================================

    @Test
    void shouldRejectProjectNameLongerThan100() {

        Project input = newProject(
                "A".repeat(101),
                "Opis"
        );

        assertThrows(
                IllegalArgumentException.class,
                () -> projectService.addProject(input)
        );

        verifyNoProjectCreation();
    }

    // ========================================
    // TEST 4 - BRAK KONTA LOGOWANIA
    // ========================================

    @Test
    void shouldRejectCreationWithoutLoginAccount() {

        Project input = newProject(
                "Poprawna nazwa",
                "Opis"
        );

        when(loginAccountRepository
                .findByUser_EmailIgnoreCase(EMAIL))
                .thenReturn(Optional.empty());

        assertThrows(
                AccessDeniedException.class,
                () -> projectService.addProject(input)
        );

        verifyNoProjectCreation();
    }

    // ========================================
    // TEST 5 - KONTO WYLACZONE
    // ========================================

    @Test
    void shouldRejectCreationForDisabledAccount() {

        LoginAccount account =
                mock(LoginAccount.class);

        when(loginAccountRepository
                .findByUser_EmailIgnoreCase(EMAIL))
                .thenReturn(Optional.of(account));

        when(account.isEnabled())
                .thenReturn(false);

        Project input = newProject(
                "Poprawna nazwa",
                "Opis"
        );

        assertThrows(
                AccessDeniedException.class,
                () -> projectService.addProject(input)
        );

        verifyNoProjectCreation();
    }

    // ========================================
    // TEST 6 - EDYCJA PRZEZ OWNER
    // ========================================

    @Test
    void shouldUpdateProjectForOwner() {

        Project existing = existingProject();

        Project updated = newProject(
                "   Nowa nazwa   ",
                "Nowy opis"
        );

        when(projectRepository.save(existing))
                .thenReturn(existing);

        Project result =
                projectService.updateProject(
                        PROJECT_ID,
                        updated
                );

        assertSame(existing, result);

        assertEquals(
                "Nowa nazwa",
                existing.getName()
        );

        assertEquals(
                "Nowy opis",
                existing.getDescription()
        );

        verify(projectAccessService)
                .requireProjectOwner(
                        EMAIL,
                        PROJECT_ID
                );

        verify(projectRepository)
                .save(existing);
    }

    // ========================================
    // TEST 7 - NIEISTNIEJACY PROJEKT
    // ========================================

    @Test
    void shouldReturnNullWhenEditingMissingProject() {

        when(projectRepository.findById(PROJECT_ID))
                .thenReturn(Optional.empty());

        Project result =
                projectService.updateProject(
                        PROJECT_ID,
                        newProject("Nowa nazwa", "Opis")
                );

        assertNull(result);

        verify(projectRepository, never())
                .save(any(Project.class));

        verifyNoInteractions(projectAccessService);
    }

    // ========================================
    // TEST 8 - EDYCJA BEZ ROLI OWNER
    // ========================================

    @Test
    void shouldRejectUpdateWithoutOwnerRole() {

        Project existing = existingProject();

        String originalName =
                existing.getName();

        doThrow(
                new AccessDeniedException(
                        "Brak roli OWNER."
                )
        ).when(projectAccessService)
                .requireProjectOwner(
                        EMAIL,
                        PROJECT_ID
                );

        assertThrows(
                AccessDeniedException.class,
                () -> projectService.updateProject(
                        PROJECT_ID,
                        newProject("Nielegalna zmiana", "Opis")
                )
        );

        assertEquals(
                originalName,
                existing.getName()
        );

        verify(projectRepository, never())
                .save(any(Project.class));
    }

    // ========================================
    // TEST 9 - USUWANIE NIEISTNIEJACEGO
    // ========================================

    @Test
    void shouldReturnFalseForMissingProject() {

        when(projectRepository.findById(PROJECT_ID))
                .thenReturn(Optional.empty());

        boolean deleted =
                projectService.deleteProject(PROJECT_ID);

        assertFalse(deleted);

        verify(projectRepository, never())
                .delete(any(Project.class));

        verifyNoInteractions(projectAccessService);
    }

    // ========================================
    // TEST 10 - PROJEKT Z ZADANIAMI
    // ========================================

    @Test
    void shouldRejectDeletingProjectWithTasks() {

        Project existing = existingProject();

        when(taskRepository.existsByProject_Id(PROJECT_ID))
                .thenReturn(true);

        assertThrows(
                IllegalStateException.class,
                () -> projectService.deleteProject(PROJECT_ID)
        );

        verify(projectAccessService)
                .requireProjectOwner(
                        EMAIL,
                        PROJECT_ID
                );

        verify(projectRepository, never())
                .delete(existing);

        // Przy istniejacych zadaniach nie
        // wolno rozpoczynac usuwania czlonkow.

        verify(memberRepository, never())
                .findByProject_Id(PROJECT_ID);

        verify(memberRepository, never())
                .deleteAll(anyCollection());
    }

    // ========================================
    // TEST 11 - OWNER USUWA PROJEKT
    // Z CZLONKAMI, ALE BEZ ZADAN
    // ========================================

    @Test
    void shouldDeleteProjectWithMembersWhenNoTasks() {

        Project existing = existingProject();

        ProjectMember owner =
                mock(ProjectMember.class);

        ProjectMember member =
                mock(ProjectMember.class);

        List<ProjectMember> memberships =
                List.of(owner, member);

        when(memberRepository.findByProject_Id(PROJECT_ID))
                .thenReturn(memberships);

        boolean deleted =
                projectService.deleteProject(PROJECT_ID);

        assertTrue(deleted);

        // Sprawdzamy kolejnosc operacji:
        // OWNER, zadania, czlonkostwa, projekt.

        var order = inOrder(
                projectAccessService,
                taskRepository,
                memberRepository,
                projectRepository
        );

        order.verify(projectAccessService)
                .requireProjectOwner(
                        EMAIL,
                        PROJECT_ID
                );

        order.verify(taskRepository)
                .existsByProject_Id(PROJECT_ID);

        order.verify(memberRepository)
                .findByProject_Id(PROJECT_ID);

        order.verify(memberRepository)
                .deleteAll(memberships);

        order.verify(memberRepository)
                .flush();

        order.verify(projectRepository)
                .delete(existing);

        order.verify(projectRepository)
                .flush();
    }

    // ========================================
    // TEST 12 - USUWANIE PUSTEGO PROJEKTU
    // ========================================

    @Test
    void shouldDeleteEmptyProjectForOwner() {

        Project existing = existingProject();

        when(memberRepository.findByProject_Id(PROJECT_ID))
                .thenReturn(List.of());

        boolean deleted =
                projectService.deleteProject(PROJECT_ID);

        assertTrue(deleted);

        verify(projectAccessService)
                .requireProjectOwner(
                        EMAIL,
                        PROJECT_ID
                );

        verify(projectRepository, times(1))
                .delete(existing);

        verify(projectRepository, times(1))
                .flush();

        // Gdy nie ma czlonkow,
        // nie wywolujemy ich usuwania.

        verify(memberRepository, never())
                .deleteAll(anyCollection());

        verify(memberRepository, never())
                .flush();
    }
}
