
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
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class ProjectVisibilityServiceTest {

    // ========================================
    // ATRAPY REPOZYTORIOW I USLUG
    // ========================================

    private ProjectRepository projectRepository;
    private TaskRepository taskRepository;
    private ProjectMemberRepository memberRepository;
    private LoginAccountRepository loginAccountRepository;
    private ProjectAccessService projectAccessService;

    // Testujemy rzeczywisty ProjectService.
    private ProjectService projectService;

    private static final String EMAIL =
            "project-visibility@example.com";

    private static final Long PROJECT_1 = 6L;
    private static final Long PROJECT_2 = 7L;
    private static final Long FOREIGN_PROJECT = 5L;

    // ========================================
    // PRZYGOTOWANIE KAZDEGO TESTU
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

        // Symulujemy zalogowanego uzytkownika.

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

    private Project createProject(
            Long id,
            String name
    ) {

        Project project = new Project();

        project.setId(id);
        project.setName(name);

        return project;
    }

    private ProjectAccessService.MyProjectInfo
    createMyProject(Long projectId) {

        ProjectAccessService.MyProjectInfo project =
                mock(ProjectAccessService.MyProjectInfo.class);

        when(project.projectId())
                .thenReturn(projectId);

        return project;
    }

    private void allowProjects(Long... projectIds) {

        List<ProjectAccessService.MyProjectInfo>
                projects = new ArrayList<>();

        for (Long projectId : projectIds) {

            projects.add(
                    createMyProject(projectId)
            );
        }

        when(projectAccessService.getMyProjects(EMAIL))
                .thenReturn(projects);
    }

    // ========================================
    // TEST 1 - JEDEN DOSTEPNY PROJEKT
    // ========================================

    @Test
    void shouldShowOwnProject() {

        allowProjects(PROJECT_1);

        Project ownProject = createProject(
                PROJECT_1,
                "Moj projekt"
        );

        when(projectRepository.findAll())
                .thenReturn(List.of(ownProject));

        List<Project> result =
                projectService.getAllProjects();

        assertEquals(1, result.size());

        assertSame(
                ownProject,
                result.get(0)
        );

        verify(projectAccessService)
                .getMyProjects(EMAIL);

        verify(projectRepository)
                .findAll();
    }

    // ========================================
    // TEST 2 - KILKA DOSTEPNYCH PROJEKTOW
    // ========================================

    @Test
    void shouldShowMultipleOwnProjects() {

        allowProjects(
                PROJECT_1,
                PROJECT_2
        );

        Project firstProject = createProject(
                PROJECT_1,
                "Projekt pierwszy"
        );

        Project secondProject = createProject(
                PROJECT_2,
                "Projekt drugi"
        );

        when(projectRepository.findAll())
                .thenReturn(List.of(
                        firstProject,
                        secondProject
                ));

        List<Project> result =
                projectService.getAllProjects();

        assertEquals(2, result.size());

        assertTrue(
                result.contains(firstProject)
        );

        assertTrue(
                result.contains(secondProject)
        );
    }

    // ========================================
    // TEST 3 - UKRYCIE CUDZEGO PROJEKTU
    // ========================================

    @Test
    void shouldHideForeignProject() {

        allowProjects(PROJECT_1);

        Project ownProject = createProject(
                PROJECT_1,
                "Moj projekt"
        );

        Project foreignProject = createProject(
                FOREIGN_PROJECT,
                "Cudzy projekt"
        );

        when(projectRepository.findAll())
                .thenReturn(List.of(
                        ownProject,
                        foreignProject
                ));

        List<Project> result =
                projectService.getAllProjects();

        assertEquals(1, result.size());

        assertTrue(
                result.contains(ownProject)
        );

        assertFalse(
                result.contains(foreignProject)
        );
    }

    // ========================================
    // TEST 4 - BRAK CZLONKOSTWA
    // ========================================

    @Test
    void shouldReturnEmptyListWithoutMemberships() {

        when(projectAccessService.getMyProjects(EMAIL))
                .thenReturn(List.of());

        List<Project> result =
                projectService.getAllProjects();

        assertNotNull(result);
        assertTrue(result.isEmpty());

        // Przy braku czlonkostwa nie
        // pobieramy wszystkich projektow.

        verify(projectRepository, never())
                .findAll();
    }

    // ========================================
    // TEST 5 - PUSTE REPOZYTORIUM
    // ========================================

    @Test
    void shouldReturnEmptyListWhenRepositoryIsEmpty() {

        allowProjects(PROJECT_1);

        when(projectRepository.findAll())
                .thenReturn(List.of());

        List<Project> result =
                projectService.getAllProjects();

        assertNotNull(result);
        assertTrue(result.isEmpty());

        verify(projectRepository)
                .findAll();
    }

    // ========================================
    // TEST 6 - MIESZANE DANE PROJEKTOW
    // ========================================

    @Test
    void shouldReturnOnlyAllowedProjectsFromMixedList() {

        allowProjects(
                PROJECT_1,
                PROJECT_2
        );

        Project firstAllowed = createProject(
                PROJECT_1,
                "Projekt A"
        );

        Project foreign = createProject(
                FOREIGN_PROJECT,
                "Projekt obcy"
        );

        Project secondAllowed = createProject(
                PROJECT_2,
                "Projekt B"
        );

        when(projectRepository.findAll())
                .thenReturn(List.of(
                        firstAllowed,
                        foreign,
                        secondAllowed
                ));

        List<Project> result =
                projectService.getAllProjects();

        assertEquals(2, result.size());

        assertEquals(
                List.of(
                        firstAllowed,
                        secondAllowed
                ),
                result
        );

        assertFalse(
                result.contains(foreign)
        );
    }

    // ========================================
    // TEST 7 - UZYTKOWNIK NIEZALOGOWANY
    // ========================================

    @Test
    void shouldRejectUnauthenticatedUser() {

        SecurityContextHolder.clearContext();

        assertThrows(
                AccessDeniedException.class,
                () -> projectService.getAllProjects()
        );

        verifyNoInteractions(
                projectAccessService,
                projectRepository
        );
    }

    // ========================================
    // TEST 8 - UZYTKOWNIK ANONIMOWY
    // ========================================

    @Test
    void shouldRejectAnonymousUser() {

        var authentication =
                new AnonymousAuthenticationToken(
                        "test-key",
                        "anonymousUser",
                        List.of(
                                new SimpleGrantedAuthority(
                                        "ROLE_ANONYMOUS"
                                )
                        )
                );

        SecurityContextHolder.getContext()
                .setAuthentication(authentication);

        assertThrows(
                AccessDeniedException.class,
                () -> projectService.getAllProjects()
        );

        verifyNoInteractions(
                projectAccessService,
                projectRepository
        );
    }

    // ========================================
    // TEST 9 - PROJEKT BEZ IDENTYFIKATORA
    // ========================================

    @Test
    void shouldHideProjectWithoutId() {

        allowProjects(PROJECT_1);

        Project ownProject = createProject(
                PROJECT_1,
                "Poprawny projekt"
        );

        Project projectWithoutId = createProject(
                null,
                "Projekt bez ID"
        );

        when(projectRepository.findAll())
                .thenReturn(List.of(
                        ownProject,
                        projectWithoutId
                ));

        List<Project> result =
                projectService.getAllProjects();

        assertEquals(1, result.size());

        assertSame(
                ownProject,
                result.get(0)
        );

        assertFalse(
                result.contains(projectWithoutId)
        );

        verify(projectRepository)
                .findAll();
    }
}
