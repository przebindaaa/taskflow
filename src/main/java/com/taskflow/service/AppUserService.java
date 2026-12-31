
package com.taskflow.service;

import com.taskflow.model.AppUser;

import com.taskflow.repository.AppUserRepository;
import com.taskflow.repository.ProjectMemberRepository;
import com.taskflow.repository.TaskRepository;
import com.taskflow.repository.LoginAccountRepository;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.regex.Pattern;

@Service
public class AppUserService {

    private final AppUserRepository appUserRepository;
    private final ProjectMemberRepository projectMemberRepository;
    private final TaskRepository taskRepository;
    private final LoginAccountRepository loginAccountRepository;

    private static final Pattern EMAIL_PATTERN =
            Pattern.compile(
                    "^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$"
            );

    public AppUserService(
            AppUserRepository appUserRepository,
            ProjectMemberRepository projectMemberRepository,
            TaskRepository taskRepository,
            LoginAccountRepository loginAccountRepository) {

        this.appUserRepository = appUserRepository;
        this.projectMemberRepository = projectMemberRepository;
        this.taskRepository = taskRepository;
        this.loginAccountRepository = loginAccountRepository;
    }

    // ========================================
    // POBIERANIE UŻYTKOWNIKÓW
    // ========================================

    public List<AppUser> getAllUsers() {

        return appUserRepository.findAll();
    }

    public Optional<AppUser> getUserById(Long id) {

        return appUserRepository.findById(id);
    }

    // ========================================
    // DODAWANIE UŻYTKOWNIKA
    // ========================================

    public AppUser addUser(AppUser user) {

        validateUser(user);

        String normalizedEmail =
                normalizeEmail(user.getEmail());

        if (appUserRepository.existsByEmail(normalizedEmail)) {

            throw new IllegalStateException(
                    "Użytkownik z takim adresem e-mail już istnieje."
            );
        }

        user.setId(null);
        user.setFullName(user.getFullName().trim());
        user.setEmail(normalizedEmail);

        return appUserRepository.save(user);
    }

    // ========================================
    // EDYTOWANIE UŻYTKOWNIKA
    // ========================================

    public AppUser updateUser(
            Long id,
            AppUser updatedUser) {

        AppUser existingUser = appUserRepository
                .findById(id)
                .orElse(null);

        if (existingUser == null) {
            return null;
        }

        validateUser(updatedUser);

        String normalizedEmail =
                normalizeEmail(updatedUser.getEmail());

        Optional<AppUser> userWithEmail =
                appUserRepository.findByEmail(normalizedEmail);

        if (userWithEmail.isPresent() &&
                !userWithEmail.get().getId().equals(id)) {

            throw new IllegalStateException(
                    "Ten adres e-mail jest już używany."
            );
        }

        existingUser.setFullName(
                updatedUser.getFullName().trim()
        );

        existingUser.setEmail(normalizedEmail);

        return appUserRepository.save(existingUser);
    }

    // ========================================
    // BEZPIECZNE USUWANIE UŻYTKOWNIKA
    // ========================================

    @Transactional
    public boolean deleteUser(Long id) {

        AppUser user = appUserRepository
                .findById(id)
                .orElse(null);

        if (user == null) {
            return false;
        }

        // Użytkownik mający konto logowania
        // nie może zostać przypadkowo usunięty.
        if (loginAccountRepository.existsByUser_Id(id)) {

            throw new IllegalStateException(
                    "Nie można usunąć użytkownika, " +
                            "ponieważ posiada konto logowania."
            );
        }

        // Użytkownik z przypisanymi zadaniami
        // nie może zostać usunięty.
        if (taskRepository.existsByAssignee_Id(id)) {

            throw new IllegalStateException(
                    "Nie można usunąć użytkownika, " +
                            "ponieważ ma przypisane zadania. " +
                            "Najpierw zmień ich wykonawcę " +
                            "lub usuń przypisanie."
            );
        }

        // Użytkownik będący członkiem projektu
        // nie może zostać usunięty.
        if (projectMemberRepository.existsByUser_Id(id)) {

            throw new IllegalStateException(
                    "Nie można usunąć użytkownika, " +
                            "ponieważ należy do zespołu projektowego. " +
                            "Najpierw usuń go z projektów."
            );
        }

        appUserRepository.delete(user);
        appUserRepository.flush();

        return true;
    }

    // ========================================
    // NORMALIZACJA ADRESU E-MAIL
    // ========================================

    private String normalizeEmail(String email) {

        return email.trim().toLowerCase(Locale.ROOT);
    }

    // ========================================
    // WALIDACJA UŻYTKOWNIKA
    // ========================================

    private void validateUser(AppUser user) {

        if (user == null ||
                user.getFullName() == null ||
                user.getFullName().isBlank() ||
                user.getFullName().trim().length() > 100) {

            throw new IllegalArgumentException(
                    "Imię i nazwisko jest wymagane " +
                            "i może mieć maksymalnie 100 znaków."
            );
        }

        if (user.getEmail() == null ||
                user.getEmail().isBlank() ||
                user.getEmail().trim().length() > 150 ||
                !EMAIL_PATTERN.matcher(
                        user.getEmail().trim()
                ).matches()) {

            throw new IllegalArgumentException(
                    "Podaj poprawny adres e-mail."
            );
        }
    }
}
