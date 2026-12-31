
package com.taskflow.config;

import com.taskflow.model.Task;

import com.taskflow.repository.TaskRepository;

import com.taskflow.service.AdminAccessService;
import com.taskflow.service.ProjectAccessService;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import org.springframework.http.HttpMethod;

import org.springframework.security.authorization.AuthorizationDecision;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.core.Authentication;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.access.intercept.RequestAuthorizationContext;
import org.springframework.security.web.csrf.CsrfTokenRequestAttributeHandler;

import java.util.Optional;
import java.util.function.Supplier;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Configuration
public class SecurityConfig {

    private final ProjectAccessService projectAccessService;
    private final TaskRepository taskRepository;
    private final AdminAccessService adminAccessService;

    // ========================================
    // ŚCIEŻKI ZESPOŁÓW I ZADAŃ
    // ========================================

    private static final Pattern MEMBERS_PATH =
            Pattern.compile(
                    "^/api/projects/(\\d+)/members" +
                            "(?:/(\\d+)(?:/role)?)?/?$"
            );

    private static final Pattern TASK_PATH =
            Pattern.compile(
                    "^/api/tasks/(\\d+)" +
                            "(?:/(status|assignee))?/?$"
            );

    public SecurityConfig(
            ProjectAccessService projectAccessService,
            TaskRepository taskRepository,
            AdminAccessService adminAccessService) {

        this.projectAccessService = projectAccessService;
        this.taskRepository = taskRepository;
        this.adminAccessService = adminAccessService;
    }

    // ========================================
    // KONFIGURACJA SPRING SECURITY
    // ========================================

    @Bean
    public SecurityFilterChain securityFilterChain(
            HttpSecurity http) throws Exception {

        http
                .csrf(csrf -> csrf
                        .csrfTokenRequestHandler(
                                new CsrfTokenRequestAttributeHandler()
                        )
                )

                .authorizeHttpRequests(authorize -> authorize

                        // Publiczna strona logowania
                        .requestMatchers(
                                "/login",
                                "/login.html",
                                "/login.css",
                                "/auth/csrf",
                                "/error"
                        ).permitAll()

                        // ====================================
                        // ETAP 39: UŻYTKOWNICY
                        // ====================================

                        // Odczyt listy jest dostępny
                        // dla zalogowanych użytkowników.
                        //
                        // Dodawanie, edycja i usuwanie
                        // wymagają uprawnienia ADMIN.
                        .requestMatchers(
                                "/api/users",
                                "/api/users/**"
                        )
                        .access(this::authorizeUsers)

                        // ====================================
                        // ETAP 37B: ZADANIA
                        // ====================================

                        .requestMatchers(
                                HttpMethod.PATCH,
                                "/api/tasks/{taskId}/status"
                        )
                        .access(this::authorizeTaskModification)

                        .requestMatchers(
                                HttpMethod.PATCH,
                                "/api/tasks/{taskId}/assignee"
                        )
                        .access(this::authorizeTaskModification)

                        .requestMatchers(
                                HttpMethod.DELETE,
                                "/api/tasks/{taskId}"
                        )
                        .access(this::authorizeTaskModification)

                        // ====================================
                        // ETAP 34: ZESPOŁY
                        // ====================================

                        .requestMatchers(
                                "/api/projects/{projectId}/members",
                                "/api/projects/{projectId}/members/**"
                        )
                        .access(this::authorizeProjectMembers)

                        // Reszta aplikacji wymaga logowania.
                        .anyRequest().authenticated()
                )

                .formLogin(form -> form
                        .loginPage("/login.html")
                        .loginProcessingUrl("/login")
                        .defaultSuccessUrl("/", false)
                        .failureUrl("/login.html?error")
                        .permitAll()
                )

                .logout(logout -> logout
                        .logoutUrl("/logout")
                        .logoutSuccessUrl("/login.html?logout")
                        .invalidateHttpSession(true)
                        .clearAuthentication(true)
                        .deleteCookies("JSESSIONID")
                        .permitAll()
                );

        return http.build();
    }

    // ========================================
    // ETAP 39: ZARZĄDZANIE UŻYTKOWNIKAMI
    // ========================================

