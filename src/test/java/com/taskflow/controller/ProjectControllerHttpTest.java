
package com.taskflow.controller;

import com.taskflow.model.Project;
import com.taskflow.service.ProjectService;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import org.springframework.http.MediaType;

import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.util.List;

import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

class ProjectControllerHttpTest {

    private MockMvc mockMvc;

    private ProjectService projectService;

    private static final Long PROJECT_ID = 6L;

    // ========================================
    // PRZYGOTOWANIE TESTOW
    // ========================================

    @BeforeEach
    void setUp() {

        projectService =
                mock(ProjectService.class);

        ProjectController controller =
                new ProjectController(projectService);

        mockMvc = MockMvcBuilders
                .standaloneSetup(controller)
                .build();
    }

    // ========================================
    // TEST 1 - POBIERANIE PROJEKTOW
    // ========================================

    @Test
    void shouldReturn200ForProjectList()
            throws Exception {

        when(projectService.getAllProjects())
                .thenReturn(List.of());

        mockMvc.perform(
                        get("/api/projects")
                )
                .andExpect(status().isOk())
                .andExpect(content().json("[]"));

        verify(projectService)
                .getAllProjects();
    }

    // ========================================
    // TEST 2 - TWORZENIE PROJEKTU
    // ========================================

    @Test
    void shouldReturn201ForCreatedProject()
            throws Exception {

        Project savedProject = new Project();

        savedProject.setId(PROJECT_ID);
        savedProject.setName("Nowy projekt");

        when(projectService.addProject(
                any(Project.class)
        )).thenReturn(savedProject);

        mockMvc.perform(
                        post("/api/projects")
                                .contentType(
                                        MediaType.APPLICATION_JSON
                                )
                                .content("""
                                {
                                  "name": "Nowy projekt",
                                  "description": "Opis"
                                }
                                """)
                )
                .andExpect(status().isCreated());

        verify(projectService)
                .addProject(any(Project.class));
    }

    // ========================================
    // TEST 3 - BLEDNA NAZWA PROJEKTU
    // ========================================

    @Test
    void shouldReturn400ForInvalidProject()
            throws Exception {

        when(projectService.addProject(
                any(Project.class)
        )).thenThrow(
                new IllegalArgumentException(
                        "Niepoprawna nazwa projektu."
                )
        );

        mockMvc.perform(
                        post("/api/projects")
                                .contentType(
                                        MediaType.APPLICATION_JSON
                                )
                                .content("""
                                {
                                  "name": ""
                                }
                                """)
                )
                .andExpect(status().isBadRequest())
                .andExpect(
                        content().string(
                                "Niepoprawna nazwa projektu."
                        )
                );
    }

    // ========================================
    // TEST 4 - POPRAWNA EDYCJA
    // ========================================

    @Test
    void shouldReturn200ForUpdatedProject()
            throws Exception {

        Project updatedProject = new Project();

        updatedProject.setId(PROJECT_ID);
        updatedProject.setName("Nowa nazwa");

        when(projectService.updateProject(
                eq(PROJECT_ID),
                any(Project.class)
        )).thenReturn(updatedProject);

        mockMvc.perform(
                        put("/api/projects/6")
                                .contentType(
                                        MediaType.APPLICATION_JSON
                                )
                                .content("""
                                {
                                  "name": "Nowa nazwa",
                                  "description": "Opis"
                                }
                                """)
                )
                .andExpect(status().isOk());

        verify(projectService).updateProject(
                eq(PROJECT_ID),
                any(Project.class)
        );
    }

    // ========================================
    // TEST 5 - EDYCJA NIEISTNIEJACEGO
    // ========================================

    @Test
    void shouldReturn404ForMissingProjectUpdate()
            throws Exception {

        when(projectService.updateProject(
                eq(PROJECT_ID),
                any(Project.class)
        )).thenReturn(null);

        mockMvc.perform(
                        put("/api/projects/6")
                                .contentType(
                                        MediaType.APPLICATION_JSON
                                )
                                .content("""
                                {
                                  "name": "Nowa nazwa"
                                }
                                """)
                )
                .andExpect(status().isNotFound());
    }

    // ========================================
    // TEST 6 - BLEDNA EDYCJA
    // ========================================

    @Test
    void shouldReturn400ForInvalidProjectUpdate()
            throws Exception {

        when(projectService.updateProject(
                eq(PROJECT_ID),
                any(Project.class)
        )).thenThrow(
                new IllegalArgumentException(
                        "Niepoprawna nazwa projektu."
                )
        );

        mockMvc.perform(
                        put("/api/projects/6")
                                .contentType(
                                        MediaType.APPLICATION_JSON
                                )
                                .content("""
                                {
                                  "name": ""
                                }
                                """)
                )
                .andExpect(status().isBadRequest());
    }

    // ========================================
    // TEST 7 - POPRAWNE USUWANIE
    // ========================================

    @Test
    void shouldReturn204ForDeletedProject()
            throws Exception {

        when(projectService.deleteProject(PROJECT_ID))
                .thenReturn(true);

        mockMvc.perform(
                        delete("/api/projects/6")
                )
                .andExpect(status().isNoContent());

        verify(projectService)
                .deleteProject(PROJECT_ID);
    }

    // ========================================
    // TEST 8 - PROJEKT NIE ISTNIEJE
    // ========================================

    @Test
    void shouldReturn404ForMissingProjectDeletion()
            throws Exception {

        when(projectService.deleteProject(PROJECT_ID))
                .thenReturn(false);

        mockMvc.perform(
                        delete("/api/projects/6")
                )
                .andExpect(status().isNotFound());
    }

    // ========================================
    // TEST 9 - KONFLIKT PRZY USUWANIU
    // ========================================

    @Test
    void shouldReturn409WhenDeletionIsBlocked()
            throws Exception {

        when(projectService.deleteProject(PROJECT_ID))
                .thenThrow(
                        new IllegalStateException(
                                "Projekt nie moze zostac usuniety."
                        )
                );

        mockMvc.perform(
                        delete("/api/projects/6")
                )
                .andExpect(status().isConflict())
                .andExpect(
                        content().string(
                                "Projekt nie moze zostac usuniety."
                        )
                );
    }
}
