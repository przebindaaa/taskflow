
package com.taskflow.service;

import com.taskflow.model.AppUser;
import com.taskflow.model.LoginAccount;

import com.taskflow.repository.AppUserRepository;
import com.taskflow.repository.LoginAccountRepository;

import org.junit.jupiter.api.Test;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
@Transactional
class LoginAccountServiceTest {

    @Autowired
    private LoginAccountService loginAccountService;

    @Autowired
    private AppUserRepository userRepository;

    @Autowired
    private LoginAccountRepository accountRepository;

    @Test
    void shouldCreateAccountWithHashedPassword() {

        // Tworzymy testowego użytkownika
        // z unikalnym adresem e-mail.
        String email = "test-" +
                UUID.randomUUID() +
                "@example.com";

        AppUser user = new AppUser(
                "Testowy Użytkownik",
                email
        );

        user = userRepository.saveAndFlush(user);

        String password = "TestoweHaslo123!";

        // Tworzymy konto logowania
        loginAccountService.createAccount(
                user.getId(),
                password
        );

        // Sprawdzamy zapis konta
        LoginAccount account = accountRepository
                .findByUser_Id(user.getId())
                .orElseThrow();

        assertNotNull(account.getId());

        // Hasło w bazie nie może być jawnym tekstem.
        assertNotEquals(
                password,
                account.getPasswordHash()
        );

        // Poprawne hasło działa
        assertTrue(
                loginAccountService.verifyCredentials(
                        email,
                        password
                )
        );

        // Niepoprawne hasło nie działa
        assertFalse(
                loginAccountService.verifyCredentials(
                        email,
                        "NiepoprawneHaslo123!"
                )
        );

        // Konto istnieje
        assertTrue(
                loginAccountService.hasAccount(
                        user.getId()
                )
        );
    }

    @Test
    void shouldRejectDuplicateLoginAccount() {

        String email = "test-" +
                UUID.randomUUID() +
                "@example.com";

        AppUser user = userRepository.saveAndFlush(
                new AppUser(
                        "Drugi Użytkownik",
                        email
                )
        );

        loginAccountService.createAccount(
                user.getId(),
                "PoprawneHaslo123!"
        );

        assertThrows(
                IllegalStateException.class,
                () -> loginAccountService.createAccount(
                        user.getId(),
                        "DrugieHaslo123!"
                )
        );
    }

    @Test
    void shouldRejectShortPassword() {

        String email = "test-" +
                UUID.randomUUID() +
                "@example.com";

        AppUser user = userRepository.saveAndFlush(
                new AppUser(
                        "Trzeci Użytkownik",
                        email
                )
        );

        assertThrows(
                IllegalArgumentException.class,
                () -> loginAccountService.createAccount(
                        user.getId(),
                        "123"
                )
        );
    }
}
