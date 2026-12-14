package com.agridistrib.security;

import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.web.AuthenticationEntryPoint;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Point d'entrée d'authentification — déclenché quand une requête atteint
 * un endpoint protégé SANS être authentifiée (token absent, expiré, ou invalide).
 *
 * POURQUOI CETTE CLASSE :
 *   Par défaut, Spring Security 6 renvoie un 403 Forbidden quand l'utilisateur
 *   n'est pas authentifié. C'est trompeur : un token expiré devrait renvoyer
 *   401 Unauthorized (= "reconnecte-toi / rafraîchis ton token"), pas 403
 *   (= "tu es connecté mais tu n'as pas le droit").
 *
 *   Sans cette distinction, le frontend ne peut pas déclencher le refresh
 *   automatique du token (il n'écoute que les 401) et l'utilisateur reste
 *   bloqué en boucle de 403 dès que son token expire.
 *
 * RÉSULTAT :
 *   - 401 → token absent/expiré/invalide → le client rafraîchit ou redirige vers /login
 *   - 403 → authentifié mais rôle insuffisant (géré par @PreAuthorize)
 */
@Component
@RequiredArgsConstructor
@Slf4j
public class JwtAuthEntryPoint implements AuthenticationEntryPoint {

    private final ObjectMapper objectMapper;

    @Override
    public void commence(
            HttpServletRequest request,
            HttpServletResponse response,
            AuthenticationException authException
    ) throws IOException {

        log.warn("Accès non authentifié à {} {} : {}",
                request.getMethod(), request.getRequestURI(), authException.getMessage());

        response.setStatus(HttpStatus.UNAUTHORIZED.value());
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        response.setCharacterEncoding("UTF-8");

        Map<String, Object> body = new LinkedHashMap<>();
        body.put("timestamp", LocalDateTime.now().toString());
        body.put("status", HttpStatus.UNAUTHORIZED.value());
        body.put("erreur", "NON_AUTHENTIFIE");
        body.put("message", "Authentification requise : token absent, expiré ou invalide.");
        body.put("details", null);

        objectMapper.writeValue(response.getOutputStream(), body);
    }
}
