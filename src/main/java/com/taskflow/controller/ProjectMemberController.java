
package com.taskflow.controller;

import com.taskflow.service.ProjectMemberService;
import com.taskflow.service.ProjectMemberService.MemberInfo;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.NoSuchElementException;

@RestController
@RequestMapping("/api/projects/{projectId}/members")
public class ProjectMemberController {

    private final ProjectMemberService memberService;

    public ProjectMemberController(
            ProjectMemberService memberService) {

        this.memberService = memberService;
    }

    // ========================================
    // DANE ŻĄDANIA
    // ========================================

    public record AddMemberRequest(
            Long userId,
            String role
    ) {
    }

    public record UpdateRoleRequest(
            String role
    ) {
    }

    // ========================================
    // LISTA CZŁONKÓW PROJEKTU
    // ========================================

    @GetMapping
    public ResponseEntity<?> getMembers(
            @PathVariable Long projectId) {

        try {

            List<MemberInfo> members =
                    memberService.getProjectMembers(projectId);

            return ResponseEntity.ok(members);

        } catch (NoSuchElementException exception) {

            return ResponseEntity
                    .status(HttpStatus.NOT_FOUND)
                    .body(exception.getMessage());
        }
    }

    // ========================================
    // DODAWANIE CZŁONKA
    // ========================================

    @PostMapping
    public ResponseEntity<?> addMember(
            @PathVariable Long projectId,
            @RequestBody AddMemberRequest request) {

        try {

            MemberInfo member = memberService.addMember(
                    projectId,
                    request.userId(),
                    request.role()
            );

            return ResponseEntity
                    .status(HttpStatus.CREATED)
                    .body(member);

        } catch (IllegalArgumentException exception) {

            return ResponseEntity
                    .badRequest()
                    .body(exception.getMessage());

        } catch (NoSuchElementException exception) {

            return ResponseEntity
                    .status(HttpStatus.NOT_FOUND)
                    .body(exception.getMessage());

        } catch (IllegalStateException |
                 DataIntegrityViolationException exception) {

            return ResponseEntity
                    .status(HttpStatus.CONFLICT)
                    .body(
                            "Użytkownik jest już przypisany do projektu."
                    );
        }
    }

    // ========================================
    // ZMIANA ROLI
    // ========================================

    @PutMapping("/{userId}/role")
    public ResponseEntity<?> updateRole(
            @PathVariable Long projectId,
            @PathVariable Long userId,
            @RequestBody UpdateRoleRequest request) {

        try {

            MemberInfo member = memberService.updateMemberRole(
                    projectId,
                    userId,
                    request.role()
            );

            return ResponseEntity.ok(member);

        } catch (IllegalArgumentException exception) {

            return ResponseEntity
                    .badRequest()
                    .body(exception.getMessage());

        } catch (NoSuchElementException exception) {

            return ResponseEntity
                    .status(HttpStatus.NOT_FOUND)
                    .body(exception.getMessage());
        }
    }

    // ========================================
    // BEZPIECZNE USUWANIE CZŁONKA
    // ========================================

    @DeleteMapping("/{userId}")
    public ResponseEntity<?> removeMember(
            @PathVariable Long projectId,
            @PathVariable Long userId) {

        try {

            memberService.removeMember(projectId, userId);

            return ResponseEntity
                    .noContent()
                    .build();

        } catch (NoSuchElementException exception) {

            return ResponseEntity
                    .status(HttpStatus.NOT_FOUND)
                    .body(exception.getMessage());

        } catch (IllegalStateException exception) {

            return ResponseEntity
                    .status(HttpStatus.CONFLICT)
                    .body(exception.getMessage());

        } catch (DataIntegrityViolationException exception) {

            return ResponseEntity
                    .status(HttpStatus.CONFLICT)
                    .body(
                            "Nie można usunąć członka projektu " +
                                    "z powodu powiązanych danych."
                    );
        }
    }
}
