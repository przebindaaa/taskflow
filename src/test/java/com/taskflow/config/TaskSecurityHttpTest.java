
package com.taskflow.config;

import com.taskflow.controller.TaskController;
import com.taskflow.model.Project;
import com.taskflow.model.Task;

import com.taskflow.repository.TaskRepository;

import com.taskflow.service.AdminAccessService;
import com.taskflow.service.ProjectAccessService;
import com.taskflow.service.TaskService;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;

import org.springframework.http.MediaType;

import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.util.Optional;

import static org.mockito.Mockito.*;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.*;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;

import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(controllers = TaskController.class)
@Import(SecurityConfig.class)
class TaskSecurityHttpTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private TaskService taskService;

    @MockitoBean
    private TaskRepository taskRepository;

    @MockitoBean
    private ProjectAccessService projectAccessService;

    @MockitoBean
    private AdminAccessService adminAccessService;

    private static final Long TASK_ID = 101L;
    private static final Long PROJECT_ID = 6L;

    private static final String TASKS_URL =
            "/api/tasks";

    private static final String STATUS_URL =
            "/api/tasks/101/status";

    private static final String ASSIGNEE_URL =
            "/api/tasks/101/assignee";

    private static final String DELETE_URL =
            "/api/tasks/101";

    private static final String MEMBER_EMAIL =
            "member-security@example.com";

    private static final String OUTSIDER_EMAIL =
            "outsider-security@example.com";

    private Task existingTask;

    // ========================================
    // PRZYGOTOWANIE TESTOW
    // ========================================

    @BeforeEach
    void setUp() {

        Project project = new Project();
        project.setId(PROJECT_ID);
        project.setName("Projekt testowy");

        existingTask = new Task();
        existingTask.setId(TASK_ID);
        existingTask.setTitle("Zadanie testowe");
        existingTask.setProject(project);
        existingTask.setStatus("todo");

        when(taskRepository.findById(TASK_ID))
                .thenReturn(Optional.of(existingTask));
    }

    // ========================================
    // TEST 1 - BRAK LOGOWANIA
    // ========================================

    @Test
    void anonymousUserCannotReadTasks()
            throws Exception {

        mockMvc.perform(
                        get(TASKS_URL)
                                .servletPath(TASKS_URL)
                )
                .andExpect(status().isFound())
                .andExpect(
                        redirectedUrl("/login.html")
                );

        verifyNoInteractions(taskService);
    }

    // ========================================
    // TEST 2 - OUTSIDER NIE ZMIENIA STATUSU
    // ========================================

    @Test
    void outsiderCannotChangeTaskStatus()
            throws Exception {

        when(projectAccessService.isProjectMember(
                OUTSIDER_EMAIL,
                PROJECT_ID
        )).thenReturn(false);

        mockMvc.perform(
                        patch(STATUS_URL)
                                .servletPath(STATUS_URL)
                                .with(user(OUTSIDER_EMAIL))
                                .with(csrf())
                                .contentType(
                                        MediaType.APPLICATION_JSON
                                )
                                .content("""
                                        {
                                          "status": "done"
                                        }
                                        """)
                )
                .andExpect(status().isForbidden());

        verify(taskRepository)
                .findById(TASK_ID);

        verify(projectAccessService)
                .isProjectMember(
                        OUTSIDER_EMAIL,
                        PROJECT_ID
                );

        verifyNoInteractions(taskService);
    }

    // ========================================
    // TEST 3 - MEMBER MOZE ZMIENIC STATUS
    // ========================================

    @Test
    void projectMemberCanChangeTaskStatus()
            throws Exception {

        when(projectAccessService.isProjectMember(
                MEMBER_EMAIL,
                PROJECT_ID
        )).thenReturn(true);

        when(taskService.updateTaskStatus(
                TASK_ID,
                "done"
        )).thenReturn(existingTask);

        mockMvc.perform(
                        patch(STATUS_URL)
                                .servletPath(STATUS_URL)
                                .with(user(MEMBER_EMAIL))
                                .with(csrf())
                                .contentType(
                                        MediaType.APPLICATION_JSON
                                )
                                .content("""
                                        {
                                          "status": "done"
                                        }
                                        """)
                )
                .andExpect(status().isOk());

        verify(taskRepository)
                .findById(TASK_ID);

        verify(projectAccessService)
                .isProjectMember(
                        MEMBER_EMAIL,
                        PROJECT_ID
                );

        verify(taskService)
                .updateTaskStatus(
                        TASK_ID,
                        "done"
                );
    }

    // ========================================
    // TEST 4 - OUTSIDER NIE USUWA ZADANIA
    // ========================================

    @Test
    void outsiderCannotDeleteTask()
            throws Exception {

        when(projectAccessService.isProjectMember(
                OUTSIDER_EMAIL,
                PROJECT_ID
        )).thenReturn(false);

        mockMvc.perform(
                        delete(DELETE_URL)
                                .servletPath(DELETE_URL)
                                .with(user(OUTSIDER_EMAIL))
                                .with(csrf())
                )
                .andExpect(status().isForbidden());

        verify(taskRepository)
                .findById(TASK_ID);

        verify(projectAccessService)
                .isProjectMember(
                        OUTSIDER_EMAIL,
                        PROJECT_ID
                );

        verifyNoInteractions(taskService);
    }

    // ========================================
    // TEST 5 - MEMBER MOZE USUNAC ZADANIE
    // ========================================

    @Test
    void projectMemberCanDeleteTask()
            throws Exception {

        when(projectAccessService.isProjectMember(
                MEMBER_EMAIL,
                PROJECT_ID
        )).thenReturn(true);

        when(taskService.deleteTask(TASK_ID))
                .thenReturn(true);

        mockMvc.perform(
                        delete(DELETE_URL)
                                .servletPath(DELETE_URL)
                                .with(user(MEMBER_EMAIL))
                                .with(csrf())
                )
                .andExpect(status().isNoContent());

        verify(taskRepository)
                .findById(TASK_ID);

        verify(projectAccessService)
                .isProjectMember(
                        MEMBER_EMAIL,
                        PROJECT_ID
                );

        verify(taskService)
                .deleteTask(TASK_ID);
    }

    // ========================================
    // TEST 6 - BRAK TOKENU CSRF
    // ========================================

    @Test
    void taskModificationWithoutCsrfIsBlocked()
            throws Exception {

        mockMvc.perform(
                        patch(STATUS_URL)
                                .servletPath(STATUS_URL)
                                .with(user(MEMBER_EMAIL))
                                .contentType(
                                        MediaType.APPLICATION_JSON
                                )
                                .content("""
                                        {
                                          "status": "done"
                                        }
                                        """)
                )
                .andExpect(status().isForbidden());

        verify(taskRepository, never())
                .findById(TASK_ID);

        verifyNoInteractions(
                projectAccessService,
                taskService
        );
    }

    // ========================================
    // TEST 7 - OUTSIDER NIE ZMIENIA WYKONAWCY
    // ========================================

    @Test
    void outsiderCannotChangeTaskAssignee()
            throws Exception {

        when(projectAccessService.isProjectMember(
                OUTSIDER_EMAIL,
                PROJECT_ID
        )).thenReturn(false);

        mockMvc.perform(
                        patch(ASSIGNEE_URL)
                                .servletPath(ASSIGNEE_URL)
                                .with(user(OUTSIDER_EMAIL))
                                .with(csrf())
                                .contentType(
                                        MediaType.APPLICATION_JSON
                                )
                                .content("""
                                        {
                                          "assigneeId": 11
                                        }
                                        """)
                )
                .andExpect(status().isForbidden());

        verify(taskRepository)
                .findById(TASK_ID);

        verify(projectAccessService)
                .isProjectMember(
                        OUTSIDER_EMAIL,
                        PROJECT_ID
                );

        verifyNoInteractions(taskService);
    }

    // ========================================
    // TEST 8 - ZADANIE BEZ PROJEKTU
    // ========================================

    @Test
    void taskWithoutProjectCannotBeDeleted()
            throws Exception {

        existingTask.setProject(null);

        mockMvc.perform(
                        delete(DELETE_URL)
                                .servletPath(DELETE_URL)
                                .with(user(MEMBER_EMAIL))
                                .with(csrf())
                )
                .andExpect(status().isForbidden());

        verify(taskRepository)
                .findById(TASK_ID);

        verifyNoInteractions(
                projectAccessService,
                taskService
        );
    }
}
