
package com.taskflow.service;

import com.taskflow.dto.TaskRequest;
import com.taskflow.model.AppUser;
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

class TaskAssigneeServiceTest {

    // ========================================
    // ATRAPY ZALEZNOSCI
    // ========================================

    private TaskRepository taskRepository;
    private ProjectRepository projectRepository;
    private AppUserRepository userRepository;
    private ProjectMemberRepository memberRepository;
    private ProjectAccessService projectAccessService;

    // Prawdziwy TaskService.
    private TaskService taskService;

    private static final Long PROJECT_ID = 6L;
    private static final Long TASK_ID = 100L;
    private static final Long USER_ID = 11L;
    private static final Long OTHER_USER_ID = 12L;

    private static final String EMAIL =
            "assignee-test@example.com";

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

    private TaskRequest createRequest(Long assigneeId) {

        return new TaskRequest(
                "Test przypisania zadania",
                "Opis testowego zadania",
                "Średni",
                LocalDate.of(2027, 1, 15),
                PROJECT_ID,
                assigneeId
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

    private Task prepareExistingTask() {

        Task task = mock(Task.class);

        Project project = mock(Project.class);

        when(task.getProjectId())
                .thenReturn(PROJECT_ID);

        when(task.getProject())
                .thenReturn(project);

        when(project.getId())
                .thenReturn(PROJECT_ID);

        when(taskRepository.findById(TASK_ID))
                .thenReturn(Optional.of(task));

        return task;
    }

    private AppUser prepareExistingUser(Long userId) {

        AppUser user = mock(AppUser.class);

        when(userRepository.findById(userId))
                .thenReturn(Optional.of(user));

        return user;
    }

    private void prepareSaveResult() {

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
    // TEST 1
    // TWORZENIE ZADANIA BEZ WYKONAWCY
    // ========================================

    @Test
    void shouldCreateTaskWithoutAssignee() {

        prepareProject();
        prepareSaveResult();

        Task result = taskService.addTaskToProject(
                createRequest(null)
        );

        assertNotNull(result);
        assertNull(result.getAssignee());

        assertEquals(
                "todo",
                result.getStatus()
        );

        verify(taskRepository, times(1))
                .save(any(Task.class));

        verifyNoInteractions(
                userRepository,
                memberRepository
        );
    }

    // ========================================
    // TEST 2
    // PRZYPISANIE CZLONKA ZESPOLU
    // ========================================

    @Test
    void shouldAssignProjectMemberToTask() {

        prepareProject();

        AppUser user = prepareExistingUser(USER_ID);

        when(memberRepository
                .existsByProject_IdAndUser_Id(
                        PROJECT_ID,
                        USER_ID
                ))
                .thenReturn(true);

        prepareSaveResult();

        Task result = taskService.addTaskToProject(
                createRequest(USER_ID)
        );

        assertNotNull(result);

        assertSame(
                user,
                result.getAssignee()
        );

        verify(memberRepository)
                .existsByProject_IdAndUser_Id(
                        PROJECT_ID,
                        USER_ID
                );

        verify(taskRepository, times(1))
                .save(any(Task.class));
    }

    // ========================================
    // TEST 3
    // NIEISTNIEJACY WYKONAWCA
    // ========================================

    @Test
    void shouldRejectNonexistentAssignee() {

        prepareProject();

        when(userRepository.findById(USER_ID))
                .thenReturn(Optional.empty());

        IllegalArgumentException exception =
                assertThrows(
                        IllegalArgumentException.class,
                        () -> taskService.addTaskToProject(
                                createRequest(USER_ID)
                        )
                );

        assertEquals(
                "Wybrany użytkownik nie istnieje.",
                exception.getMessage()
        );

        verifyNothingSaved();

        verifyNoInteractions(memberRepository);
    }

    // ========================================
    // TEST 4
    // WYKONAWCA SPOZA ZESPOLU
    // ========================================

    @Test
    void shouldRejectUserOutsideProjectTeam() {

        prepareProject();
        prepareExistingUser(USER_ID);

        when(memberRepository
                .existsByProject_IdAndUser_Id(
                        PROJECT_ID,
                        USER_ID
                ))
                .thenReturn(false);

        assertThrows(
                IllegalArgumentException.class,
                () -> taskService.addTaskToProject(
                        createRequest(USER_ID)
                )
        );

        verify(memberRepository)
                .existsByProject_IdAndUser_Id(
                        PROJECT_ID,
                        USER_ID
                );

        verifyNothingSaved();
    }

    // ========================================
    // TEST 5
    // ZMIANA WYKONAWCY NA INNEGO CZLONKA
    // ========================================

    @Test
    void shouldChangeAssigneeToAnotherMember() {

        Task task = prepareExistingTask();

        AppUser newAssignee =
                prepareExistingUser(OTHER_USER_ID);

        when(memberRepository
                .existsByProject_IdAndUser_Id(
                        PROJECT_ID,
                        OTHER_USER_ID
                ))
                .thenReturn(true);

        prepareSaveResult();

        Task result =
                taskService.updateTaskAssignee(
                        TASK_ID,
                        OTHER_USER_ID
                );

        assertSame(task, result);

        verify(task).setAssignee(newAssignee);

        verify(projectAccessService)
                .requireProjectMember(
                        EMAIL,
                        PROJECT_ID
                );

        verify(taskRepository, times(1))
                .save(task);
    }

    // ========================================
    // TEST 6
    // USUNIECIE PRZYPISANIA WYKONAWCY
    // ========================================

    @Test
    void shouldRemoveAssigneeFromTask() {

        Task task = prepareExistingTask();

        prepareSaveResult();

        Task result =
                taskService.updateTaskAssignee(
                        TASK_ID,
                        null
                );

        assertSame(task, result);

        verify(task).setAssignee(null);

        verify(taskRepository, times(1))
                .save(task);

        verifyNoInteractions(
                userRepository,
                memberRepository
        );
    }

    // ========================================
    // TEST 7
    // ZMIANA WYKONAWCY NA OSOBE SPOZA ZESPOLU
    // ========================================

    @Test
    void shouldRejectChangingAssigneeToOutsider() {

        Task task = prepareExistingTask();

        prepareExistingUser(OTHER_USER_ID);

        when(memberRepository
                .existsByProject_IdAndUser_Id(
                        PROJECT_ID,
                        OTHER_USER_ID
                ))
                .thenReturn(false);

        assertThrows(
                IllegalArgumentException.class,
                () -> taskService.updateTaskAssignee(
                        TASK_ID,
                        OTHER_USER_ID
                )
        );

        verify(task, never())
                .setAssignee(any());

        verifyNothingSaved();
    }

    // ========================================
    // TEST 8
    // BRAK DOSTEPU DO PROJEKTU
    // ========================================

    @Test
    void shouldRejectTaskCreationWithoutProjectAccess() {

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
                        createRequest(null)
                )
        );

        verify(projectAccessService)
                .requireProjectMember(
                        EMAIL,
                        PROJECT_ID
                );

        verifyNothingSaved();

        verifyNoInteractions(
                userRepository,
                memberRepository
        );
    }
}
