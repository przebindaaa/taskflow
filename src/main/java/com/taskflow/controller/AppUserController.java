
package com.taskflow.controller;

import com.taskflow.model.AppUser;
import com.taskflow.service.AppUserService;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import org.springframework.dao.DataIntegrityViolationException;

import java.util.List;
import java.util.Optional;

@RestController
@RequestMapping("/api/users")
public class AppUserController {

    private final AppUserService appUserService;

    public AppUserController(
            AppUserService appUserService) {

        this.appUserService = appUserService;
    }

    // ========================================
    // LISTA UŻYTKOWNIKÓW
    // ========================================

    @GetMapping
    public List<AppUser> getAllUsers() {

        return appUserService.getAllUsers();
    }

    // ========================================
    // JEDEN UŻYTKOWNIK
    // ========================================

    @GetMapping("/{id}")
    public ResponseEntity<?> getUserById(
            @PathVariable Long id) {

        Optional<AppUser> user =
                appUserService.getUserById(id);

        if (user.isEmpty()) {

            return ResponseEntity
                    .status(HttpStatus.NOT_FOUND)
                    .body("Nie znaleziono użytkownika.");
        }

        return ResponseEntity.ok(user.get());
    }

    // ========================================
    // DODAWANIE UŻYTKOWNIKA
    // ========================================

    @PostMapping
    public ResponseEntity<?> addUser(
            @RequestBody AppUser user) {

        try {

            AppUser savedUser =
                    appUserService.addUser(user);

            return ResponseEntity
                    .status(HttpStatus.CREATED)
                    .body(savedUser);

        } catch (IllegalArgumentException exception) {

            return ResponseEntity.badRequest()
                    .body(exception.getMessage());

        } catch (IllegalStateException |
                 DataIntegrityViolationException exception) {

            return ResponseEntity
                    .status(HttpStatus.CONFLICT)
                    .body("Użytkownik z takim adresem e-mail już istnieje.");
        }
    }

    // ========================================
    // EDYTOWANIE UŻYTKOWNIKA
    // ========================================

    @PutMapping("/{id}")
    public ResponseEntity<?> updateUser(
            @PathVariable Long id,
            @RequestBody AppUser user) {

        try {

            AppUser updatedUser =
                    appUserService.updateUser(id, user);

            if (updatedUser == null) {

                return ResponseEntity
                        .status(HttpStatus.NOT_FOUND)
                        .body("Nie znaleziono użytkownika.");
            }

            return ResponseEntity.ok(updatedUser);

        } catch (IllegalArgumentException exception) {

            return ResponseEntity.badRequest()
                    .body(exception.getMessage());

        } catch (IllegalStateException |
                 DataIntegrityViolationException exception) {

            return ResponseEntity
                    .status(HttpStatus.CONFLICT)
                    .body("Ten adres e-mail jest już używany.");
        }
    }

    // ========================================
    // USUWANIE UŻYTKOWNIKA
    // ========================================

    @DeleteMapping("/{id}")
    public ResponseEntity<?> deleteUser(
            @PathVariable Long id) {

        try {

            boolean deleted = appUserService.deleteUser(id);

            if (!deleted) {

                return ResponseEntity
                        .status(HttpStatus.NOT_FOUND)
                        .body("Nie znaleziono użytkownika.");
            }

            return ResponseEntity.noContent().build();

        } catch (IllegalStateException exception) {

            return ResponseEntity
                    .status(HttpStatus.CONFLICT)
                    .body(exception.getMessage());

        } catch (DataIntegrityViolationException exception) {

            return ResponseEntity
                    .status(HttpStatus.CONFLICT)
                    .body(
                            "Nie można usunąć użytkownika, " +
                                    "ponieważ jest powiązany z innymi danymi."
                    );
        }
    }
}
