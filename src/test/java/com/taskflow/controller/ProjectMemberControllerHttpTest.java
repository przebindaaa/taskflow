
package com.taskflow.controller;

import com.taskflow.service.ProjectMemberService;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import org.springframework.http.MediaType;
import org.springframework.dao.DataIntegrityViolationException;

import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.util.List;
import java.util.NoSuchElementException;

import static org.mockito.Mockito.*;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

class ProjectMemberControllerHttpTest {

    private MockMvc mockMvc;
    private ProjectMemberService memberService;

    private static final Long PROJECT_ID = 6L;
    private static final Long USER_ID = 11L;

    private static final String MEMBERS_URL =
            "/api/projects/6/members";

    // ========================================
    // PRZYGOTOWANIE TESTOW
    // ========================================

    @BeforeEach
    void setUp() {

        memberService =
                mock(ProjectMemberService.class);

        ProjectMemberController controller =
                new ProjectMemberController(memberService);

        mockMvc = MockMvcBuilders
                .standaloneSetup(controller)
                .build();
    }

    // ========================================
    // TEST 1 - LISTA CZLONKOW
    // ========================================

    @Test
    void shouldReturn200ForMemberList()
            throws Exception {

        when(memberService.getProjectMembers(PROJECT_ID))
                .thenReturn(List.of());

        mockMvc.perform(
                        get(MEMBERS_URL)
                )
                .andExpect(status().isOk())
                .andExpect(content().json("[]"));

        verify(memberService)
                .getProjectMembers(PROJECT_ID);
    }

    // ========================================
    // TEST 2 - BRAK PROJEKTU
    // ========================================

    @Test
    void shouldReturn404ForMissingProject()
            throws Exception {

        when(memberService.getProjectMembers(PROJECT_ID))
                .thenThrow(
                        new NoSuchElementException(
                                "Projekt nie istnieje."
                        )
                );

        mockMvc.perform(
                        get(MEMBERS_URL)
                )
                .andExpect(status().isNotFound());
    }

    // ========================================
    // TEST 3 - DODAWANIE CZLONKA
    // ========================================

    @Test
    void shouldReturn201WhenAddingMember()
            throws Exception {

        // Mockito domyslnie zwroci null.
        // Testujemy tutaj status HTTP,
        // nie serializacje danych MemberInfo.

        mockMvc.perform(
                        post(MEMBERS_URL)
                                .contentType(
                                        MediaType.APPLICATION_JSON
                                )
                                .content("""
                                {
                                  "userId": 11,
                                  "role": "MEMBER"
                                }
                                """)
                )
                .andExpect(status().isCreated());

        verify(memberService)
                .addMember(
                        PROJECT_ID,
                        USER_ID,
                        "MEMBER"
                );
    }

    // ========================================
    // TEST 4 - BLEDNA ROLA
    // ========================================

    @Test
    void shouldReturn400ForInvalidMemberRole()
            throws Exception {

        when(memberService.addMember(
                PROJECT_ID,
                USER_ID,
                "INVALID"
        )).thenThrow(
                new IllegalArgumentException(
                        "Niepoprawna rola."
                )
        );

        mockMvc.perform(
                        post(MEMBERS_URL)
                                .contentType(
                                        MediaType.APPLICATION_JSON
                                )
                                .content("""
                                {
                                  "userId": 11,
                                  "role": "INVALID"
                                }
                                """)
                )
                .andExpect(status().isBadRequest());
    }

    // ========================================
    // TEST 5 - UZYTKOWNIK NIE ISTNIEJE
    // ========================================

    @Test
    void shouldReturn404ForUnknownUser()
            throws Exception {

        when(memberService.addMember(
                PROJECT_ID,
                USER_ID,
                "MEMBER"
        )).thenThrow(
                new NoSuchElementException(
                        "Uzytkownik nie istnieje."
                )
        );

        mockMvc.perform(
                        post(MEMBERS_URL)
                                .contentType(
                                        MediaType.APPLICATION_JSON
                                )
                                .content("""
                                {
                                  "userId": 11,
                                  "role": "MEMBER"
                                }
                                """)
                )
                .andExpect(status().isNotFound());
    }

