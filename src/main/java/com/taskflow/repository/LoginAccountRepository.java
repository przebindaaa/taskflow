
package com.taskflow.repository;

import com.taskflow.model.LoginAccount;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface LoginAccountRepository
        extends JpaRepository<LoginAccount, Long> {

    // Wyszukiwanie konta po adresie e-mail
    Optional<LoginAccount> findByUser_EmailIgnoreCase(
            String email
    );

    // Wyszukiwanie konta po identyfikatorze użytkownika
    Optional<LoginAccount> findByUser_Id(
            Long userId
    );

    // Czy użytkownik ma już konto logowania?
    boolean existsByUser_Id(
            Long userId
    );
}
