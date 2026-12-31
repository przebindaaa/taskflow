
package com.taskflow.controller;

import com.taskflow.service.AdminAccessService;
import com.taskflow.service.ProjectAccessService;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import org.springframework.http.MediaType;
import org.springframework.security.core.Authentication;

import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.util.List;

import static org.mockito.Mockito.*;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;

import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

class CurrentPermissionsHttpTest {

    private MockMvc mockMvc;

    private AdminAccessService adminAccessService;

    private ProjectAccessService projectAccessService;

    private Authentication authentication;

    private static final String EMAIL =
            "test@example.com";

    private static final String URL =
            "/api/me/permissions";

    // ========================================
    // PRZYGOTOWANIE ŚRODOWISKA TESTOWEGO
    // ========================================

    @BeforeEach
    void setUp() {

        // Atrapy usług zamiast prawdziwej bazy.

        adminAccessService =
                mock(AdminAccessService.class);

        projectAccessService =
                mock(ProjectAccessService.class);

        authentication =
                mock(Authentication.class);

        when(authentication.getName())
                .thenReturn(EMAIL);

        // Symulowany użytkownik ID 11.

        ProjectAccessService.CurrentUserInfo user =
                mock(
                        ProjectAccessService.CurrentUserInfo.class
                );

        when(user.id()).thenReturn(11L);

        when(user.fullName())
                .thenReturn("Testowy Członek");

        when(projectAccessService.getCurrentUser(EMAIL))
                .thenReturn(user);

        // Prawdziwy kontroler aplikacji,
        // ale z testowymi zależnościami.

        CurrentPermissionsController controller =
                new CurrentPermissionsController(
                        adminAccessService,
                        projectAccessService
                );

        // MockMvc symuluje żądania HTTP
        // bez uruchamiania serwera Tomcat.

        mockMvc = MockMvcBuilders
                .standaloneSetup(controller)
                .build();
    }

    // ========================================
    // TEST 1: ODPOWIEDŹ HTTP DLA OWNER
    // ========================================

    @Test
    void ownerShouldReceiveCorrectJson()
            throws Exception {

        when(adminAccessService.isAdmin(authentication))
                .thenReturn(false);

        when(projectAccessService.getMyProjects(EMAIL))
                .thenReturn(List.of(
                        new ProjectAccessService.MyProjectInfo(
                                6L,
                                "Projekt testowy",
                                "OWNER"
                        )
                ));

        mockMvc.perform(
                        get(URL)
                                .principal(authentication)
                                .accept(MediaType.APPLICATION_JSON)
                )
                .andExpect(status().isOk())

                .andExpect(
                        content().contentTypeCompatibleWith(
                                MediaType.APPLICATION_JSON
                        )
                )

                .andExpect(
                        jsonPath("$.userId").value(11)
                )

                .andExpect(
                        jsonPath("$.admin").value(false)
                )

                .andExpect(
                        jsonPath("$.projects[0].role")
                                .value("OWNER")
                )

                .andExpect(
                        jsonPath(
                                "$.projects[0].canEditProject"
                        ).value(true)
                )

                .andExpect(
                        jsonPath(
                                "$.projects[0].canManageMembers"
                        ).value(true)
                );
    }

    // ========================================
    // TEST 2: ODPOWIEDŹ HTTP DLA MEMBER
    // ========================================

    @Test
    void memberShouldReceiveRestrictedPermissions()
            throws Exception {

        when(adminAccessService.isAdmin(authentication))
                .thenReturn(false);

        when(projectAccessService.getMyProjects(EMAIL))
                .thenReturn(List.of(
                        new ProjectAccessService.MyProjectInfo(
                                6L,
                                "Projekt testowy",
                                "MEMBER"
                        )
                ));

        mockMvc.perform(
                        get(URL)
                                .principal(authentication)
                                .accept(MediaType.APPLICATION_JSON)
                )
                .andExpect(status().isOk())

                .andExpect(
                        jsonPath("$.userId").value(11)
                )

                .andExpect(
                        jsonPath("$.canManageUsers")
                                .value(false)
                )

                .andExpect(
                        jsonPath("$.projects[0].role")
                                .value("MEMBER")
                )

                .andExpect(
                        jsonPath(
                                "$.projects[0].canEditProject"
                        ).value(false)
                )

                .andExpect(
                        jsonPath(
                                "$.projects[0].canManageMembers"
                        ).value(false)
                );
    }

    // ========================================
    // TEST 3: ODPOWIEDŹ HTTP DLA ADMIN
    // ========================================

    @Test
    void adminShouldReceiveAdministrativePermissions()
            throws Exception {

        when(adminAccessService.isAdmin(authentication))
                .thenReturn(true);

        when(projectAccessService.getMyProjects(EMAIL))
                .thenReturn(List.of());

        mockMvc.perform(
                        get(URL)
                                .principal(authentication)
                                .accept(MediaType.APPLICATION_JSON)
                )
                .andExpect(status().isOk())

                .andExpect(
                        jsonPath("$.userId").value(11)
                )

                .andExpect(
                        jsonPath("$.fullName")
                                .value("Testowy Członek")
                )

                .andExpect(
                        jsonPath("$.admin").value(true)
                )

                .andExpect(
                        jsonPath("$.canManageUsers")
                                .value(true)
                )

                .andExpect(
                        jsonPath("$.projects").isArray()
                )

                .andExpect(
                        jsonPath("$.projects").isEmpty()
                );
    }

    // ========================================
    // TEST 4: UŻYTKOWNIK BEZ PROJEKTÓW
    // ========================================

    @Test
    void regularUserWithoutProjectsShouldReceiveEmptyList()
            throws Exception {

        when(adminAccessService.isAdmin(authentication))
                .thenReturn(false);

        when(projectAccessService.getMyProjects(EMAIL))
                .thenReturn(List.of());

        mockMvc.perform(
                        get(URL)
                                .principal(authentication)
                                .accept(MediaType.APPLICATION_JSON)
                )
                .andExpect(status().isOk())

                .andExpect(
                        jsonPath("$.admin").value(false)
                )

                .andExpect(
                        jsonPath("$.canManageUsers")
                                .value(false)
                )

                .andExpect(
                        jsonPath("$.projects").isEmpty()
                );
    }
}
