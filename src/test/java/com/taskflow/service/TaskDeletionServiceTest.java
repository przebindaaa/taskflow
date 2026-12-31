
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
import static org.mockito.Mockito.*;

class TaskDeletionServiceTest {

    // ========================================
    // ATRAPY REPOZYTORIOW I USLUG
    // ========================================

    private TaskRepository taskRepository;
    private ProjectRepository projectRepository;
    private AppUserRepository userRepository;
    private ProjectMemberRepository memberRepository;
    private ProjectAccessService projectAccessService;

    // Prawdziwy serwis testowany przez JUnit.
    private TaskService taskService;

    private static final Long TASK_ID = 100L;
    private static final Long PROJECT_ID = 6L;
    private static final Long OTHER_PROJECT_ID = 5L;

    private static final String EMAIL =
            "deletion-test@example.com";

    // ========================================
    // PRZYGOTOWANIE TESTOW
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

    private Task prepareExistingTask(Long projectId) {

        Task task = mock(Task.class);

        when(task.getProjectId())
                .thenReturn(projectId);

        when(taskRepository.findById(TASK_ID))
                .thenReturn(Optional.of(task));

        return task;
    }

    private void verifyNothingDeleted() {

        verify(taskRepository, never())
                .delete(any(Task.class));

        verify(taskRepository, never())
                .deleteById(anyLong());
    }

    // ========================================
    // TEST 1
    // POPRAWNE USUNIECIE ZADANIA
    // ========================================

    @Test
    void shouldDeleteTaskWhenUserHasProjectAccess() {

        Task task = prepareExistingTask(PROJECT_ID);

        boolean result = taskService.deleteTask(TASK_ID);

        assertTrue(result);

        verify(taskRepository)
                .findById(TASK_ID);

        verify(projectAccessService)
                .requireProjectMember(
                        EMAIL,
                        PROJECT_ID
                );

        verify(taskRepository, times(1))
                .delete(task);

        verify(taskRepository, never())
                .save(any(Task.class));
    }

    // ========================================
    // TEST 2
    // NIEISTNIEJACE ZADANIE
    // ========================================

    @Test
    void shouldReturnFalseWhenTaskDoesNotExist() {

        when(taskRepository.findById(TASK_ID))
                .thenReturn(Optional.empty());

        boolean result = taskService.deleteTask(TASK_ID);

        assertFalse(result);

        verify(taskRepository)
                .findById(TASK_ID);

        verifyNothingDeleted();

        // Przy braku zadania nie ma potrzeby
        // sprawdzania dostepu do projektu.

        verifyNoInteractions(projectAccessService);
    }

    // ========================================
    // TEST 3
    // BRAK UPRAWNIEN DO PROJEKTU
    // ========================================

    @Test
    void shouldRejectDeletionWithoutProjectAccess() {

        prepareExistingTask(PROJECT_ID);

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
                () -> taskService.deleteTask(TASK_ID)
        );

        verify(projectAccessService)
                .requireProjectMember(
                        EMAIL,
                        PROJECT_ID
                );

        verifyNothingDeleted();
    }

    // ========================================
    // TEST 4
    // BRAK ZALOGOWANEGO UZYTKOWNIKA
    // ========================================

    @Test
    void shouldRejectDeletionWithoutAuthentication() {

        prepareExistingTask(PROJECT_ID);

        SecurityContextHolder.clearContext();

        assertThrows(
                AccessDeniedException.class,
                () -> taskService.deleteTask(TASK_ID)
        );

        verifyNothingDeleted();

        verifyNoInteractions(projectAccessService);
    }

    // ========================================
    // TEST 5
    // UZYTKOWNIK NIEUWIERZYTELNIONY
    // ========================================

    @Test
    void shouldRejectDeletionWithUnauthenticatedToken() {

        prepareExistingTask(PROJECT_ID);

        // Konstruktor z dwoma argumentami
        // tworzy token nieuwierzytelniony.

        var authentication =
                new UsernamePasswordAuthenticationToken(
                        EMAIL,
                        "test-password"
                );

        SecurityContextHolder.getContext()
                .setAuthentication(authentication);

        assertFalse(authentication.isAuthenticated());

        assertThrows(
                AccessDeniedException.class,
                () -> taskService.deleteTask(TASK_ID)
        );

        verifyNothingDeleted();

        verifyNoInteractions(projectAccessService);
    }

    // ========================================
    // TEST 6
    // ZADANIE BEZ PROJEKTU
    // ========================================

    @Test
    void shouldRejectDeletionOfTaskWithoutProject() {

        prepareExistingTask(null);

        assertThrows(
                AccessDeniedException.class,
                () -> taskService.deleteTask(TASK_ID)
        );

        verifyNothingDeleted();

        verifyNoInteractions(projectAccessService);
    }

    // ========================================
    // TEST 7
    // SPRAWDZANIE WLASCIWEGO PROJEKTU
    // ========================================

    @Test
    void shouldCheckAccessToTasksActualProject() {

        // Zadanie nalezy do projektu 5,
        // a nie do projektu 6.

        Task task = prepareExistingTask(
                OTHER_PROJECT_ID
        );

        doThrow(
                new AccessDeniedException(
                        "Brak dostepu do projektu 5."
                )
        ).when(projectAccessService)
                .requireProjectMember(
                        EMAIL,
                        OTHER_PROJECT_ID
                );

        assertThrows(
                AccessDeniedException.class,
                () -> taskService.deleteTask(TASK_ID)
        );

        verify(projectAccessService)
                .requireProjectMember(
                        EMAIL,
                        OTHER_PROJECT_ID
                );

        // Nie wolno sprawdzac zamiast tego
        // uprawnien do innego projektu.

        verify(projectAccessService, never())
                .requireProjectMember(
                        EMAIL,
                        PROJECT_ID
                );

        verify(taskRepository, never())
                .delete(task);
    }

    // ========================================
    // TEST 8
    // BLAD PODCZAS USUWANIA
    // ========================================

    @Test
    void shouldPropagateRepositoryDeletionError() {

        Task task = prepareExistingTask(PROJECT_ID);

        doThrow(
                new IllegalStateException(
                        "Symulowany blad repozytorium."
                )
        ).when(taskRepository)
                .delete(task);

        IllegalStateException exception =
                assertThrows(
                        IllegalStateException.class,
                        () -> taskService.deleteTask(TASK_ID)
                );

        assertEquals(
                "Symulowany blad repozytorium.",
                exception.getMessage()
        );

        verify(projectAccessService)
                .requireProjectMember(
                        EMAIL,
                        PROJECT_ID
                );

        verify(taskRepository, times(1))
                .delete(task);
    }
}
