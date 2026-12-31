
package com.taskflow.service;

import com.taskflow.dto.TaskRequest;

import com.taskflow.model.AppUser;
import com.taskflow.model.Project;
import com.taskflow.model.Task;

import com.taskflow.repository.AppUserRepository;
import com.taskflow.repository.ProjectMemberRepository;
import com.taskflow.repository.ProjectRepository;
import com.taskflow.repository.TaskRepository;

import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

@Service
public class TaskService {

    private final TaskRepository taskRepository;
    private final ProjectRepository projectRepository;
    private final AppUserRepository userRepository;
    private final ProjectMemberRepository memberRepository;
    private final ProjectAccessService projectAccessService;

    public TaskService(
            TaskRepository taskRepository,
            ProjectRepository projectRepository,
            AppUserRepository userRepository,
            ProjectMemberRepository memberRepository,
            ProjectAccessService projectAccessService) {

        this.taskRepository = taskRepository;
        this.projectRepository = projectRepository;
        this.userRepository = userRepository;
        this.memberRepository = memberRepository;
        this.projectAccessService = projectAccessService;
    }

    // ========================================
    // AKTUALNIE ZALOGOWANY UŻYTKOWNIK
    // ========================================

    private String getAuthenticatedEmail() {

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

        return authentication.getName();
    }

    // ========================================
    // SPRAWDZANIE DOSTĘPU DO PROJEKTU
    // ========================================

    private void requireProjectAccess(Long projectId) {

        if (projectId == null) {

            throw new AccessDeniedException(
                    "Zadanie nie ma przypisanego projektu."
            );
        }

        projectAccessService.requireProjectMember(
                getAuthenticatedEmail(),
                projectId
        );
    }

    // ========================================
    // SPRAWDZANIE DOSTĘPU DO ZADANIA
    // ========================================

    private void requireTaskAccess(Task task) {

        if (task == null) {

            throw new IllegalArgumentException(
                    "Nie znaleziono zadania."
            );
        }

        requireProjectAccess(task.getProjectId());
    }

    // ========================================
    // POBIERANIE ZADAŃ
    // TYLKO Z MOICH PROJEKTÓW
    // ========================================

    @Transactional(readOnly = true)
    public List<Task> getAllTasks() {

        String email = getAuthenticatedEmail();

        Set<Long> allowedProjectIds =
                projectAccessService
                        .getMyProjects(email)
                        .stream()
                        .map(
                                ProjectAccessService
                                        .MyProjectInfo::projectId
                        )
                        .collect(Collectors.toSet());

        if (allowedProjectIds.isEmpty()) {

            return List.of();
        }

        return taskRepository.findAll()
                .stream()
                .filter(task ->
                        task.getProjectId() != null
                                &&
                                allowedProjectIds.contains(
                                        task.getProjectId()
                                )
                )
                .toList();
    }

    // ========================================
    // WALIDACJA DANYCH ZADANIA
    // ========================================

    private void validateTask(TaskRequest request) {

        if (request == null) {

            throw new IllegalArgumentException(
                    "Nie przesłano danych zadania."
            );
        }

        if (request.title() == null ||
                request.title().isBlank() ||
                request.title().trim().length() > 100) {

            throw new IllegalArgumentException(
                    "Nazwa zadania musi mieć od 1 do 100 znaków."
            );
        }

        if (request.priority() == null ||
                !Set.of("Niski", "Średni", "Wysoki")
                        .contains(request.priority())) {

            throw new IllegalArgumentException(
                    "Nieprawidłowy priorytet zadania."
            );
        }

        if (request.deadline() == null) {

            throw new IllegalArgumentException(
                    "Termin wykonania jest wymagany."
            );
        }

        // Każde nowe lub edytowane zadanie
        // musi należeć do projektu.
        if (request.projectId() == null) {

            throw new IllegalArgumentException(
                    "Wybierz projekt dla zadania."
            );
        }
    }

    // ========================================
    // SPRAWDZANIE OSOBY ODPOWIEDZIALNEJ
    // ========================================

    private AppUser resolveAssignee(
            Long projectId,
            Long assigneeId) {

        // Zadanie może być bez wykonawcy.
        if (assigneeId == null) {

            return null;
        }

        if (projectId == null) {

            throw new IllegalArgumentException(
                    "Nie można przypisać wykonawcy " +
                            "do zadania bez projektu."
            );
        }

        AppUser user = userRepository
                .findById(assigneeId)
                .orElseThrow(() ->
                        new IllegalArgumentException(
                                "Wybrany użytkownik nie istnieje."
                        )
                );

        // Wykonawca musi należeć
        // do zespołu danego projektu.
        boolean isMember =
                memberRepository.existsByProject_IdAndUser_Id(
                        projectId,
                        assigneeId
                );

        if (!isMember) {

            throw new IllegalArgumentException(
                    "Wybrany użytkownik nie należy " +
                            "do zespołu tego projektu."
            );
        }

        return user;
    }

