
package com.taskflow.service;

import com.taskflow.model.AppUser;
import com.taskflow.model.Project;
import com.taskflow.model.ProjectMember;

import com.taskflow.repository.AppUserRepository;
import com.taskflow.repository.ProjectRepository;
import com.taskflow.repository.ProjectMemberRepository;
import com.taskflow.repository.TaskRepository;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.NoSuchElementException;
import java.util.Set;

@Service
public class ProjectMemberService {

    private final ProjectMemberRepository memberRepository;
    private final ProjectRepository projectRepository;
    private final AppUserRepository userRepository;
    private final TaskRepository taskRepository;

    public ProjectMemberService(
            ProjectMemberRepository memberRepository,
            ProjectRepository projectRepository,
            AppUserRepository userRepository,
            TaskRepository taskRepository) {

        this.memberRepository = memberRepository;
        this.projectRepository = projectRepository;
        this.userRepository = userRepository;
        this.taskRepository = taskRepository;
    }

    // ========================================
    // DANE CZŁONKA ZESPOŁU ZWRACANE DO API
    // ========================================

    public record MemberInfo(
            Long id,
            Long projectId,
            Long userId,
            String fullName,
            String email,
            String role
    ) {
    }

    private MemberInfo toMemberInfo(ProjectMember member) {

        AppUser user = member.getUser();

        return new MemberInfo(
                member.getId(),
                member.getProject().getId(),
                user.getId(),
                user.getFullName(),
                user.getEmail(),
                member.getRole()
        );
    }

    // ========================================
    // WALIDACJA ROLI
    // ========================================

    private String validateRole(String role) {

        if (role == null ||
                !Set.of("OWNER", "MEMBER").contains(role)) {

            throw new IllegalArgumentException(
                    "Rola musi mieć wartość OWNER lub MEMBER."
            );
        }

        return role;
    }

    // ========================================
    // LISTA CZŁONKÓW PROJEKTU
    // ========================================

    @Transactional(readOnly = true)
    public List<MemberInfo> getProjectMembers(Long projectId) {

        if (!projectRepository.existsById(projectId)) {

            throw new NoSuchElementException(
                    "Nie znaleziono projektu."
            );
        }

        return memberRepository.findByProject_Id(projectId)
                .stream()
                .map(this::toMemberInfo)
                .toList();
    }

    // ========================================
    // DODAWANIE CZŁONKA DO PROJEKTU
    // ========================================

    @Transactional
    public MemberInfo addMember(
            Long projectId,
            Long userId,
            String role) {

        if (userId == null) {

            throw new IllegalArgumentException(
                    "Wybierz użytkownika."
            );
        }

        String validRole = validateRole(role);

        Project project = projectRepository
                .findById(projectId)
                .orElseThrow(() ->
                        new NoSuchElementException(
                                "Nie znaleziono projektu."
                        )
                );

        AppUser user = userRepository
                .findById(userId)
                .orElseThrow(() ->
                        new NoSuchElementException(
                                "Nie znaleziono użytkownika."
                        )
                );

        if (memberRepository.existsByProject_IdAndUser_Id(
                projectId, userId)) {

            throw new IllegalStateException(
                    "Ten użytkownik należy już do projektu."
            );
        }

        ProjectMember member = new ProjectMember(
                project,
                user,
                validRole
        );

        ProjectMember savedMember =
                memberRepository.saveAndFlush(member);

        return toMemberInfo(savedMember);
    }

    // ========================================
    // ZMIANA ROLI CZŁONKA
    // ========================================

    @Transactional
    public MemberInfo updateMemberRole(
            Long projectId,
            Long userId,
            String role) {

        String validRole = validateRole(role);

        if (!projectRepository.existsById(projectId)) {

            throw new NoSuchElementException(
                    "Nie znaleziono projektu."
            );
        }

        ProjectMember member = memberRepository
                .findByProject_IdAndUser_Id(projectId, userId)
                .orElseThrow(() ->
                        new NoSuchElementException(
                                "Użytkownik nie należy do projektu."
                        )
                );

        member.setRole(validRole);

        return toMemberInfo(
                memberRepository.save(member)
        );
    }

    // ========================================
    // BEZPIECZNE USUWANIE CZŁONKA Z PROJEKTU
    // ========================================

    @Transactional
    public void removeMember(
            Long projectId,
            Long userId) {

        if (!projectRepository.existsById(projectId)) {

            throw new NoSuchElementException(
                    "Nie znaleziono projektu."
            );
        }

        ProjectMember member = memberRepository
                .findByProject_IdAndUser_Id(projectId, userId)
                .orElseThrow(() ->
                        new NoSuchElementException(
                                "Użytkownik nie należy do projektu."
                        )
                );

        // NOWE ZABEZPIECZENIE:
        // Użytkownik nie może opuścić projektu,
        // jeśli nadal odpowiada za jego zadania.
        boolean hasAssignedTasks =
                taskRepository.existsByProject_IdAndAssignee_Id(
                        projectId,
                        userId
                );

        if (hasAssignedTasks) {

            throw new IllegalStateException(
                    "Nie można usunąć członka z projektu, " +
                            "ponieważ ma przypisane zadania. " +
                            "Najpierw zmień ich wykonawcę " +
                            "lub usuń przypisanie."
            );
        }

        // Usuwamy tylko powiązanie z projektem.
        // Użytkownik zostaje w app_users.
        memberRepository.delete(member);
        memberRepository.flush();
    }
}