    private AuthorizationDecision authorizeUsers(
            Supplier<? extends Authentication> authenticationSupplier,
            RequestAuthorizationContext context) {

        Authentication authentication =
                authenticationSupplier.get();

        if (!isAuthenticated(authentication)) {
            return deny();
        }

        String method = context.getRequest()
                .getMethod()
                .toUpperCase();

        // Odczyt użytkowników pozostaje dostępny
        // dla zalogowanych osób.
        if ("GET".equals(method)) {
            return new AuthorizationDecision(true);
        }

        // Operacje zapisu dostępne tylko
        // dla administratora aplikacji.
        if ("POST".equals(method) ||
                "PUT".equals(method) ||
                "PATCH".equals(method) ||
                "DELETE".equals(method)) {

            boolean allowed =
                    adminAccessService.isAdmin(authentication);

            return new AuthorizationDecision(allowed);
        }

        // Nieznane metody blokujemy.
        return deny();
    }

    // ========================================
    // ETAP 37B: MODYFIKACJA ZADAŃ
    // ========================================

    private AuthorizationDecision authorizeTaskModification(
            Supplier<? extends Authentication> authenticationSupplier,
            RequestAuthorizationContext context) {

        Authentication authentication =
                authenticationSupplier.get();

        if (!isAuthenticated(authentication)) {
            return deny();
        }

        String path = context.getRequest()
                .getServletPath();

        Matcher matcher = TASK_PATH.matcher(path);

        if (!matcher.matches()) {
            return deny();
        }

        Long taskId;

        try {

            taskId = Long.valueOf(matcher.group(1));

        } catch (NumberFormatException exception) {

            return deny();
        }

        String method = context.getRequest()
                .getMethod()
                .toUpperCase();

        String operation = matcher.group(2);

        boolean validPatch =
                "PATCH".equals(method)
                        &&
                        ("status".equals(operation)
                                || "assignee".equals(operation));

        boolean validDelete =
                "DELETE".equals(method)
                        &&
                        operation == null;

        if (!validPatch && !validDelete) {
            return deny();
        }

        Optional<Task> optionalTask =
                taskRepository.findById(taskId);

        if (optionalTask.isEmpty()) {
            return deny();
        }

        Long projectId =
                optionalTask.get().getProjectId();

        if (projectId == null) {
            return deny();
        }

        boolean allowed =
                projectAccessService.isProjectMember(
                        authentication.getName(),
                        projectId
                );

        return new AuthorizationDecision(allowed);
    }

    // ========================================
    // ETAP 34: DOSTĘP DO ZESPOŁU
    // ========================================

    private AuthorizationDecision authorizeProjectMembers(
            Supplier<? extends Authentication> authenticationSupplier,
            RequestAuthorizationContext context) {

        Authentication authentication =
                authenticationSupplier.get();

        if (!isAuthenticated(authentication)) {
            return deny();
        }

        String email = authentication.getName();

        String path = context.getRequest()
                .getServletPath();

        Matcher matcher = MEMBERS_PATH.matcher(path);

        if (!matcher.matches()) {
            return deny();
        }

        Long projectId;

        try {

            projectId = Long.valueOf(matcher.group(1));

        } catch (NumberFormatException exception) {

            return deny();
        }

        String method = context.getRequest()
                .getMethod()
                .toUpperCase();

        // Członkowie projektu mogą
        // odczytywać skład zespołu.
        if ("GET".equals(method)) {

            boolean allowed =
                    projectAccessService.isProjectMember(
                            email,
                            projectId
                    );

            return new AuthorizationDecision(allowed);
        }

        // Zarządzanie zespołem wymaga OWNER.
        if (!"POST".equals(method) &&
                !"PUT".equals(method) &&
                !"PATCH".equals(method) &&
                !"DELETE".equals(method)) {

            return deny();
        }

        boolean isOwner =
                projectAccessService.isProjectOwner(
                        email,
                        projectId
                );

        if (!isOwner) {
            return deny();
        }

        // Nie pozwalamy usunąć własnego
        // członkostwa ani zmienić własnej roli.
        String targetUserIdText = matcher.group(2);

        if (targetUserIdText != null &&
                ("DELETE".equals(method) ||
                        "PUT".equals(method) ||
                        "PATCH".equals(method))) {

            try {

                Long targetUserId =
                        Long.valueOf(targetUserIdText);

                Long currentUserId =
                        projectAccessService
                                .getCurrentUser(email)
                                .id();

                if (currentUserId.equals(targetUserId)) {
                    return deny();
                }

            } catch (NumberFormatException exception) {

                return deny();
            }
        }

        return new AuthorizationDecision(true);
    }

    // ========================================
    // METODY POMOCNICZE
    // ========================================

    private boolean isAuthenticated(
            Authentication authentication) {

        return authentication != null
                &&
                authentication.isAuthenticated()
                &&
                !"anonymousUser".equals(
                        authentication.getPrincipal()
                );
    }

    private AuthorizationDecision deny() {
        return new AuthorizationDecision(false);
    }
}
