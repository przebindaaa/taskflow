
package com.taskflow.service;

import com.taskflow.model.AppUser;
import com.taskflow.model.LoginAccount;
import com.taskflow.model.Project;
import com.taskflow.model.ProjectMember;

import com.taskflow.repository.LoginAccountRepository;
import com.taskflow.repository.ProjectMemberRepository;

import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.NoSuchElementException;

@Service
public class ProjectAccessService {

    private final LoginAccountRepository accountRepository;
    private final ProjectMemberRepository memberRepository;

    public ProjectAccessService(
            LoginAccountRepository accountRepository,
            ProjectMemberRepository memberRepository) {

        this.accountRepository = accountRepository;
        this.memberRepository = memberRepository;
    }

    // ========================================
    // DANE DO ODPOWIEDZI API
    // ========================================

    public record CurrentUserInfo(
            Long id,
            String fullName,
            String email
    ) {
    }

    public record MyProjectInfo(
            Long projectId,
            String projectName,
            String role
    ) {
    }

    // ========================================
    // POBIERANIE ZALOGOWANEGO UŻYTKOWNIKA
    // ========================================

    private AppUser findAuthenticatedUser(String email) {

        if (email == null || email.isBlank()) {

            throw new AccessDeniedException(
                    "Użytkownik nie jest zalogowany."
            );
        }

        LoginAccount account = accountRepository
                .findByUser_EmailIgnoreCase(email.trim())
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
    // INFORMACJE O ZALOGOWANYM UŻYTKOWNIKU
    // ========================================

    @Transactional(readOnly = true)
    public CurrentUserInfo getCurrentUser(String email) {

        AppUser user = findAuthenticatedUser(email);

        return new CurrentUserInfo(
                user.getId(),
                user.getFullName(),
                user.getEmail()
        );
    }

    // ========================================
    // PROJEKTY ZALOGOWANEGO UŻYTKOWNIKA
    // ========================================

    @Transactional(readOnly = true)
    public List<MyProjectInfo> getMyProjects(String email) {

        AppUser user = findAuthenticatedUser(email);

        return memberRepository.findByUser_Id(user.getId())
                .stream()
                .map(member -> {

                    Project project = member.getProject();

                    return new MyProjectInfo(
                            project.getId(),
                            project.getName(),
                            member.getRole()
                    );
                })
                .toList();
    }

    // ========================================
    // SPRAWDZANIE CZŁONKOSTWA W PROJEKCIE
    // ========================================

    @Transactional(readOnly = true)
    public boolean isProjectMember(
            String email,
            Long projectId) {

        if (projectId == null) {
            return false;
        }

        AppUser user = findAuthenticatedUser(email);

        return memberRepository
                .existsByProject_IdAndUser_Id(
                        projectId,
                        user.getId()
                );
    }

    // ========================================
    // SPRAWDZANIE ROLI KIEROWNIKA
    // ========================================

    @Transactional(readOnly = true)
    public boolean isProjectOwner(
            String email,
            Long projectId) {

        if (projectId == null) {
            return false;
        }

        AppUser user = findAuthenticatedUser(email);

        return memberRepository
                .findByProject_IdAndUser_Id(
                        projectId,
                        user.getId()
                )
                .map(ProjectMember::getRole)
                .filter("OWNER"::equals)
                .isPresent();
    }

    // ========================================
    // WYMAGANIE CZŁONKOSTWA
    // ========================================

    @Transactional(readOnly = true)
    public void requireProjectMember(
            String email,
            Long projectId) {

        if (!isProjectMember(email, projectId)) {

            throw new AccessDeniedException(
                    "Nie masz dostępu do tego projektu."
            );
        }
    }

    // ========================================
    // WYMAGANIE ROLI KIEROWNIKA
    // ========================================

    @Transactional(readOnly = true)
    public void requireProjectOwner(
            String email,
            Long projectId) {

        if (!isProjectOwner(email, projectId)) {

            throw new AccessDeniedException(
                    "Tylko kierownik może wykonać tę operację."
            );
        }
    }
}
