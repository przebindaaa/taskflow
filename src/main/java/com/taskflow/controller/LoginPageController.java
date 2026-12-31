
package com.taskflow.controller;

import jakarta.servlet.http.HttpServletRequest;

import org.springframework.http.ResponseEntity;
import org.springframework.security.web.csrf.CsrfToken;

import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ResponseBody;

import java.util.Map;

@Controller
public class LoginPageController {

    // Stary adres /login nadal działa.
    @GetMapping("/login")
    public String loginPage() {

        return "redirect:/login.html";
    }

    // Token CSRF dla publicznego
    // formularza logowania.
    @GetMapping("/auth/csrf")
    @ResponseBody
    public ResponseEntity<Map<String, String>> loginCsrf(
            HttpServletRequest request) {

        CsrfToken token = (CsrfToken)
                request.getAttribute(
                        CsrfToken.class.getName()
                );

        if (token == null) {
            return ResponseEntity
                    .internalServerError()
                    .body(Map.of(
                            "error",
                            "Nie udało się przygotować formularza."
                    ));
        }

        return ResponseEntity.ok(
                Map.of(
                        "parameterName",
                        token.getParameterName(),
                        "token",
                        token.getToken()
                )
        );
    }
}
