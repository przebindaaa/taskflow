
package com.taskflow.config;

import com.taskflow.repository.TaskRepository;
import com.taskflow.service.AdminAccessService;
import com.taskflow.service.ProjectAccessService;

import org.junit.jupiter.api.Test;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.context.annotation.Profile;
import org.springframework.http.ResponseEntity;

import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import org.springframework.web.bind.annotation.*;

import static org.mockito.Mockito.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

// ========================================
// TESTOWANIE UPRAWNIEŃ OWNER I MEMBER
// ========================================

@WebMvcTest(
        controllers = ProjectMembersProbeController.class
)
@Import({
        SecurityConfig.class,
        ProjectMembersProbeController.class
})
@ActiveProfiles("taskflow-security-probe")
class ProjectMembersSecurityTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private ProjectAccessService projectAccessService;

    @MockitoBean
    private TaskRepository taskRepository;

    @MockitoBean
    private AdminAccessService adminAccessService;

    private static final Long PROJECT_ID = 6L;

    private static final String MEMBERS_URL =
            "/api/projects/6/members";

    private static final String OWNER_EMAIL =
            "owner-test@example.com";

    private static final String MEMBER_EMAIL =
            "member-test@example.com";

    private static final String OUTSIDER_EMAIL =
            "outsider-test@example.com";

    // ========================================
    // TEST 1 - OWNER ODCZYTUJE ZESPÓŁ
    // ========================================

    @Test
    void ownerShouldReadProjectMembers()
            throws Exception {

        when(projectAccessService.isProjectMember(
                OWNER_EMAIL,
                PROJECT_ID
        )).thenReturn(true);

        mockMvc.perform(
                        get(MEMBERS_URL)
                                .servletPath(MEMBERS_URL)
                                .with(user(OWNER_EMAIL))
                )
                .andExpect(status().isOk())
                .andExpect(
                        handler().handlerType(
                                ProjectMembersProbeController.class
                        )
                );

        verify(projectAccessService).isProjectMember(
                OWNER_EMAIL,
                PROJECT_ID
        );
    }

    // ========================================
    // TEST 2 - MEMBER ODCZYTUJE ZESPÓŁ
    // ========================================

    @Test
    void memberShouldReadProjectMembers()
            throws Exception {

        when(projectAccessService.isProjectMember(
                MEMBER_EMAIL,
                PROJECT_ID
        )).thenReturn(true);

        mockMvc.perform(
                        get(MEMBERS_URL)
                                .servletPath(MEMBERS_URL)
                                .with(user(MEMBER_EMAIL))
                )
                .andExpect(status().isOk())
                .andExpect(
                        handler().handlerType(
                                ProjectMembersProbeController.class
                        )
                );

        verify(projectAccessService).isProjectMember(
                MEMBER_EMAIL,
                PROJECT_ID
        );
    }

    // ========================================
    // TEST 3 - OSOBA SPOZA PROJEKTU
    // ========================================

    @Test
    void outsiderShouldNotReadProjectMembers()
            throws Exception {

        when(projectAccessService.isProjectMember(
                OUTSIDER_EMAIL,
                PROJECT_ID
        )).thenReturn(false);

        mockMvc.perform(
                        get(MEMBERS_URL)
                                .servletPath(MEMBERS_URL)
                                .with(user(OUTSIDER_EMAIL))
                )
                .andExpect(status().isForbidden());

        verify(projectAccessService).isProjectMember(
                OUTSIDER_EMAIL,
                PROJECT_ID
        );
    }

    // ========================================
    // TEST 4 - MEMBER NIE DODAJE CZŁONKA
    // ========================================

    @Test
    void memberShouldNotAddProjectMembers()
            throws Exception {

        when(projectAccessService.isProjectOwner(
                MEMBER_EMAIL,
                PROJECT_ID
        )).thenReturn(false);

        mockMvc.perform(
                        post(MEMBERS_URL)
                                .servletPath(MEMBERS_URL)
                                .with(user(MEMBER_EMAIL))
                                .with(csrf())
                )
                .andExpect(status().isForbidden());

        verify(projectAccessService).isProjectOwner(
                MEMBER_EMAIL,
                PROJECT_ID
        );
    }

    // ========================================
    // TEST 5 - MEMBER NIE ZMIENIA ROLI
    // ========================================

    @Test
    void memberShouldNotChangeRoles()
            throws Exception {

        String url = MEMBERS_URL + "/11/role";

        when(projectAccessService.isProjectOwner(
                MEMBER_EMAIL,
                PROJECT_ID
        )).thenReturn(false);

        mockMvc.perform(
                        put(url)
                                .servletPath(url)
                                .with(user(MEMBER_EMAIL))
                                .with(csrf())
                )
                .andExpect(status().isForbidden());

        verify(projectAccessService).isProjectOwner(
                MEMBER_EMAIL,
                PROJECT_ID
        );
    }

    // ========================================
    // TEST 6 - OWNER DODAJE CZŁONKA
    // ========================================

    @Test
    void ownerShouldBeAllowedToAddMembers()
            throws Exception {

        when(projectAccessService.isProjectOwner(
                OWNER_EMAIL,
                PROJECT_ID
        )).thenReturn(true);

        mockMvc.perform(
                        post(MEMBERS_URL)
                                .servletPath(MEMBERS_URL)
                                .with(user(OWNER_EMAIL))
                                .with(csrf())
                )
                .andExpect(status().isOk())
                .andExpect(
                        handler().handlerType(
                                ProjectMembersProbeController.class
                        )
                );

        verify(projectAccessService).isProjectOwner(
                OWNER_EMAIL,
                PROJECT_ID
        );
    }

    // ========================================
    // TEST 7 - OWNER ZMIENIA CUDZĄ ROLĘ
    // ========================================

    @Test
    void ownerShouldBeAllowedToChangeOtherMemberRole()
            throws Exception {

        String url = MEMBERS_URL + "/11/role";

        when(projectAccessService.isProjectOwner(
                OWNER_EMAIL,
                PROJECT_ID
        )).thenReturn(true);

        ProjectAccessService.CurrentUserInfo owner =
                mock(ProjectAccessService.CurrentUserInfo.class);

        when(owner.id()).thenReturn(2L);

        when(projectAccessService.getCurrentUser(
                OWNER_EMAIL
        )).thenReturn(owner);

        mockMvc.perform(
                        put(url)
                                .servletPath(url)
                                .with(user(OWNER_EMAIL))
                                .with(csrf())
                )
                .andExpect(status().isOk())
                .andExpect(
                        handler().handlerType(
                                ProjectMembersProbeController.class
                        )
                );

        verify(projectAccessService).isProjectOwner(
                OWNER_EMAIL,
                PROJECT_ID
        );

        verify(projectAccessService).getCurrentUser(
                OWNER_EMAIL
        );
    }

    // ========================================
    // TEST 8 - OWNER NIE USUWA SIEBIE
    // ========================================

    @Test
    void ownerShouldNotRemoveSelf()
            throws Exception {

        String url = MEMBERS_URL + "/2";

        when(projectAccessService.isProjectOwner(
                OWNER_EMAIL,
                PROJECT_ID
        )).thenReturn(true);

        ProjectAccessService.CurrentUserInfo owner =
                mock(ProjectAccessService.CurrentUserInfo.class);

        when(owner.id()).thenReturn(2L);

        when(projectAccessService.getCurrentUser(
                OWNER_EMAIL
        )).thenReturn(owner);

        mockMvc.perform(
                        delete(url)
                                .servletPath(url)
                                .with(user(OWNER_EMAIL))
                                .with(csrf())
                )
                .andExpect(status().isForbidden());

        verify(projectAccessService).getCurrentUser(
                OWNER_EMAIL
        );
    }

    // ========================================
    // TEST 9 - BRAK TOKENU CSRF
    // ========================================

    @Test
    void ownerWithoutCsrfShouldBeBlocked()
            throws Exception {

        mockMvc.perform(
                        post(MEMBERS_URL)
                                .servletPath(MEMBERS_URL)
                                .with(user(OWNER_EMAIL))
                )
                .andExpect(status().isForbidden());

        verifyNoInteractions(projectAccessService);
    }
}

// ========================================
// POMOCNICZY KONTROLER WYŁĄCZNIE DO TESTÓW
// ========================================

// Kontroler jest aktywny tylko wtedy,
// gdy włączony jest profil
// "taskflow-security-probe".
//
// Zwykła aplikacja i testy @SpringBootTest
// bez tego profilu nie powinny go rejestrować.

@Profile("taskflow-security-probe")
@RestController
@RequestMapping("/api/projects/{projectId}/members")
class ProjectMembersProbeController {

    @GetMapping
    public ResponseEntity<Void> getMembers(
            @PathVariable Long projectId) {

        return ResponseEntity.ok().build();
    }

    @PostMapping
    public ResponseEntity<Void> addMember(
            @PathVariable Long projectId) {

        return ResponseEntity.ok().build();
    }

    @PutMapping("/{userId}/role")
    public ResponseEntity<Void> changeRole(
            @PathVariable Long projectId,
            @PathVariable Long userId) {

        return ResponseEntity.ok().build();
    }

    @DeleteMapping("/{userId}")
    public ResponseEntity<Void> deleteMember(
            @PathVariable Long projectId,
            @PathVariable Long userId) {

        return ResponseEntity.ok().build();
    }
}
