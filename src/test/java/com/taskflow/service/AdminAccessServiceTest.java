package com.taskflow.service;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.mockito.Mockito.mock;

class AdminAccessServiceTest {

    private AdminAccessService adminAccessService;

    @BeforeEach
    void setUp() {

        // Tworzymy atrapę zależności.
        // Mockito nie łączy się z PostgreSQL.

        ProjectAccessService projectAccessService =
                mock(ProjectAccessService.class);

        adminAccessService =
                new AdminAccessService(projectAccessService);

        SecurityContextHolder.clearContext();
    }

    @AfterEach
    void tearDown() {

        // Czyścimy kontekst po każdym teście,
        // aby testy nie wpływały na siebie.

        SecurityContextHolder.clearContext();
    }

    // ========================================
    // TEST 1: BRAK UWIERZYTELNIENIA
    // ========================================

    @Test
    void shouldRejectNullAuthentication() {

        boolean result =
                adminAccessService.isAdmin(null);

        assertFalse(
                result,
                "Brak uwierzytelnienia nie może " +
                        "dawać uprawnień administratora."
        );
    }

    // ========================================
    // TEST 2: UŻYTKOWNIK ANONIMOWY
    // ========================================

    @Test
    void shouldRejectAnonymousUser() {

        UsernamePasswordAuthenticationToken authentication =
                new UsernamePasswordAuthenticationToken(
                        "anonymousUser",
                        null,
                        java.util.List.of()
                );

        boolean result =
                adminAccessService.isAdmin(authentication);

        assertFalse(
                result,
                "Użytkownik anonimowy nie może być ADMIN."
        );
    }

    // ========================================
    // TEST 3: NIEZALOGOWANE KONTO
    // ========================================

    @Test
    void shouldRejectUnauthenticatedAccount() {

        UsernamePasswordAuthenticationToken authentication =
                new UsernamePasswordAuthenticationToken(
                        "member42b@example.com",
                        "test-password"
                );

        boolean result =
                adminAccessService.isAdmin(authentication);

        assertFalse(
                result,
                "Nieuwierzytelnione konto nie może " +
                        "otrzymać uprawnień administratora."
        );
    }

    // ========================================
    // TEST 4: PUSTY KONTEKST SECURITY
    // ========================================

    @Test
    void shouldRejectEmptySecurityContext() {

        SecurityContextHolder.clearContext();

        boolean result =
                adminAccessService.isCurrentUserAdmin();

        assertFalse(
                result,
                "Pusty kontekst bezpieczeństwa " +
                        "nie może mieć dostępu ADMIN."
        );
    }
}
