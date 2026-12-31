
package com.taskflow.service;

import com.taskflow.model.Task;

import com.taskflow.repository.AppUserRepository;
import com.taskflow.repository.ProjectMemberRepository;
import com.taskflow.repository.ProjectRepository;
import com.taskflow.repository.TaskRepository;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.authentication.AnonymousAuthenticationToken;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class TaskVisibilityServiceTest {

    // ========================================
    // ATRAPY REPOZYTORIOW I USLUG
    // ========================================

    private TaskRepository taskRepository;
    private ProjectRepository projectRepository;
    private AppUserRepository userRepository;
    private ProjectMemberRepository memberRepository;
    private ProjectAccessService projectAccessService;

    private TaskService taskService;

    private static final String EMAIL =
            "visibility-test@example.com";

    private static final Long PROJECT_1 = 6L;
    private static final Long PROJECT_2 = 7L;
    private static final Long FOREIGN_PROJECT = 5L;

    // ========================================
    // PRZYGOTOWANIE TESTOW
    // ========================================

    @BeforeEach
    void setUp() {

        taskRepository = mock(TaskRepository.class);
        projectRepository = mock(ProjectRepository.class);
        userRepository = mock(AppUserRepository.class);
        memberRepository = mock(ProjectMemberRepository.class);

        projectAccessService =
                mock(ProjectAccessService.class);

        taskService = new TaskService(
                taskRepository,
                projectRepository,
                userRepository,
                memberRepository,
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

    private Task createTask(Long projectId) {

        Task task = mock(Task.class);

        when(task.getProjectId())
                .thenReturn(projectId);

        return task;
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

        List<ProjectAccessService.MyProjectInfo> projects =
                java.util.Arrays.stream(projectIds)
                        .map(this::createMyProject)
                        .toList();

        when(projectAccessService.getMyProjects(EMAIL))
                .thenReturn(projects);
    }

    // ========================================
    // TEST 1 - ZADANIE WLASNEGO PROJEKTU
    // ========================================

    @Test
    void shouldShowTasksFromOwnProject() {

        allowProjects(PROJECT_1);

        Task ownTask = createTask(PROJECT_1);

        when(taskRepository.findAll())
                .thenReturn(List.of(ownTask));

        List<Task> result = taskService.getAllTasks();

        assertEquals(1, result.size());
        assertSame(ownTask, result.get(0));

        verify(projectAccessService)
                .getMyProjects(EMAIL);

        verify(taskRepository)
                .findAll();
    }

    // ========================================
    // TEST 2 - KILKA DOSTEPNYCH PROJEKTOW
    // ========================================

    @Test
    void shouldShowTasksFromMultipleOwnProjects() {

        allowProjects(PROJECT_1, PROJECT_2);

        Task firstTask = createTask(PROJECT_1);
        Task secondTask = createTask(PROJECT_2);

        when(taskRepository.findAll())
                .thenReturn(List.of(
                        firstTask,
                        secondTask
                ));

        List<Task> result = taskService.getAllTasks();

        assertEquals(2, result.size());

        assertTrue(result.contains(firstTask));
        assertTrue(result.contains(secondTask));
    }

    // ========================================
    // TEST 3 - UKRYCIE CUDZEGO PROJEKTU
    // ========================================

    @Test
    void shouldHideTasksFromForeignProjects() {

        allowProjects(PROJECT_1);

        Task ownTask = createTask(PROJECT_1);
        Task foreignTask = createTask(FOREIGN_PROJECT);

        when(taskRepository.findAll())
                .thenReturn(List.of(
                        ownTask,
                        foreignTask
                ));

        List<Task> result = taskService.getAllTasks();

        assertEquals(1, result.size());

        assertTrue(result.contains(ownTask));
        assertFalse(result.contains(foreignTask));
    }

    // ========================================
    // TEST 4 - ZADANIE BEZ PROJEKTU
    // ========================================

    @Test
    void shouldHideTasksWithoutProject() {

        allowProjects(PROJECT_1);

        Task ownTask = createTask(PROJECT_1);
        Task orphanTask = createTask(null);

        when(taskRepository.findAll())
                .thenReturn(List.of(
                        ownTask,
                        orphanTask
                ));

        List<Task> result = taskService.getAllTasks();

        assertEquals(1, result.size());

        assertTrue(result.contains(ownTask));
        assertFalse(result.contains(orphanTask));
    }

    // ========================================
    // TEST 5 - UZYTKOWNIK BEZ PROJEKTOW
    // ========================================

    @Test
    void shouldReturnEmptyListWithoutProjects() {

        when(projectAccessService.getMyProjects(EMAIL))
                .thenReturn(List.of());

        List<Task> result = taskService.getAllTasks();

        assertNotNull(result);
        assertTrue(result.isEmpty());

        // Przy braku dostepnych projektow
        // nie ma potrzeby pobierania zadan.

        verify(taskRepository, never())
                .findAll();
    }

    // ========================================
    // TEST 6 - BRAK ZADAN W REPOZYTORIUM
    // ========================================

    @Test
    void shouldReturnEmptyListWhenNoTasksExist() {

        allowProjects(PROJECT_1);

        when(taskRepository.findAll())
                .thenReturn(List.of());

        List<Task> result = taskService.getAllTasks();

        assertNotNull(result);
        assertTrue(result.isEmpty());

        verify(taskRepository)
                .findAll();
    }

    // ========================================
    // TEST 7 - BRAK LOGOWANIA
    // ========================================

    @Test
    void shouldRejectUnauthenticatedRequest() {

        SecurityContextHolder.clearContext();

        assertThrows(
                AccessDeniedException.class,
                () -> taskService.getAllTasks()
        );

        verifyNoInteractions(
                projectAccessService,
                taskRepository
        );
    }

    // ========================================
    // TEST 8 - ANONIMOWY UZYTKOWNIK
    // ========================================

    @Test
    void shouldRejectAnonymousUser() {

        var authentication =
                new AnonymousAuthenticationToken(
                        "test-key",
                        "anonymousUser",
                        List.of(() -> "ROLE_ANONYMOUS")
                );

        SecurityContextHolder.getContext()
                .setAuthentication(authentication);

        assertThrows(
                AccessDeniedException.class,
                () -> taskService.getAllTasks()
        );

        verifyNoInteractions(
                projectAccessService,
                taskRepository
        );
    }

    // TEST 9 - KILKA ZADAN TEGO SAMEGO PROJEKTU

    @Test
    void shouldShowAllTasksFromOneAllowedProject() {

        allowProjects(PROJECT_1);

        Task task1 = createTask(PROJECT_1);
        Task task2 = createTask(PROJECT_1);
        Task task3 = createTask(PROJECT_1);

        when(taskRepository.findAll())
                .thenReturn(List.of(
                        task1,
                        task2,
                        task3
                ));

        List<Task> result = taskService.getAllTasks();

        assertEquals(3, result.size());

        assertTrue(result.contains(task1));
        assertTrue(result.contains(task2));
        assertTrue(result.contains(task3));

        verify(taskRepository, times(1))
                .findAll();
    }
}
