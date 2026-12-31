
package com.taskflow.controller;

import com.taskflow.service.TaskService;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import org.springframework.http.MediaType;

import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;

import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

class TaskValidationHttpTest {

    private MockMvc mockMvc;

    private TaskService taskService;

    // ========================================
    // PRZYGOTOWANIE TESTÓW
    // ========================================

    @BeforeEach
    void setUp() {

        // Mockito zastępuje TaskService.
        // Nie uruchamiamy PostgreSQL.

        taskService = mock(TaskService.class);

        TaskController controller =
                new TaskController(taskService);

        mockMvc = MockMvcBuilders
                .standaloneSetup(controller)
                .build();
    }

    // ========================================
    // POMOCNICZA METODA TESTOWA
    // ========================================

    private void expectCreationValidationError(
            String json,
            String errorMessage
    ) throws Exception {

        // Symulujemy odrzucenie danych
        // przez warstwę TaskService.

        when(taskService.addTaskToProject(any()))
                .thenThrow(
                        new IllegalArgumentException(
                                errorMessage
                        )
                );

        mockMvc.perform(
                        post("/api/tasks")
                                .contentType(
                                        MediaType.APPLICATION_JSON
                                )
                                .content(json)
                )
                .andExpect(
                        status().isBadRequest()
                )
                .andExpect(
                        content().string(errorMessage)
                );

        verify(taskService)
                .addTaskToProject(any());
    }

    // ========================================
    // TEST 1: PUSTA NAZWA
    // ========================================

    @Test
    void shouldReturn400ForEmptyTitle()
            throws Exception {

        String json = """
                {
                    "title": "",
                    "description": "Test",
                    "priority": "Niski",
                    "deadline": "2027-01-15",
                    "projectId": 6,
                    "assigneeId": null
                }
                """;

        expectCreationValidationError(
                json,
                "Nazwa zadania jest wymagana."
        );
    }

    // ========================================
    // TEST 2: NIEPOPRAWNY PRIORYTET
    // ========================================

    @Test
    void shouldReturn400ForInvalidPriority()
            throws Exception {

        String json = """
                {
                    "title": "Test priorytetu",
                    "description": "",
                    "priority": "Krytyczny",
                    "deadline": "2027-01-15",
                    "projectId": 6,
                    "assigneeId": null
                }
                """;

        expectCreationValidationError(
                json,
                "Niepoprawny priorytet zadania."
        );
    }

    // ========================================
    // TEST 3: BRAK PROJEKTU
    // ========================================

    @Test
    void shouldReturn400WhenProjectIsMissing()
            throws Exception {

        String json = """
                {
                    "title": "Test bez projektu",
                    "description": "",
                    "priority": "Średni",
                    "deadline": "2027-01-15",
                    "projectId": null,
                    "assigneeId": null
                }
                """;

        expectCreationValidationError(
                json,
                "Projekt jest wymagany."
        );
    }

    // ========================================
    // TEST 4: BRAK TERMINU
    // ========================================

    @Test
    void shouldReturn400WhenDeadlineIsMissing()
            throws Exception {

        String json = """
                {
                    "title": "Test bez terminu",
                    "description": "",
                    "priority": "Wysoki",
                    "deadline": null,
                    "projectId": 6,
                    "assigneeId": null
                }
                """;

        expectCreationValidationError(
                json,
                "Termin wykonania jest wymagany."
        );
    }

    // ========================================
    // TEST 5: NIEDOZWOLONA ZMIANA PROJEKTU
    // ========================================

    @Test
    void shouldReturn400WhenMovingTaskToAnotherProject()
            throws Exception {

        String json = """
                {
                    "title": "Test zmiany projektu",
                    "description": "",
                    "priority": "Niski",
                    "deadline": "2027-01-15",
                    "projectId": 5,
                    "assigneeId": null
                }
                """;

        // Komunikat testowy bez polskich znakow.
        // Sprawdzamy status 400 i tresc bledu.

        String errorMessage =
                "Zmiana projektu zadania jest niedozwolona.";

        when(taskService.updateTask(
                eq(6L),
                any()
        ))
                .thenThrow(
                        new IllegalArgumentException(
                                errorMessage
                        )
                );

        mockMvc.perform(
                        put("/api/tasks/6")
                                .contentType(
                                        MediaType.APPLICATION_JSON
                                )
                                .content(json)
                )
                .andExpect(
                        status().isBadRequest()
                )
                .andExpect(
                        content().string(errorMessage)
                );

        verify(taskService)
                .updateTask(eq(6L), any());
    }

    // ========================================
    // TEST 6: NIEPRAWIDLOWY FORMAT DATY
    // ========================================

    @Test
    void shouldReturn400ForInvalidDateFormat()
            throws Exception {

        String json = """
                {
                    "title": "Test daty",
                    "description": "",
                    "priority": "Niski",
                    "deadline": "niepoprawna-data",
                    "projectId": 6,
                    "assigneeId": null
                }
                """;

        mockMvc.perform(
                        post("/api/tasks")
                                .contentType(
                                        MediaType.APPLICATION_JSON
                                )
                                .content(json)
                )
                .andExpect(
                        status().isBadRequest()
                );

        // Niepoprawna data zostaje
        // odrzucona przed wywolaniem serwisu.

        verifyNoInteractions(taskService);
    }
}
