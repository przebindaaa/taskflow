
package com.taskflow.repository;

import com.taskflow.model.ProjectMember;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface ProjectMemberRepository
        extends JpaRepository<ProjectMember, Long> {

    // Członkowie wybranego projektu
    List<ProjectMember> findByProject_Id(Long projectId);

    // Projekty przypisane użytkownikowi
    List<ProjectMember> findByUser_Id(Long userId);

    // Konkretne przypisanie użytkownika do projektu
    Optional<ProjectMember> findByProject_IdAndUser_Id(
            Long projectId,
            Long userId
    );

    // Czy użytkownik należy już do projektu?
    boolean existsByProject_IdAndUser_Id(
            Long projectId,
            Long userId
    );

    // Zabezpieczenia usuwania projektów i użytkowników
    boolean existsByProject_Id(Long projectId);

    boolean existsByUser_Id(Long userId);
}