    // ========================================
    // TEST 6 - DUPLIKAT CZLONKOSTWA
    // ========================================

    @Test
    void shouldReturn409ForDuplicateMember()
            throws Exception {

        when(memberService.addMember(
                PROJECT_ID,
                USER_ID,
                "MEMBER"
        )).thenThrow(
                new IllegalStateException(
                        "Uzytkownik juz nalezy do projektu."
                )
        );

        mockMvc.perform(
                        post(MEMBERS_URL)
                                .contentType(
                                        MediaType.APPLICATION_JSON
                                )
                                .content("""
                                {
                                  "userId": 11,
                                  "role": "MEMBER"
                                }
                                """)
                )
                .andExpect(status().isConflict());
    }

    // ========================================
    // TEST 7 - POPRAWNA ZMIANA ROLI
    // ========================================

    @Test
    void shouldReturn200ForRoleUpdate()
            throws Exception {

        mockMvc.perform(
                        put(MEMBERS_URL + "/11/role")
                                .contentType(
                                        MediaType.APPLICATION_JSON
                                )
                                .content("""
                                {
                                  "role": "OWNER"
                                }
                                """)
                )
                .andExpect(status().isOk());

        verify(memberService)
                .updateMemberRole(
                        PROJECT_ID,
                        USER_ID,
                        "OWNER"
                );
    }

    // ========================================
    // TEST 8 - NIEPOPRAWNA ZMIANA ROLI
    // ========================================

    @Test
    void shouldReturn400ForInvalidRoleUpdate()
            throws Exception {

        when(memberService.updateMemberRole(
                PROJECT_ID,
                USER_ID,
                "INVALID"
        )).thenThrow(
                new IllegalArgumentException(
                        "Niepoprawna rola."
                )
        );

        mockMvc.perform(
                        put(MEMBERS_URL + "/11/role")
                                .contentType(
                                        MediaType.APPLICATION_JSON
                                )
                                .content("""
                                {
                                  "role": "INVALID"
                                }
                                """)
                )
                .andExpect(status().isBadRequest());
    }

    // ========================================
    // TEST 9 - NIEISTNIEJACE CZLONKOSTWO
    // ========================================

    @Test
    void shouldReturn404ForMissingRoleUpdate()
            throws Exception {

        when(memberService.updateMemberRole(
                PROJECT_ID,
                USER_ID,
                "OWNER"
        )).thenThrow(
                new NoSuchElementException(
                        "Nie znaleziono czlonka."
                )
        );

        mockMvc.perform(
                        put(MEMBERS_URL + "/11/role")
                                .contentType(
                                        MediaType.APPLICATION_JSON
                                )
                                .content("""
                                {
                                  "role": "OWNER"
                                }
                                """)
                )
                .andExpect(status().isNotFound());
    }

    // ========================================
    // TEST 10 - POPRAWNE USUWANIE CZLONKA
    // ========================================

    @Test
    void shouldReturn204ForRemovedMember()
            throws Exception {

        mockMvc.perform(
                        delete(MEMBERS_URL + "/11")
                )
                .andExpect(status().isNoContent());

        verify(memberService)
                .removeMember(
                        PROJECT_ID,
                        USER_ID
                );
    }

    // ========================================
    // TEST 11 - BRAK CZLONKA DO USUNIECIA
    // ========================================

    @Test
    void shouldReturn404WhenRemovingMissingMember()
            throws Exception {

        doThrow(
                new NoSuchElementException(
                        "Nie znaleziono czlonka."
                )
        ).when(memberService)
                .removeMember(
                        PROJECT_ID,
                        USER_ID
                );

        mockMvc.perform(
                        delete(MEMBERS_URL + "/11")
                )
                .andExpect(status().isNotFound());
    }

    // ========================================
    // TEST 12 - KONFLIKT PRZY USUWANIU
    // ========================================

    @Test
    void shouldReturn409ForRemovalConflict()
            throws Exception {

        doThrow(
                new DataIntegrityViolationException(
                        "Powiazane dane."
                )
        ).when(memberService)
                .removeMember(
                        PROJECT_ID,
                        USER_ID
                );

        mockMvc.perform(
                        delete(MEMBERS_URL + "/11")
                )
                .andExpect(status().isConflict());
    }
}
