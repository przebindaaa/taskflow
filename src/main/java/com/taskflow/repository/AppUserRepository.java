
package com.taskflow.repository;

import com.taskflow.model.AppUser;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface AppUserRepository
        extends JpaRepository<AppUser, Long> {

    // Wyszukiwanie użytkownika po adresie e-mail
    Optional<AppUser> findByEmail(String email);

    // Sprawdzenie, czy adres e-mail już istnieje
    boolean existsByEmail(String email);
}
