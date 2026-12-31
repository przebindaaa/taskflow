
package com.taskflow.repository;

import com.taskflow.model.Task;

import org.springframework.data.jpa.repository.JpaRepository;

public interface TaskRepository
        extends JpaRepository<Task, Long> {

    // Czy projekt zawiera zadania?
    boolean existsByProject_Id(Long projectId);

    // Czy użytkownik ma jakiekolwiek przypisane zadania?
    boolean existsByAssignee_Id(Long userId);

    // Czy użytkownik ma zadania w konkretnym projekcie?
    boolean existsByProject_IdAndAssignee_Id(
            Long projectId,
            Long userId
    );
}
