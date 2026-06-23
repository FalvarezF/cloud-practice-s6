package com.example.idasss3.controller;

import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.example.idasss3.model.Persona;

@RestController
@RequestMapping("/persona")
public class PersonaController {

    private static final String CONSULTA_ROLE_CLAIM = "extension_consultaRole";

    @GetMapping("/me")
    public ResponseEntity<Persona> getAuthenticatedPersona(@AuthenticationPrincipal Jwt jwt) {
        Persona persona = new Persona(
            jwt.getSubject(),
            firstAvailableClaim(jwt, "name", "given_name"),
            firstAvailableClaim(jwt, "emails", "email", "preferred_username"),
            jwt.getClaimAsString(CONSULTA_ROLE_CLAIM)
        );

        return ResponseEntity.ok(persona);
    }

    private String firstAvailableClaim(Jwt jwt, String... claimNames) {
        for (String claimName : claimNames) {
            Object value = jwt.getClaim(claimName);
            if (value instanceof String text && !text.isBlank()) {
                return text;
            }
            if (value instanceof Iterable<?> values) {
                for (Object item : values) {
                    if (item instanceof String text && !text.isBlank()) {
                        return text;
                    }
                }
            }
        }
        return null;
    }
}
