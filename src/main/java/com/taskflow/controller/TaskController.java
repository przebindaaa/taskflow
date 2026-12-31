
package com.taskflow.controller;

import com.taskflow.dto.TaskRequest;
import com.taskflow.model.Task;
import com.taskflow.service.TaskService;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/tasks")
public class TaskController {

    private final TaskService taskService;

    public TaskController(TaskService taskService) {
        this.taskService = taskService;
    }

    // ========================================
    // POBIERANIE WSZYSTKICH ZADAŃ
    // ========================================

    @GetMapping
    public List<Task> getAllTasks() {
        return taskService.getAllTasks();
    }

    // ========================================
    // DODAWANIE ZADANIA
    // ========================================

    @PostMapping
    public ResponseEntity<?> addTask(
            @RequestBody TaskRequest request) {

        try {
            Task savedTask =
                    taskService.addTaskToProject(request);

            return ResponseEntity
                    .status(HttpStatus.CREATED)
                    .body(savedTask);

        } catch (IllegalArgumentException exception) {

            return ResponseEntity
                    .badRequest()
                    .body(exception.getMessage());
        }
    }

    // ========================================
    // EDYTOWANIE ZADANIA
    // ========================================

    @PutMapping("/{id}")
    public ResponseEntity<?> updateTask(
            @PathVariable Long id,
            @RequestBody TaskRequest request) {

        try {
            Task updatedTask =
                    taskService.updateTask(id, request);

            if (updatedTask == null) {
                return ResponseEntity
                        .status(HttpStatus.NOT_FOUND)
                        .body("Nie znaleziono zadania.");
            }

            return ResponseEntity.ok(updatedTask);

        } catch (IllegalArgumentException exception) {

            return ResponseEntity
                    .badRequest()
                    .body(exception.getMessage());
        }
    }

    // ========================================
    // ZMIANA STATUSU ZADANIA
    // ========================================

    @PatchMapping("/{id}/status")
    public ResponseEntity<?> updateStatus(
            @PathVariable Long id,
            @RequestBody Map<String, String> request) {

        try {
            String status = request.get("status");

            Task task =
                    taskService.updateTaskStatus(id, status);

            if (task == null) {
                return ResponseEntity
                        .status(HttpStatus.NOT_FOUND)
                        .body("Nie znaleziono zadania.");
            }

            return ResponseEntity.ok(task);

        } catch (IllegalArgumentException exception) {

            return ResponseEntity
                    .badRequest()
                    .body(exception.getMessage());
        }
    }

    // ========================================
    // ZMIANA OSOBY ODPOWIEDZIALNEJ
    // ========================================

    @PatchMapping("/{id}/assignee")
    public ResponseEntity<?> updateAssignee(
            @PathVariable Long id,
            @RequestBody Map<String, Long> request) {

        try {
            if (!request.containsKey("assigneeId")) {
                return ResponseEntity.badRequest()
                        .body("Nie podano pola assigneeId.");
            }

            Long assigneeId = request.get("assigneeId");

            Task task = taskService.updateTaskAssignee(
                    id,
                    assigneeId
            );

            if (task == null) {
                return ResponseEntity
                        .status(HttpStatus.NOT_FOUND)
                        .body("Nie znaleziono zadania.");
            }

            return ResponseEntity.ok(task);

        } catch (IllegalArgumentException exception) {

            return ResponseEntity
                    .badRequest()
                    .body(exception.getMessage());
        }
    }

    // ========================================
    // USUWANIE ZADANIA
    // ========================================

    @DeleteMapping("/{id}")
    public ResponseEntity<?> deleteTask(
            @PathVariable Long id) {

        boolean deleted = taskService.deleteTask(id);

        if (!deleted) {
            return ResponseEntity
                    .status(HttpStatus.NOT_FOUND)
                    .body("Nie znaleziono zadania.");
        }

        return ResponseEntity.noContent().build();
    }
}
