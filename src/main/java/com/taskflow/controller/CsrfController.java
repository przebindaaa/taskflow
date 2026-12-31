
package com.taskflow.controller;

import jakarta.servlet.http.HttpServletRequest;

import org.springframework.http.ResponseEntity;
import org.springframework.security.web.csrf.CsrfToken;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@RestController
public class CsrfController {

    // ========================================
    // TOKEN CSRF DLA ZALOGOWANEGO FRONTENDU
    // ========================================

    @GetMapping("/api/csrf")
    public ResponseEntity<Map<String, String>> getCsrfToken(
            HttpServletRequest request) {

        CsrfToken token = (CsrfToken) request.getAttribute(
                CsrfToken.class.getName()
        );

        if (token == null) {
            throw new IllegalStateException(
                    "Nie udało się wygenerować tokenu CSRF."
            );
        }

        return ResponseEntity.ok(
                Map.of(
                        "token", token.getToken()
                )
        );
    }
}
