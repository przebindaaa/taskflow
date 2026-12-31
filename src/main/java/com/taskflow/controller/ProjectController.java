
package com.taskflow.controller;

import com.taskflow.model.Project;
import com.taskflow.service.ProjectService;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/projects")
public class ProjectController {

    private final ProjectService projectService;

    public ProjectController(ProjectService projectService) {
        this.projectService = projectService;
    }

    // Pobieranie wszystkich projektów
    @GetMapping
    public List<Project> getAllProjects() {
        return projectService.getAllProjects();
    }

    // Dodawanie nowego projektu
    @PostMapping
    public ResponseEntity<?> addProject(
            @RequestBody Project project) {

        try {
            Project savedProject =
                    projectService.addProject(project);

            return ResponseEntity
                    .status(HttpStatus.CREATED)
                    .body(savedProject);

        } catch (IllegalArgumentException exception) {
            return ResponseEntity.badRequest()
                    .body(exception.getMessage());
        }
    }

    // Edytowanie istniejącego projektu
    @PutMapping("/{id}")
    public ResponseEntity<?> updateProject(
            @PathVariable Long id,
            @RequestBody Project project) {

        try {
            Project updatedProject =
                    projectService.updateProject(id, project);

            if (updatedProject == null) {
                return ResponseEntity.notFound().build();
            }

            return ResponseEntity.ok(updatedProject);

        } catch (IllegalArgumentException exception) {
            return ResponseEntity.badRequest()
                    .body(exception.getMessage());
        }
    }

    // Usuwanie projektu

    // Bezpieczne usuwanie projektu przez REST API
    @DeleteMapping("/{id}")
    public ResponseEntity<?> deleteProject(
            @PathVariable Long id) {

        try {
            boolean deleted = projectService.deleteProject(id);

            if (!deleted) {
                return ResponseEntity
                        .status(HttpStatus.NOT_FOUND)
                        .body("Nie znaleziono projektu");
            }

            return ResponseEntity.noContent().build();

        } catch (IllegalStateException exception) {

            return ResponseEntity
                    .status(HttpStatus.CONFLICT)
                    .body(exception.getMessage());
        }
    }

}
