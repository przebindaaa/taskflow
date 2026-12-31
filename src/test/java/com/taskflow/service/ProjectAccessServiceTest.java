
package com.taskflow.service;

import com.taskflow.model.AppUser;
import com.taskflow.model.LoginAccount;
import com.taskflow.model.Project;
import com.taskflow.model.ProjectMember;

import com.taskflow.repository.LoginAccountRepository;
import com.taskflow.repository.ProjectMemberRepository;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import org.springframework.security.access.AccessDeniedException;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class ProjectAccessServiceTest {

    private LoginAccountRepository accountRepository;
    private ProjectMemberRepository memberRepository;

    private ProjectAccessService service;

    private static final String EMAIL =
            "test@example.com";

    private static final Long USER_ID = 11L;
    private static final Long PROJECT_ID = 6L;

    @BeforeEach
    void setUp() {

        accountRepository =
                mock(LoginAccountRepository.class);

        memberRepository =
                mock(ProjectMemberRepository.class);

        service = new ProjectAccessService(
                accountRepository,
                memberRepository
        );
    }

    // ========================================
    // METODY POMOCNICZE
    // ========================================

    private AppUser prepareEnabledUser() {

        AppUser user = mock(AppUser.class);
        LoginAccount account =
                mock(LoginAccount.class);

        when(user.getId()).thenReturn(USER_ID);

        when(account.isEnabled()).thenReturn(true);
        when(account.getUser()).thenReturn(user);

        when(accountRepository
                .findByUser_EmailIgnoreCase(EMAIL))
                .thenReturn(Optional.of(account));

        return user;
    }

    // ========================================
    // TEST 1 - BRAK ADRESU EMAIL
    // ========================================

    @Test
    void shouldRejectMissingEmail() {

        assertThrows(
                AccessDeniedException.class,
                () -> service.getCurrentUser(null)
        );

        verifyNoInteractions(
                accountRepository,
                memberRepository
        );
    }

    // ========================================
    // TEST 2 - BRAK KONTA LOGOWANIA
    // ========================================

    @Test
    void shouldRejectMissingAccount() {

        when(accountRepository
                .findByUser_EmailIgnoreCase(EMAIL))
                .thenReturn(Optional.empty());

        assertThrows(
                AccessDeniedException.class,
                () -> service.getCurrentUser(EMAIL)
        );

        verifyNoInteractions(memberRepository);
    }

    // ========================================
    // TEST 3 - KONTO WYLACZONE
    // ========================================

    @Test
    void shouldRejectDisabledAccount() {

        LoginAccount account =
                mock(LoginAccount.class);

        when(accountRepository
                .findByUser_EmailIgnoreCase(EMAIL))
                .thenReturn(Optional.of(account));

        when(account.isEnabled()).thenReturn(false);

        assertThrows(
                AccessDeniedException.class,
                () -> service.getCurrentUser(EMAIL)
        );

        verifyNoInteractions(memberRepository);
    }

    // ========================================
    // TEST 4 - DANE UZYTKOWNIKA
    // ========================================

    @Test
    void shouldReturnCurrentUserInfo() {

        AppUser user = prepareEnabledUser();

        when(user.getFullName())
                .thenReturn("Jan Kowalski");

        when(user.getEmail())
                .thenReturn(EMAIL);

        ProjectAccessService.CurrentUserInfo info =
                service.getCurrentUser(EMAIL);

        assertEquals(USER_ID, info.id());

        assertEquals(
                "Jan Kowalski",
                info.fullName()
        );

        assertEquals(EMAIL, info.email());
    }

    // ========================================
    // TEST 5 - CZLONKOSTWO ISTNIEJE
    // ========================================

    @Test
    void shouldRecognizeProjectMember() {

        prepareEnabledUser();

        when(memberRepository
                .existsByProject_IdAndUser_Id(
                        PROJECT_ID,
                        USER_ID
                ))
                .thenReturn(true);

        assertTrue(
                service.isProjectMember(
                        EMAIL,
                        PROJECT_ID
                )
        );

        verify(memberRepository)
                .existsByProject_IdAndUser_Id(
                        PROJECT_ID,
                        USER_ID
                );
    }

    // ========================================
    // TEST 6 - BRAK CZLONKOSTWA
    // ========================================

    @Test
    void shouldRejectProjectMembershipCheck() {

        prepareEnabledUser();

        when(memberRepository
                .existsByProject_IdAndUser_Id(
                        PROJECT_ID,
                        USER_ID
                ))
                .thenReturn(false);

        assertThrows(
                AccessDeniedException.class,
                () -> service.requireProjectMember(
                        EMAIL,
                        PROJECT_ID
                )
        );
    }

    // ========================================
    // TEST 7 - NULL PROJECT ID
    // ========================================

    @Test
    void shouldRejectNullProjectId() {

        assertFalse(
                service.isProjectMember(
                        EMAIL,
                        null
                )
        );

        assertFalse(
                service.isProjectOwner(
                        EMAIL,
                        null
                )
        );

        verifyNoInteractions(
                accountRepository,
                memberRepository
        );
    }

    // ========================================
    // TEST 8 - ROLA OWNER
    // ========================================

    @Test
    void shouldRecognizeOwner() {

        prepareEnabledUser();

        ProjectMember membership =
                mock(ProjectMember.class);

        when(membership.getRole())
                .thenReturn("OWNER");

        when(memberRepository
                .findByProject_IdAndUser_Id(
                        PROJECT_ID,
                        USER_ID
                ))
                .thenReturn(Optional.of(membership));

        assertTrue(
                service.isProjectOwner(
                        EMAIL,
                        PROJECT_ID
                )
        );

        assertDoesNotThrow(
                () -> service.requireProjectOwner(
                        EMAIL,
                        PROJECT_ID
                )
        );
    }

    // ========================================
    // TEST 9 - MEMBER TO NIE OWNER
    // ========================================

    @Test
    void memberShouldNotHaveOwnerRights() {

        prepareEnabledUser();

        ProjectMember membership =
                mock(ProjectMember.class);

        when(membership.getRole())
                .thenReturn("MEMBER");

        when(memberRepository
                .findByProject_IdAndUser_Id(
                        PROJECT_ID,
                        USER_ID
                ))
                .thenReturn(Optional.of(membership));

        assertFalse(
                service.isProjectOwner(
                        EMAIL,
                        PROJECT_ID
                )
        );

        assertThrows(
                AccessDeniedException.class,
                () -> service.requireProjectOwner(
                        EMAIL,
                        PROJECT_ID
                )
        );
    }

    // ========================================
    // TEST 10 - BRAK ROLI W PROJEKCIE
    // ========================================

    @Test
    void missingMembershipShouldNotGrantOwner() {

        prepareEnabledUser();

        when(memberRepository
                .findByProject_IdAndUser_Id(
                        PROJECT_ID,
                        USER_ID
                ))
                .thenReturn(Optional.empty());

        assertFalse(
                service.isProjectOwner(
                        EMAIL,
                        PROJECT_ID
                )
        );
    }

    // ========================================
    // TEST 11 - LISTA MOICH PROJEKTOW
    // ========================================

    @Test
    void shouldReturnProjectsWithRoles() {

        prepareEnabledUser();

        Project project = mock(Project.class);
        ProjectMember membership =
                mock(ProjectMember.class);

        when(project.getId()).thenReturn(PROJECT_ID);

        when(project.getName())
                .thenReturn("Projekt testowy");

        when(membership.getProject())
                .thenReturn(project);

        when(membership.getRole())
                .thenReturn("MEMBER");

        when(memberRepository.findByUser_Id(USER_ID))
                .thenReturn(List.of(membership));

        List<ProjectAccessService.MyProjectInfo> result =
                service.getMyProjects(EMAIL);

        assertEquals(1, result.size());

        assertEquals(
                PROJECT_ID,
                result.get(0).projectId()
        );

        assertEquals(
                "Projekt testowy",
                result.get(0).projectName()
        );

        assertEquals(
                "MEMBER",
                result.get(0).role()
        );
    }

    // ========================================
    // TEST 12 - BRAK PROJEKTOW
    // ========================================

    @Test
    void shouldReturnEmptyProjectsList() {

        prepareEnabledUser();

        when(memberRepository.findByUser_Id(USER_ID))
                .thenReturn(List.of());

        List<ProjectAccessService.MyProjectInfo> result =
                service.getMyProjects(EMAIL);

        assertNotNull(result);
        assertTrue(result.isEmpty());
    }
}
