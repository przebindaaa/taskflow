
package com.taskflow.controller;

import com.taskflow.model.Task;
import com.taskflow.service.ProjectAccessService;

import org.springframework.core.MethodParameter;
import org.springframework.http.MediaType;
import org.springframework.http.server.ServerHttpRequest;
import org.springframework.http.server.ServerHttpResponse;
import org.springframework.http.server.ServletServerHttpRequest;

import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;

import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.servlet.mvc.method.annotation.ResponseBodyAdvice;

import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

@ControllerAdvice
public class TaskVisibilityAdvice
        implements ResponseBodyAdvice<Object> {

    private final ProjectAccessService projectAccessService;

    public TaskVisibilityAdvice(
            ProjectAccessService projectAccessService) {

        this.projectAccessService = projectAccessService;
    }

    // ========================================
    // KTÓRE ODPOWIEDZI OBSŁUGUJEMY?
    // ========================================

    @Override
    public boolean supports(
            MethodParameter returnType,
            Class converterType) {

        // Tylko odpowiedzi naszego kontrolera
        // zadań, a nie innych modułów.
        return TaskController.class.isAssignableFrom(
                returnType.getContainingClass()
        );
    }

    // ========================================
    // FILTROWANIE GŁÓWNEJ LISTY ZADAŃ
    // ========================================

    @Override
    public Object beforeBodyWrite(
            Object body,
            MethodParameter returnType,
            MediaType selectedContentType,
            Class selectedConverterType,
            ServerHttpRequest request,
            ServerHttpResponse response) {

        // Filtrujemy tylko żądania GET.
        if (!"GET".equalsIgnoreCase(
                request.getMethod().name()
        )) {
            return body;
        }

        if (!(request instanceof ServletServerHttpRequest servletRequest)) {
            return body;
        }

        String path = servletRequest
                .getServletRequest()
                .getServletPath();

        // Tylko GET /api/tasks.
        // Nie ingerujemy w inne adresy.
        if (!"/api/tasks".equals(path)
                && !"/api/tasks/".equals(path)) {
            return body;
        }

        Authentication authentication =
                SecurityContextHolder
                        .getContext()
                        .getAuthentication();

        if (authentication == null ||
                !authentication.isAuthenticated() ||
                "anonymousUser".equals(
                        authentication.getPrincipal()
                )) {

            throw new AccessDeniedException(
                    "Użytkownik nie jest zalogowany."
            );
        }

        // Pobieramy dostępne projekty
        // dla aktualnie zalogowanej osoby.
        Set<Long> allowedProjectIds =
                projectAccessService
                        .getMyProjects(
                                authentication.getName()
                        )
                        .stream()
                        .map(
                                ProjectAccessService
                                        .MyProjectInfo::projectId
                        )
                        .collect(Collectors.toSet());

        // Pusta odpowiedź oznacza brak zadań.
        if (body == null) {
            return List.of();
        }

        // Oczekujemy listy zadań.
        // Nieznany format odpowiedzi nie może
        // spowodować przypadkowego ujawnienia danych.
        if (!(body instanceof List<?> originalList)) {

            throw new IllegalStateException(
                    "Nieoczekiwany format listy zadań."
            );
        }

        // Dodatkowo sprawdzamy typ każdego
        // elementu odpowiedzi.
        for (Object element : originalList) {

            if (!(element instanceof Task)) {

                throw new IllegalStateException(
                        "Nieoczekiwany element listy zadań."
                );
            }
        }

        // Filtrujemy na podstawie członkostwa
        // użytkownika w projekcie.
        return originalList.stream()
                .map(element -> (Task) element)
                .filter(task ->
                        task.getProjectId() != null
                                &&
                                allowedProjectIds.contains(
                                        task.getProjectId()
                                )
                )
                .toList();
    }
}
