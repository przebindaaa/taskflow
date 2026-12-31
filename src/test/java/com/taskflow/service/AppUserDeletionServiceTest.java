
package com.taskflow.service;

import com.taskflow.model.AppUser;

import com.taskflow.repository.AppUserRepository;
import com.taskflow.repository.LoginAccountRepository;
import com.taskflow.repository.ProjectMemberRepository;
import com.taskflow.repository.TaskRepository;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class AppUserDeletionServiceTest {

    private AppUserRepository appUserRepository;
    private ProjectMemberRepository memberRepository;
    private TaskRepository taskRepository;
    private LoginAccountRepository accountRepository;

    private AppUserService userService;

    private static final Long USER_ID = 11L;

    @BeforeEach
    void setUp() {

        appUserRepository =
                mock(AppUserRepository.class);

        memberRepository =
                mock(ProjectMemberRepository.class);

        taskRepository =
                mock(TaskRepository.class);

        accountRepository =
                mock(LoginAccountRepository.class);

        userService = new AppUserService(
                appUserRepository,
                memberRepository,
                taskRepository,
                accountRepository
        );
    }

    // ========================================
    // METODY POMOCNICZE
    // ========================================

    private AppUser prepareExistingUser() {

        AppUser user = new AppUser(
                "Testowy Członek",
                "member@example.com"
        );

        user.setId(USER_ID);

        when(appUserRepository.findById(USER_ID))
                .thenReturn(Optional.of(user));

        return user;
    }

    private void verifyNothingDeleted() {

        verify(appUserRepository, never())
                .delete(any(AppUser.class));

        verify(appUserRepository, never())
                .flush();
    }

    // ========================================
    // TEST 1 - NIEISTNIEJACY UZYTKOWNIK
    // ========================================

    @Test
    void shouldReturnFalseForMissingUser() {

        when(appUserRepository.findById(USER_ID))
                .thenReturn(Optional.empty());

        boolean deleted =
                userService.deleteUser(USER_ID);

        assertFalse(deleted);

        verifyNothingDeleted();

        verifyNoInteractions(
                accountRepository,
                taskRepository,
                memberRepository
        );
    }

    // ========================================
    // TEST 2 - KONTO LOGOWANIA
    // ========================================

    @Test
    void shouldBlockUserWithLoginAccount() {

        prepareExistingUser();

        when(accountRepository.existsByUser_Id(USER_ID))
                .thenReturn(true);

        IllegalStateException exception =
                assertThrows(
                        IllegalStateException.class,
                        () -> userService.deleteUser(USER_ID)
                );

        assertTrue(
                exception.getMessage()
                        .contains("konto logowania")
        );

        verifyNothingDeleted();
    }

    // ========================================
    // TEST 3 - PRZYPISANE ZADANIA
    // ========================================

    @Test
    void shouldBlockUserWithAssignedTasks() {

        prepareExistingUser();

        when(taskRepository.existsByAssignee_Id(USER_ID))
                .thenReturn(true);

        IllegalStateException exception =
                assertThrows(
                        IllegalStateException.class,
                        () -> userService.deleteUser(USER_ID)
                );

        assertTrue(
                exception.getMessage()
                        .contains("przypisane zadania")
        );

        verifyNothingDeleted();
    }

    // ========================================
    // TEST 4 - CZLONKOSTWO W PROJEKCIE
    // ========================================

    @Test
    void shouldBlockProjectMemberDeletion() {

        prepareExistingUser();

        when(memberRepository.existsByUser_Id(USER_ID))
                .thenReturn(true);

        IllegalStateException exception =
                assertThrows(
                        IllegalStateException.class,
                        () -> userService.deleteUser(USER_ID)
                );

        assertTrue(
                exception.getMessage()
                        .contains("zespołu projektowego")
        );

        verifyNothingDeleted();
    }

    // ========================================
    // TEST 5 - USUWANIE BEZ POWIAZAN
    // ========================================

    @Test
    void shouldDeleteUserWithoutDependencies() {

        AppUser user = prepareExistingUser();

        boolean deleted =
                userService.deleteUser(USER_ID);

        assertTrue(deleted);

        var order = inOrder(
                accountRepository,
                taskRepository,
                memberRepository,
                appUserRepository
        );

        order.verify(accountRepository)
                .existsByUser_Id(USER_ID);

        order.verify(taskRepository)
                .existsByAssignee_Id(USER_ID);

        order.verify(memberRepository)
                .existsByUser_Id(USER_ID);

        order.verify(appUserRepository)
                .delete(user);

        order.verify(appUserRepository)
                .flush();
    }

    // ========================================
    // TEST 6 - PRIORYTET KONTA LOGOWANIA
    // ========================================

    @Test
    void shouldCheckLoginAccountBeforeTasks() {

        prepareExistingUser();

        when(accountRepository.existsByUser_Id(USER_ID))
                .thenReturn(true);

        assertThrows(
                IllegalStateException.class,
                () -> userService.deleteUser(USER_ID)
        );

        verify(accountRepository)
                .existsByUser_Id(USER_ID);

        verifyNoInteractions(
                taskRepository,
                memberRepository
        );

        verifyNothingDeleted();
    }

    // ========================================
    // TEST 7 - PRIORYTET ZADAN
    // ========================================

    @Test
    void shouldCheckTasksBeforeMemberships() {

        prepareExistingUser();

        when(taskRepository.existsByAssignee_Id(USER_ID))
                .thenReturn(true);

        assertThrows(
                IllegalStateException.class,
                () -> userService.deleteUser(USER_ID)
        );

        verify(taskRepository)
                .existsByAssignee_Id(USER_ID);

        verifyNoInteractions(memberRepository);

        verifyNothingDeleted();
    }

    // ========================================
    // TEST 8 - BLAD USUWANIA
    // ========================================

    @Test
    void shouldPropagateRepositoryDeleteError() {

        AppUser user = prepareExistingUser();

        doThrow(
                new IllegalStateException(
                        "Błąd zapisu w bazie."
                )
        ).when(appUserRepository)
                .delete(user);

        assertThrows(
                IllegalStateException.class,
                () -> userService.deleteUser(USER_ID)
        );

        verify(appUserRepository)
                .delete(user);

        verify(appUserRepository, never())
                .flush();
    }

    // ========================================
    // TEST 9 - BLAD FLUSH
    // ========================================

    @Test
    void shouldPropagateFlushError() {

        AppUser user = prepareExistingUser();

        doThrow(
                new IllegalStateException(
                        "Błąd synchronizacji z bazą."
                )
        ).when(appUserRepository)
                .flush();

        assertThrows(
                IllegalStateException.class,
                () -> userService.deleteUser(USER_ID)
        );

        verify(appUserRepository)
                .delete(user);

        verify(appUserRepository)
                .flush();
    }
}
