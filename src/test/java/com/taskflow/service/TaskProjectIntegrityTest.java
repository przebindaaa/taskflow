
package com.taskflow.service;

import com.taskflow.dto.TaskRequest;
import com.taskflow.model.Project;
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

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

class TaskProjectIntegrityTest {

    private TaskRepository taskRepository;
    private ProjectRepository projectRepository;
    private AppUserRepository userRepository;
    private ProjectMemberRepository memberRepository;
    private ProjectAccessService projectAccessService;

    private TaskService taskService;

    private static final Long PROJECT_ID = 6L;
    private static final Long OTHER_PROJECT_ID = 5L;
    private static final Long TASK_ID = 100L;

    private static final String EMAIL =
            "integrity-test@example.com";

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

    private TaskRequest request(
            String title,
            String description,
            Long projectId
    ) {
        return new TaskRequest(
                title,
                description,
                "Sredni",
                LocalDate.of(2027, 1, 15),
                projectId,
                null
        );
    }

    private TaskRequest validRequest(
            String title,
            String description,
            Long projectId
    ) {
        return new TaskRequest(
                title,
                description,
                "Średni",
                LocalDate.of(2027, 1, 15),
                projectId,
                null
        );
    }

    private Project prepareProject() {

        Project project = mock(Project.class);

        when(project.getId())
                .thenReturn(PROJECT_ID);

        when(projectRepository.findById(PROJECT_ID))
                .thenReturn(Optional.of(project));

        return project;
    }

    private void saveReturnsPassedTask() {

        when(taskRepository.save(any(Task.class)))
                .thenAnswer(invocation ->
                        invocation.getArgument(0)
                );
    }

    private void verifyNothingSaved() {

        verify(taskRepository, never())
                .save(any(Task.class));
    }

    // ========================================
    // TEST 1 - NIEISTNIEJACY PROJEKT
    // ========================================

    @Test
    void shouldRejectTaskForNonexistentProject() {

        when(projectRepository.findById(PROJECT_ID))
                .thenReturn(Optional.empty());

        assertThrows(
                IllegalArgumentException.class,
                () -> taskService.addTaskToProject(
                        validRequest(
                                "Zadanie testowe",
                                "Opis",
                                PROJECT_ID
                        )
                )
        );

        verify(projectRepository)
                .findById(PROJECT_ID);

        verifyNothingSaved();

        verifyNoInteractions(projectAccessService);
    }

    // ========================================
    // TEST 2 - BRAK DOSTEPU DO PROJEKTU
    // ========================================

    @Test
    void shouldRejectTaskCreationWithoutMembership() {

        prepareProject();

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
                () -> taskService.addTaskToProject(
                        validRequest(
                                "Zadanie testowe",
                                "Opis",
                                PROJECT_ID
                        )
                )
        );

        verify(projectAccessService)
                .requireProjectMember(
                        EMAIL,
                        PROJECT_ID
                );

        verifyNothingSaved();
    }

    // ========================================
    // TEST 3 - PRZYPISANIE WLASCIWEGO PROJEKTU
    // ========================================

    @Test
    void shouldLinkNewTaskToSelectedProject() {

        Project project = prepareProject();

        saveReturnsPassedTask();

        Task result = taskService.addTaskToProject(
                validRequest(
                        "Nowe zadanie",
                        "Opis",
                        PROJECT_ID
                )
        );

        assertNotNull(result);

        assertSame(
                project,
                result.getProject()
        );

        assertEquals(
                PROJECT_ID,
                result.getProjectId()
        );

        verify(projectAccessService)
                .requireProjectMember(
                        EMAIL,
                        PROJECT_ID
                );

        verify(taskRepository, times(1))
                .save(any(Task.class));
    }

    // ========================================
    // TEST 4 - USUWANIE BIALYCH ZNAKOW
    // ========================================

    @Test
    void shouldTrimTaskTitle() {

        prepareProject();
        saveReturnsPassedTask();

        Task result = taskService.addTaskToProject(
                validRequest(
                        "   Przygotowac raport   ",
                        "Opis",
                        PROJECT_ID
                )
        );

        assertEquals(
                "Przygotowac raport",
                result.getTitle()
        );

        verify(taskRepository)
                .save(any(Task.class));
    }

    // ========================================
    // TEST 5 - OPCJONALNY OPIS
    // ========================================

    @Test
    void shouldAllowEmptyDescription() {

        prepareProject();
        saveReturnsPassedTask();

        Task result = taskService.addTaskToProject(
                validRequest(
                        "Zadanie bez opisu",
                        "",
                        PROJECT_ID
                )
        );

        assertNotNull(result);

        assertEquals(
                "",
                result.getDescription()
        );

        verify(taskRepository)
                .save(any(Task.class));
    }

    // ========================================
    // TEST 6 - BLOKADA ZMIANY PROJEKTU
    // ========================================

    @Test
    void shouldRejectMovingTaskToOtherProject() {

        Task existingTask = mock(Task.class);

        Project currentProject = mock(Project.class);

        when(existingTask.getProjectId())
                .thenReturn(PROJECT_ID);

        when(existingTask.getProject())
                .thenReturn(currentProject);

        when(currentProject.getId())
                .thenReturn(PROJECT_ID);

        when(taskRepository.findById(TASK_ID))
                .thenReturn(Optional.of(existingTask));

        TaskRequest updateRequest = validRequest(
                "Zmiana projektu",
                "Opis",
                OTHER_PROJECT_ID
        );

        assertThrows(
                IllegalArgumentException.class,
                () -> taskService.updateTask(
                        TASK_ID,
                        updateRequest
                )
        );

        verify(projectAccessService)
                .requireProjectMember(
                        EMAIL,
                        PROJECT_ID
                );

        verify(existingTask, never())
                .setProject(any(Project.class));

        verify(existingTask, never())
                .setTitle(anyString());

        verifyNothingSaved();
    }

    // ========================================
    // TEST 7 - EDYCJA ZACHOWUJE PROJEKT
    // ========================================

    @Test
    void shouldKeepOriginalProjectWhenEditingTask() {

        Task existingTask = mock(Task.class);

        Project currentProject = mock(Project.class);

        when(existingTask.getProjectId())
                .thenReturn(PROJECT_ID);

        when(existingTask.getProject())
                .thenReturn(currentProject);

        when(currentProject.getId())
                .thenReturn(PROJECT_ID);

        when(taskRepository.findById(TASK_ID))
                .thenReturn(Optional.of(existingTask));

        when(taskRepository.save(existingTask))
                .thenReturn(existingTask);

        Task result = taskService.updateTask(
                TASK_ID,
                validRequest(
                        "Zmieniony tytul",
                        "Nowy opis",
                        PROJECT_ID
                )
        );

        assertSame(
                existingTask,
                result
        );

        verify(existingTask)
                .setTitle("Zmieniony tytul");

        verify(existingTask)
                .setDescription("Nowy opis");

        // Edycja zadania nie powinna
        // przepinac go do innego projektu.

        verify(existingTask, never())
                .setProject(any(Project.class));

        verify(projectAccessService, times(2))
                .requireProjectMember(
                        EMAIL,
                        PROJECT_ID
                );

        verify(taskRepository, times(1))
                .save(existingTask);
    }
}
