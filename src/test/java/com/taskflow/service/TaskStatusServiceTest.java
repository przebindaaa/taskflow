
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

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

class TaskStatusServiceTest {

    // ========================================
    // REPOZYTORIA I USLUGI TESTOWE
    // ========================================

    private TaskRepository taskRepository;
    private ProjectRepository projectRepository;
    private AppUserRepository userRepository;
    private ProjectMemberRepository memberRepository;
    private ProjectAccessService projectAccessService;

    // Testujemy rzeczywisty TaskService.
    private TaskService taskService;

    private static final Long TASK_ID = 100L;
    private static final Long PROJECT_ID = 6L;

    private static final String EMAIL =
            "kanban-test@example.com";

    // ========================================
    // PRZYGOTOWANIE KAZDEGO TESTU
    // ========================================

    @BeforeEach
    void setUp() {

        taskRepository =
                mock(TaskRepository.class);

        projectRepository =
                mock(ProjectRepository.class);

        userRepository =
                mock(AppUserRepository.class);

        memberRepository =
                mock(ProjectMemberRepository.class);

        projectAccessService =
                mock(ProjectAccessService.class);

        taskService = new TaskService(
                taskRepository,
                projectRepository,
                userRepository,
                memberRepository,
                projectAccessService
        );

        // Symulacja zalogowanego uzytkownika.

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

    private Task prepareExistingTask() {

        Task task = mock(Task.class);

        when(task.getProjectId())
                .thenReturn(PROJECT_ID);

        when(taskRepository.findById(TASK_ID))
                .thenReturn(Optional.of(task));

        when(taskRepository.save(task))
                .thenReturn(task);

        return task;
    }

    private void verifyNothingSaved() {

        verify(taskRepository, never())
                .save(any(Task.class));
    }

    // ========================================
    // TEST 1 - STATUS TODO
    // ========================================

    @Test
    void shouldSetStatusToTodo() {

        Task task = prepareExistingTask();

        Task result = taskService.updateTaskStatus(
                TASK_ID,
                "todo"
        );

        assertSame(task, result);

        verify(task).setStatus("todo");

        verify(projectAccessService)
                .requireProjectMember(
                        EMAIL,
                        PROJECT_ID
                );

        verify(taskRepository, times(1))
                .save(task);
    }

    // ========================================
    // TEST 2 - STATUS PROGRESS
    // ========================================

    @Test
    void shouldSetStatusToProgress() {

        Task task = prepareExistingTask();

        Task result = taskService.updateTaskStatus(
                TASK_ID,
                "progress"
        );

        assertSame(task, result);

        verify(task).setStatus("progress");

        verify(projectAccessService)
                .requireProjectMember(
                        EMAIL,
                        PROJECT_ID
                );

        verify(taskRepository, times(1))
                .save(task);
    }

    // ========================================
    // TEST 3 - STATUS DONE
    // ========================================

    @Test
    void shouldSetStatusToDone() {

        Task task = prepareExistingTask();

        Task result = taskService.updateTaskStatus(
                TASK_ID,
                "done"
        );

        assertSame(task, result);

        verify(task).setStatus("done");

        verify(projectAccessService)
                .requireProjectMember(
                        EMAIL,
                        PROJECT_ID
                );

        verify(taskRepository, times(1))
                .save(task);
    }

    // ========================================
    // TEST 4 - NIEPOPRAWNY STATUS
    // ========================================

    @Test
    void shouldRejectInvalidStatus() {

        assertThrows(
                IllegalArgumentException.class,
                () -> taskService.updateTaskStatus(
                        TASK_ID,
                        "cancelled"
                )
        );

        // Bledny status zostaje odrzucony
        // przed odczytem zadania z repozytorium.

        verifyNoInteractions(taskRepository);
        verifyNoInteractions(projectAccessService);
    }

    // ========================================
    // TEST 5 - BRAK STATUSU
    // ========================================

    @Test
    void shouldRejectNullStatus() {

        assertThrows(
                IllegalArgumentException.class,
                () -> taskService.updateTaskStatus(
                        TASK_ID,
                        null
                )
        );

        verifyNoInteractions(taskRepository);
        verifyNoInteractions(projectAccessService);
    }

    // ========================================
    // TEST 6 - WIELKOSC LITER
    // ========================================

    @Test
    void shouldRejectIncorrectStatusCase() {

        assertThrows(
                IllegalArgumentException.class,
                () -> taskService.updateTaskStatus(
                        TASK_ID,
                        "DONE"
                )
        );

        verifyNoInteractions(taskRepository);
        verifyNoInteractions(projectAccessService);
    }

    // ========================================
    // TEST 7 - NIEISTNIEJACE ZADANIE
    // ========================================

    @Test
    void shouldReturnNullWhenTaskDoesNotExist() {

        when(taskRepository.findById(TASK_ID))
                .thenReturn(Optional.empty());

        Task result = taskService.updateTaskStatus(
                TASK_ID,
                "done"
        );

        assertNull(result);

        verify(taskRepository)
                .findById(TASK_ID);

        verifyNothingSaved();

        verifyNoInteractions(projectAccessService);
    }

    // ========================================
    // TEST 8 - BRAK DOSTEPU DO PROJEKTU
    // ========================================

    @Test
    void shouldRejectStatusChangeWithoutProjectAccess() {

        Task task = prepareExistingTask();

        doThrow(
                new AccessDeniedException(
                        "Brak dostepu do projektu."
                )
        ).when(projectAccessService)
                .requireProjectMember(
                        EMAIL,
                        PROJECT_ID
                );

        assertThrows(
                AccessDeniedException.class,
                () -> taskService.updateTaskStatus(
                        TASK_ID,
                        "done"
                )
        );

        verify(projectAccessService)
                .requireProjectMember(
                        EMAIL,
                        PROJECT_ID
                );

        verify(task, never())
                .setStatus(anyString());

        verifyNothingSaved();
    }

    // ========================================
    // TEST 9 - UZYTKOWNIK NIEZALOGOWANY
    // ========================================

    @Test
    void shouldRejectUnauthenticatedUser() {

        Task task = prepareExistingTask();

        // Usuwamy symulowane logowanie.
        SecurityContextHolder.clearContext();

        assertThrows(
                AccessDeniedException.class,
                () -> taskService.updateTaskStatus(
                        TASK_ID,
                        "progress"
                )
        );

        verify(task, never())
                .setStatus(anyString());

        verifyNothingSaved();

        // Brak loginu oznacza, ze nie mozna
        // nawet sprawdzic czlonkostwa.

        verifyNoInteractions(projectAccessService);
    }

    // ========================================
    // TEST 10 - ZADANIE BEZ PROJEKTU
    // ========================================

    @Test
    void shouldRejectTaskWithoutProject() {

        Task task = mock(Task.class);

        when(task.getProjectId())
                .thenReturn(null);

        when(taskRepository.findById(TASK_ID))
                .thenReturn(Optional.of(task));

        assertThrows(
                AccessDeniedException.class,
                () -> taskService.updateTaskStatus(
                        TASK_ID,
                        "done"
                )
        );

        verify(task, never())
                .setStatus(anyString());

        verifyNothingSaved();

        verifyNoInteractions(projectAccessService);
    }
}
