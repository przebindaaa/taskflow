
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

import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

class TaskServiceValidationTest {

    // ========================================
    // ATRAPY REPOZYTORIÓW
    // ========================================

    private TaskRepository taskRepository;
    private ProjectRepository projectRepository;
    private AppUserRepository userRepository;
    private ProjectMemberRepository memberRepository;
    private ProjectAccessService projectAccessService;

    // Prawdziwa usługa, którą testujemy.
    private TaskService taskService;

    private static final Long PROJECT_ID = 6L;
    private static final Long OTHER_PROJECT_ID = 5L;

    private static final String EMAIL =
            "test-member@example.com";

    // ========================================
    // PRZYGOTOWANIE KAŻDEGO TESTU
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

        // Symulujemy prawidłowo zalogowane
        // konto potrzebne do kontroli
        // członkostwa w projekcie.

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
    // METODA POMOCNICZA
    // ========================================

    private TaskRequest createRequest(
            String title,
            String priority,
            LocalDate deadline,
            Long projectId
    ) {

        return new TaskRequest(
                title,
                "Opis testowego zadania",
                priority,
                deadline,
                projectId,
                null
        );
    }

    private LocalDate testDeadline() {

        return LocalDate.of(2027, 1, 15);
    }

    // ========================================
    // SPRAWDZANIE BRAKU ZAPISU
    // ========================================

    private void verifyNothingSaved() {

        verify(
                taskRepository,
                never()
        ).save(any(Task.class));
    }

    // ========================================
    // TEST 1: BRAK DANYCH ZADANIA
    // ========================================

    @Test
    void shouldRejectNullRequest() {

        assertThrows(
                IllegalArgumentException.class,
                () -> taskService.addTaskToProject(null)
        );

        verifyNothingSaved();

        verifyNoInteractions(
                projectRepository,
                userRepository,
                memberRepository,
                projectAccessService
        );
    }

    // ========================================
    // TEST 2: PUSTA NAZWA
    // ========================================

    @Test
    void shouldRejectBlankTitle() {

        TaskRequest request = createRequest(
                "   ",
                "Niski",
                testDeadline(),
                PROJECT_ID
        );

        assertThrows(
                IllegalArgumentException.class,
                () -> taskService.addTaskToProject(request)
        );

        verifyNothingSaved();

        verifyNoInteractions(projectRepository);
    }

    // ========================================
    // TEST 3: ZA DŁUGA NAZWA
    // ========================================

    @Test
    void shouldRejectTitleLongerThan100Characters() {

        String longTitle = "A".repeat(101);

        TaskRequest request = createRequest(
                longTitle,
                "Średni",
                testDeadline(),
                PROJECT_ID
        );

        assertThrows(
                IllegalArgumentException.class,
                () -> taskService.addTaskToProject(request)
        );

        verifyNothingSaved();

        verifyNoInteractions(projectRepository);
    }

    // ========================================
    // TEST 4: NIEPOPRAWNY PRIORYTET
    // ========================================

    @Test
    void shouldRejectInvalidPriority() {

        TaskRequest request = createRequest(
                "Zadanie testowe",
                "Krytyczny",
                testDeadline(),
                PROJECT_ID
        );

        assertThrows(
                IllegalArgumentException.class,
                () -> taskService.addTaskToProject(request)
        );

        verifyNothingSaved();

        verifyNoInteractions(projectRepository);
    }

    // ========================================
    // TEST 5: BRAK PRIORYTETU
    // ========================================

    @Test
    void shouldRejectMissingPriority() {

        TaskRequest request = createRequest(
                "Zadanie testowe",
                null,
                testDeadline(),
                PROJECT_ID
        );

        assertThrows(
                IllegalArgumentException.class,
                () -> taskService.addTaskToProject(request)
        );

        verifyNothingSaved();

        verifyNoInteractions(projectRepository);
    }

    // ========================================
    // TEST 6: BRAK TERMINU
    // ========================================

    @Test
    void shouldRejectMissingDeadline() {

        TaskRequest request = createRequest(
                "Zadanie testowe",
                "Wysoki",
                null,
                PROJECT_ID
        );

        assertThrows(
                IllegalArgumentException.class,
                () -> taskService.addTaskToProject(request)
        );

        verifyNothingSaved();

        verifyNoInteractions(projectRepository);
    }

    // ========================================
    // TEST 7: BRAK PROJEKTU
    // ========================================

    @Test
    void shouldRejectMissingProject() {

        TaskRequest request = createRequest(
                "Zadanie testowe",
                "Niski",
                testDeadline(),
                null
        );

        assertThrows(
                IllegalArgumentException.class,
                () -> taskService.addTaskToProject(request)
        );

        verifyNothingSaved();

        verifyNoInteractions(projectRepository);
    }

    // ========================================
    // TEST 8: ZMIANA PROJEKTU ZADANIA
    // ========================================

    @Test
    void shouldRejectMovingTaskToAnotherProject() {

        Long taskId = 100L;

        // Istniejące zadanie należy
        // do projektu o ID 6.

        Task existingTask = mock(Task.class);

        Project originalProject = mock(Project.class);

        when(existingTask.getProjectId())
                .thenReturn(PROJECT_ID);

        when(existingTask.getProject())
                .thenReturn(originalProject);

        when(originalProject.getId())
                .thenReturn(PROJECT_ID);

        when(taskRepository.findById(taskId))
                .thenReturn(Optional.of(existingTask));

        // Próba zmiany projektu z 6 na 5.

        TaskRequest request = createRequest(
                "Zmienione zadanie",
                "Średni",
                testDeadline(),
                OTHER_PROJECT_ID
        );

        assertThrows(
                IllegalArgumentException.class,
                () -> taskService.updateTask(taskId, request)
        );

        // Zapis do bazy nie może nastąpić.

        verifyNothingSaved();

        // Sprawdzamy, czy usługa zweryfikowała
        // dostęp do oryginalnego projektu.

        verify(projectAccessService)
                .requireProjectMember(
                        EMAIL,
                        PROJECT_ID
                );

        verifyNoInteractions(projectRepository);
    }

    // ========================================
    // TEST 9: POPRAWNE ZADANIE
    // ========================================

    @Test
    void shouldSaveValidTask() {

        TaskRequest request = createRequest(
                "Poprawne zadanie testowe",
                "Średni",
                testDeadline(),
                PROJECT_ID
        );

        Project project = mock(Project.class);

        when(project.getId())
                .thenReturn(PROJECT_ID);

        when(projectRepository.findById(PROJECT_ID))
                .thenReturn(Optional.of(project));

        // Mockito zwraca ten sam obiekt,
        // który TaskService przekazał do zapisu.

        when(taskRepository.save(any(Task.class)))
                .thenAnswer(invocation ->
                        invocation.getArgument(0)
                );

        Task result =
                taskService.addTaskToProject(request);

        assertNotNull(result);

        assertEquals(
                "Poprawne zadanie testowe",
                result.getTitle()
        );

        assertEquals(
                "Średni",
                result.getPriority()
        );

        assertEquals(
                "todo",
                result.getStatus()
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
}
