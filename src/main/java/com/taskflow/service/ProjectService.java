
package com.taskflow.service;

import com.taskflow.model.AppUser;
import com.taskflow.model.LoginAccount;
import com.taskflow.model.Project;
import com.taskflow.model.ProjectMember;

import com.taskflow.repository.LoginAccountRepository;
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
public class ProjectService {

    private final ProjectRepository projectRepository;
    private final TaskRepository taskRepository;
    private final ProjectMemberRepository projectMemberRepository;
    private final LoginAccountRepository loginAccountRepository;
    private final ProjectAccessService projectAccessService;

    public ProjectService(
            ProjectRepository projectRepository,
            TaskRepository taskRepository,
            ProjectMemberRepository projectMemberRepository,
            LoginAccountRepository loginAccountRepository,
            ProjectAccessService projectAccessService) {

        this.projectRepository = projectRepository;
        this.taskRepository = taskRepository;
        this.projectMemberRepository = projectMemberRepository;
        this.loginAccountRepository = loginAccountRepository;
        this.projectAccessService = projectAccessService;
    }

    // ========================================
    // POBIERANIE TYLKO MOICH PROJEKTOW
    // ========================================

    @Transactional(readOnly = true)
    public List<Project> getAllProjects() {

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

        return projectRepository.findAll()
                .stream()
                .filter(project ->
                        allowedProjectIds.contains(
                                project.getId()
                        )
                )
                .toList();
    }

    // ========================================
    // ZALOGOWANY UZYTKOWNIK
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

    private AppUser getAuthenticatedUser() {

        String email = getAuthenticatedEmail();

        LoginAccount account = loginAccountRepository
                .findByUser_EmailIgnoreCase(email)
                .orElseThrow(() ->
                        new AccessDeniedException(
                                "Nie znaleziono konta logowania."
                        )
                );

        if (!account.isEnabled()) {

            throw new AccessDeniedException(
                    "Konto użytkownika jest wyłączone."
            );
        }

        return account.getUser();
    }

    // ========================================
    // TWORZENIE PROJEKTU
    // ========================================

    @Transactional
    public Project addProject(Project project) {

        validateProject(project);

        AppUser currentUser = getAuthenticatedUser();

        // Zapobiegamy nadpisaniu
        // istniejącego projektu.

        project.setId(null);

        project.setName(
                project.getName().trim()
        );

        Project savedProject =
                projectRepository.saveAndFlush(project);

        // Tworca automatycznie
        // otrzymuje role OWNER.

        ProjectMember owner = new ProjectMember(
                savedProject,
                currentUser,
                "OWNER"
        );

        projectMemberRepository.saveAndFlush(owner);

        return savedProject;
    }

    // ========================================
    // EDYCJA PROJEKTU - TYLKO OWNER
    // ========================================

    @Transactional
    public Project updateProject(
            Long id,
            Project updatedProject) {

        Project project = projectRepository
                .findById(id)
                .orElse(null);

        if (project == null) {
            return null;
        }

        projectAccessService.requireProjectOwner(
                getAuthenticatedEmail(),
                id
        );

        validateProject(updatedProject);

        project.setName(
                updatedProject.getName().trim()
        );

        project.setDescription(
                updatedProject.getDescription()
        );

        return projectRepository.save(project);
    }

    // ========================================
    // USUWANIE PROJEKTU - TYLKO OWNER
    // ETAP 55C
    // ========================================

    @Transactional
    public boolean deleteProject(Long id) {

        // 1. Sprawdzamy istnienie projektu.

        Project project = projectRepository
                .findById(id)
                .orElse(null);

        if (project == null) {
            return false;
        }

        // 2. Tylko OWNER moze usunac projekt.

        projectAccessService.requireProjectOwner(
                getAuthenticatedEmail(),
                id
        );

        // 3. Nie usuwamy projektow z zadaniami.
        //
        // Zapobiega to przypadkowej utracie
        // danych i powiazan.

        if (taskRepository.existsByProject_Id(id)) {

            throw new IllegalStateException(
                    "Nie można usunąć projektu, " +
                            "ponieważ zawiera zadania."
            );
        }

        // 4. Pobieramy czlonkostwa projektu.
        //
        // Czlonkostwo OWNER nie powinno
        // blokowac usuniecia pustego projektu.

        List<ProjectMember> members =
                projectMemberRepository
                        .findByProject_Id(id);

        // 5. Usuwamy same czlonkostwa.
        //
        // Nie usuwamy AppUser
        // ani LoginAccount.

        if (!members.isEmpty()) {

            projectMemberRepository.deleteAll(members);

            // Wykonujemy operacje DELETE
            // przed usunieciem projektu.

            projectMemberRepository.flush();
        }

        // 6. Usuwamy projekt.

        projectRepository.delete(project);

        projectRepository.flush();

        // Wszystkie operacje sa objete
        // jedna transakcja.
        //
        // Przy wyjatku transakcja
        // powinna zostac wycofana.

        return true;
    }

    // ========================================
    // WALIDACJA PROJEKTU
    // ========================================

    private void validateProject(Project project) {

        if (project == null ||
                project.getName() == null ||
                project.getName().isBlank() ||
                project.getName().trim().length() > 100) {

            throw new IllegalArgumentException(
                    "Nazwa projektu jest wymagana " +
                            "i może mieć maksymalnie 100 znaków."
            );
        }
    }
}
