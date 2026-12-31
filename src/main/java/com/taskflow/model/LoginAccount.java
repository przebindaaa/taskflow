
package com.taskflow.model;

import com.fasterxml.jackson.annotation.JsonIgnore;

import jakarta.persistence.*;

@Entity
@Table(
        name = "login_accounts",
        uniqueConstraints = {
                @UniqueConstraint(
                        columnNames = "user_id"
                )
        }
)
public class LoginAccount {

    // ========================================
    // IDENTYFIKATOR KONTA
    // ========================================

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    // ========================================
    // POWIĄZANIE Z UŻYTKOWNIKIEM
    // ========================================

    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(
            name = "user_id",
            nullable = false,
            unique = true
    )
    @JsonIgnore
    private AppUser user;

    // ========================================
    // HASH HASŁA
    // ========================================

    @Column(
            name = "password_hash",
            nullable = false,
            length = 100
    )
    @JsonIgnore
    private String passwordHash;

    // ========================================
    // STATUS KONTA
    // ========================================

    @Column(nullable = false)
    private boolean enabled = true;

    // ========================================
    // KONSTRUKTORY
    // ========================================

    public LoginAccount() {
    }

    public LoginAccount(
            AppUser user,
            String passwordHash) {

        this.user = user;
        this.passwordHash = passwordHash;
        this.enabled = true;
    }

    // ========================================
    // GETTERY I SETTERY
    // ========================================

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public AppUser getUser() {
        return user;
    }

    public void setUser(AppUser user) {
        this.user = user;
    }

    public String getPasswordHash() {
        return passwordHash;
    }

    public void setPasswordHash(String passwordHash) {
        this.passwordHash = passwordHash;
    }

    public boolean isEnabled() {
        return enabled;
    }

    public void setEnabled(boolean enabled) {
        this.enabled = enabled;
    }

    // ========================================
    // IDENTYFIKATOR UŻYTKOWNIKA
    // ========================================

    @Transient
    public Long getUserId() {

        return user != null
                ? user.getId()
                : null;
    }
}
