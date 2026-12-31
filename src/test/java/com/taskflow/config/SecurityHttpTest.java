
package com.taskflow.config;

import com.taskflow.controller.CurrentPermissionsController;

import com.taskflow.repository.TaskRepository;

import com.taskflow.service.AdminAccessService;
import com.taskflow.service.ProjectAccessService;

import org.junit.jupiter.api.Test;

import org.springframework.beans.factory.annotation.Autowired;

import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;

import org.springframework.context.annotation.Import;

import org.springframework.http.MediaType;

import org.springframework.test.context.bean.override.mockito.MockitoBean;

import org.springframework.test.web.servlet.MockMvc;

import java.util.List;

import static org.mockito.Mockito.*;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.*;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;

import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(
        controllers = CurrentPermissionsController.class
)
@Import(SecurityConfig.class)
class SecurityHttpTest {

    // ========================================
    // PRAWDZIWE MOCKMVC I SPRING SECURITY
    // ========================================

    @Autowired
    private MockMvc mockMvc;

    // ========================================
    // ATRAPY ZALEŻNOŚCI
    // ========================================

    @MockitoBean
    private ProjectAccessService projectAccessService;

    @MockitoBean
    private TaskRepository taskRepository;

    @MockitoBean
    private AdminAccessService adminAccessService;

    // ========================================
    // TEST 1: BRAK LOGOWANIA
    // ========================================

    @Test
    void anonymousUserShouldBeRedirectedToLogin()
            throws Exception {

        mockMvc.perform(
                        get("/api/me/permissions")
                )
                .andExpect(
                        status().isFound()
                )

                .andExpect(
                        redirectedUrl("/login.html")
                );
    }

    // ========================================
    // TEST 2: ZALOGOWANY UŻYTKOWNIK
    // ========================================

    @Test
    void authenticatedUserShouldAccessPermissions()
            throws Exception {

        String email = "member42b@example.com";

        ProjectAccessService.CurrentUserInfo testUser =
                mock(
                        ProjectAccessService.CurrentUserInfo.class
                );

        when(testUser.id()).thenReturn(11L);

        when(testUser.fullName())
                .thenReturn("Testowy Członek");

        when(
                projectAccessService.getCurrentUser(email)
        ).thenReturn(testUser);

        when(
                projectAccessService.getMyProjects(email)
        ).thenReturn(List.of(
                new ProjectAccessService.MyProjectInfo(
                        6L,
                        "Test uprawnień OWNER",
                        "MEMBER"
                )
        ));

        when(
                adminAccessService.isAdmin(any())
        ).thenReturn(false);

        mockMvc.perform(
                        get("/api/me/permissions")
                                .with(user(email))
                                .accept(MediaType.APPLICATION_JSON)
                )
                .andExpect(
                        status().isOk()
                )

                .andExpect(
                        jsonPath("$.userId").value(11)
                )

                .andExpect(
                        jsonPath("$.admin").value(false)
                )

                .andExpect(
                        jsonPath("$.projects[0].role")
                                .value("MEMBER")
                )

                .andExpect(
                        jsonPath(
                                "$.projects[0].canEditProject"
                        ).value(false)
                );
    }

    // ========================================
    // TEST 3: BRAK PRAWA DO USUWANIA
    // ========================================

    @Test
    void regularUserShouldNotDeleteUsers()
            throws Exception {

        mockMvc.perform(
                        delete("/api/users/999999999")
                                .with(
                                        user("member42b@example.com")
                                )
                                .with(csrf())
                )
                .andExpect(
                        status().isForbidden()
                );
    }

    // ========================================
    // TEST 4: BRAK PRAWA DO DODAWANIA
    // ========================================

    @Test
    void regularUserShouldNotCreateUsers()
            throws Exception {

        String requestBody = """
                {
                    "fullName": "Testowy Użytkownik",
                    "email": "new-test@example.com"
                }
                """;

        mockMvc.perform(
                        post("/api/users")
                                .with(
                                        user("member42b@example.com")
                                )
                                .with(csrf())
                                .contentType(
                                        MediaType.APPLICATION_JSON
                                )
                                .content(requestBody)
                )
                .andExpect(
                        status().isForbidden()
                );
    }
}
