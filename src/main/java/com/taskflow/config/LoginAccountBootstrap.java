
package com.taskflow.config;

import com.taskflow.service.LoginAccountService;

import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;

@Component
public class LoginAccountBootstrap implements ApplicationRunner {

    private final LoginAccountService loginAccountService;

    public LoginAccountBootstrap(
            LoginAccountService loginAccountService) {

        this.loginAccountService = loginAccountService;
    }

    // ========================================
    // TWORZENIE PIERWSZEGO KONTA
    // ========================================

    @Override
    public void run(ApplicationArguments args) {

        final var userIdText =
                System.getenv("TASKFLOW_BOOTSTRAP_USER_ID");

        String password =
                System.getenv("TASKFLOW_BOOTSTRAP_PASSWORD");

        boolean hasUserId =
                userIdText != null && !userIdText.isBlank();

        boolean hasPassword =
                password != null && !password.isBlank();

        // Normalne uruchomienie aplikacji:
        // nie tworzymy żadnych kont.
        if (!hasUserId && !hasPassword) {
            return;
        }

        // Obie wartości muszą być podane razem.
        if (!hasUserId || !hasPassword) {

            throw new IllegalStateException(
                    "Aby utworzyć konto, ustaw jednocześnie " +
                            "TASKFLOW_BOOTSTRAP_USER_ID oraz " +
                            "TASKFLOW_BOOTSTRAP_PASSWORD."
            );
        }

        Long userId;

        try {
            userId = Long.parseLong(userIdText.trim());

        } catch (NumberFormatException exception) {

            throw new IllegalStateException(
                    "TASKFLOW_BOOTSTRAP_USER_ID " +
                            "musi być liczbą.",
                    exception
            );
        }

        if (userId <= 0) {

            throw new IllegalStateException(
                    "Identyfikator użytkownika musi być dodatni."
            );
        }

        // Nie nadpisujemy istniejących kont.
        if (loginAccountService.hasAccount(userId)) {

            throw new IllegalStateException(
                    "Użytkownik ma już konto logowania. " +
                            "Usuń zmienne bootstrap i uruchom " +
                            "aplikację ponownie."
            );
        }

        // Hasło jest haszowane przez serwis.
        // Nigdy nie wypisujemy go w konsoli.
        loginAccountService.createAccount(
                userId,
                password
        );

        System.out.println(
                "TaskFlow: utworzono konto logowania " +
                        "dla użytkownika o ID " + userId + "."
        );

        System.out.println(
                "TaskFlow: usuń zmienne TASKFLOW_BOOTSTRAP_* " +
                        "przed kolejnym uruchomieniem."
        );
    }
}
