
package com.taskflow.service;

import com.taskflow.model.AppUser;
import com.taskflow.model.LoginAccount;

import com.taskflow.repository.AppUserRepository;
import com.taskflow.repository.LoginAccountRepository;

import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.util.Locale;
import java.util.NoSuchElementException;

@Service
public class LoginAccountService {

    private final LoginAccountRepository accountRepository;
    private final AppUserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    public LoginAccountService(
            LoginAccountRepository accountRepository,
            AppUserRepository userRepository,
            PasswordEncoder passwordEncoder) {

        this.accountRepository = accountRepository;
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
    }

    // ========================================
    // SPRAWDZANIE HASŁA
    // ========================================

    private void validatePassword(String password) {

        if (password == null ||
                password.length() < 12 ||
                password.isBlank()) {

            throw new IllegalArgumentException(
                    "Hasło musi mieć co najmniej 12 znaków."
            );
        }

        // BCrypt przetwarza maksymalnie 72 bajty.
        // Kontrolujemy długość, aby nie ucinać hasła.
        int passwordBytes =
                password.getBytes(StandardCharsets.UTF_8).length;

        if (passwordBytes > 72) {

            throw new IllegalArgumentException(
                    "Hasło może mieć maksymalnie " +
                            "72 bajty w kodowaniu UTF-8."
            );
        }
    }

    // ========================================
    // TWORZENIE KONTA LOGOWANIA
    // ========================================

    @Transactional
    public void createAccount(
            Long userId,
            String password) {

        if (userId == null) {
            throw new IllegalArgumentException(
                    "Nie podano identyfikatora użytkownika."
            );
        }

        validatePassword(password);

        AppUser user = userRepository
                .findById(userId)
                .orElseThrow(() ->
                        new NoSuchElementException(
                                "Nie znaleziono użytkownika."
                        )
                );

        if (accountRepository.existsByUser_Id(userId)) {

            throw new IllegalStateException(
                    "Ten użytkownik ma już konto logowania."
            );
        }

        // Nigdy nie zapisujemy jawnego hasła.
        String passwordHash =
                passwordEncoder.encode(password);

        LoginAccount account = new LoginAccount(
                user,
                passwordHash
        );

        accountRepository.saveAndFlush(account);
    }

    // ========================================
    // SPRAWDZANIE DANYCH LOGOWANIA
    // ========================================

    @Transactional(readOnly = true)
    public boolean verifyCredentials(
            String email,
            String password) {

        if (email == null ||
                email.isBlank() ||
                password == null) {

            return false;
        }

        String normalizedEmail =
                email.trim().toLowerCase(Locale.ROOT);

        return accountRepository
                .findByUser_EmailIgnoreCase(normalizedEmail)
                .filter(LoginAccount::isEnabled)
                .map(account ->
                        passwordEncoder.matches(
                                password,
                                account.getPasswordHash()
                        )
                )
                .orElse(false);
    }

    // ========================================
    // SPRAWDZANIE, CZY KONTO ISTNIEJE
    // ========================================

    @Transactional(readOnly = true)
    public boolean hasAccount(Long userId) {

        return userId != null &&
                accountRepository.existsByUser_Id(userId);
    }
}
