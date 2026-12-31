
package com.taskflow.service;

import com.taskflow.model.AppUser;
import com.taskflow.model.LoginAccount;
import com.taskflow.repository.LoginAccountRepository;

import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class TaskFlowUserDetailsService
        implements UserDetailsService {

    private final LoginAccountRepository accountRepository;

    public TaskFlowUserDetailsService(
            LoginAccountRepository accountRepository) {

        this.accountRepository = accountRepository;
    }

    // ========================================
    // WYSZUKIWANIE KONTA PODCZAS LOGOWANIA
    // ========================================

    @Override
    @Transactional(readOnly = true)
    public UserDetails loadUserByUsername(String email)
            throws UsernameNotFoundException {

        if (email == null || email.isBlank()) {

            throw new UsernameNotFoundException(
                    "Nieprawidłowe dane logowania."
            );
        }

        LoginAccount account = accountRepository
                .findByUser_EmailIgnoreCase(email.trim())
                .orElseThrow(() ->
                        new UsernameNotFoundException(
                                "Nieprawidłowe dane logowania."
                        )
                );

        AppUser appUser = account.getUser();

        // Spring Security będzie porównywać
        // hasło z hashem BCrypt zapisanym w bazie.
        return User.withUsername(appUser.getEmail())
                .password(account.getPasswordHash())
                .disabled(!account.isEnabled())
                .roles("USER")
                .build();
    }
}
