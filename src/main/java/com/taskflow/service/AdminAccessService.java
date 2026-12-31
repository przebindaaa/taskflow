
package com.taskflow.service;

import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;

@Service
public class AdminAccessService {

    private final ProjectAccessService projectAccessService;

    public AdminAccessService(
            ProjectAccessService projectAccessService) {

        this.projectAccessService = projectAccessService;
    }

    // ========================================
    // SPRAWDZANIE ADMINISTRATORA
    // ========================================

    public boolean isCurrentUserAdmin() {

        Authentication authentication =
                SecurityContextHolder
                        .getContext()
                        .getAuthentication();

        return isAdmin(authentication);
    }

    public boolean isAdmin(Authentication authentication) {

        if (authentication == null ||
                !authentication.isAuthenticated() ||
                "anonymousUser".equals(
                        authentication.getPrincipal()
                )) {

            return false;
        }

        // Administrator jest wskazywany przez
        // zmienną środowiskową komputera.
        //
        // Brak zmiennej oznacza brak uprawnień
        // administracyjnych.

        String adminIdText =
                System.getenv("TASKFLOW_ADMIN_USER_ID");

        if (adminIdText == null ||
                adminIdText.isBlank()) {

            return false;
        }

        try {

            Long configuredAdminId =
                    Long.valueOf(adminIdText.trim());

            if (configuredAdminId <= 0) {
                return false;
            }

            // Pobieramy prawdziwe ID użytkownika
            // z bazy PostgreSQL, a nie z danych
            // przesłanych przez przeglądarkę.

            Long currentUserId =
                    projectAccessService
                            .getCurrentUser(
                                    authentication.getName()
                            )
                            .id();

            return configuredAdminId.equals(currentUserId);

        } catch (NumberFormatException exception) {

            return false;
        }
    }
}