    // ========================================
    // DODAWANIE ZADANIA
    // ETAP 37C: KONTROLA CZŁONKOSTWA
    // ========================================

    @Transactional
    public Task addTaskToProject(TaskRequest request) {

        validateTask(request);

        // Pobieramy projekt wskazany
        // w formularzu nowego zadania.
        Project project = projectRepository
                .findById(request.projectId())
                .orElseThrow(() ->
                        new IllegalArgumentException(
                                "Wybrany projekt nie istnieje."
                        )
                );

        // NOWE ZABEZPIECZENIE:
        // nie można tworzyć zadań
        // w cudzym projekcie.
        requireProjectAccess(project.getId());

        Task task = new Task();

        task.setTitle(request.title().trim());
        task.setDescription(request.description());
        task.setPriority(request.priority());
        task.setDeadline(request.deadline());
        task.setStatus("todo");

        task.setProject(project);

        // Zachowujemy walidację wykonawcy.
        AppUser assignee = resolveAssignee(
                project.getId(),
                request.assigneeId()
        );

        task.setAssignee(assignee);

        return taskRepository.save(task);
    }

    // ========================================
    // EDYTOWANIE ZADANIA
    // ETAP 37C: KONTROLA CZŁONKOSTWA
    // ========================================

    @Transactional
    public Task updateTask(
            Long id,
            TaskRequest request) {

        Task task = taskRepository
                .findById(id)
                .orElse(null);

        if (task == null) {

            return null;
        }

        // NOWE ZABEZPIECZENIE:
        // sprawdzamy dostęp do projektu,
        // w którym zadanie obecnie się znajduje.
        requireTaskAccess(task);

        validateTask(request);

        Project project = task.getProject();

        Long projectId = project != null
                ? project.getId()
                : null;

        // Zabezpieczamy próbę przeniesienia
        // zadania do innego projektu.
        //
        // Dotychczas TaskFlow nie obsługiwał
        // takiej operacji, więc jej nie dodajemy.
        if (!request.projectId().equals(projectId)) {

            throw new IllegalArgumentException(
                    "Nie można zmienić projektu " +
                            "istniejącego zadania."
            );
        }

        // Dodatkowe potwierdzenie uprawnień
        // do projektu wskazanego w formularzu.
        requireProjectAccess(request.projectId());

        task.setTitle(request.title().trim());
        task.setDescription(request.description());
        task.setPriority(request.priority());
        task.setDeadline(request.deadline());

        // Zachowujemy sprawdzanie wykonawcy.
        AppUser assignee = resolveAssignee(
                projectId,
                request.assigneeId()
        );

        task.setAssignee(assignee);

        // Projekt i status pozostają bez zmian.
        return taskRepository.save(task);
    }

    // ========================================
    // ZMIANA STATUSU ZADANIA
    // ========================================

    @Transactional
    public Task updateTaskStatus(
            Long id,
            String status) {

        if (status == null ||
                !Set.of("todo", "progress", "done")
                        .contains(status)) {

            throw new IllegalArgumentException(
                    "Nieprawidłowy status zadania."
            );
        }

        Task task = taskRepository
                .findById(id)
                .orElse(null);

        if (task == null) {

            return null;
        }

        // Kontrola uprawnień również
        // bezpośrednio w warstwie usług.
        requireTaskAccess(task);

        task.setStatus(status);

        return taskRepository.save(task);
    }

    // ========================================
    // ZMIANA OSOBY ODPOWIEDZIALNEJ
    // ========================================

    @Transactional
    public Task updateTaskAssignee(
            Long id,
            Long assigneeId) {

        Task task = taskRepository
                .findById(id)
                .orElse(null);

        if (task == null) {

            return null;
        }

        // Kontrola członkostwa
        // w projekcie zadania.
        requireTaskAccess(task);

        Project project = task.getProject();

        Long projectId = project != null
                ? project.getId()
                : null;

        AppUser assignee = resolveAssignee(
                projectId,
                assigneeId
        );

        task.setAssignee(assignee);

        return taskRepository.save(task);
    }

    // ========================================
    // USUWANIE ZADANIA
    // ========================================

    @Transactional
    public boolean deleteTask(Long id) {

        Task task = taskRepository
                .findById(id)
                .orElse(null);

        if (task == null) {

            return false;
        }

        // Nie można usunąć zadania
        // należącego do cudzego projektu.
        requireTaskAccess(task);

        taskRepository.delete(task);

        return true;
    }
}
