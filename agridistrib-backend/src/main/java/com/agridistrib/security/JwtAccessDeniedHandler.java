package com.agridistrib.security;

import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.web.access.AccessDeniedHandler;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Gestionnaire d'accès refusé — déclenché quand un utilisateur AUTHENTIFIÉ
 * n'a pas le rôle requis (ex: AGRICULTEUR sur un endpoint réservé ADMIN).
 *
 * POURQUOI CETTE CLASSE :
 *   Sans AccessDeniedHandler explicite, Spring Security utilise
 *   AccessDeniedHandlerImpl par défaut, qui appelle response.sendError(403).
 *   sendError() déclenche le forward interne de Spring Boot vers /error,
 *   qui retraverse toute la chaîne de filtres Spring Security. Sur ce forward,
 *   le contexte d'authentification n'est plus disponible : JwtAuthEntryPoint
 *   se déclenche à la place et écrase la réponse par un 401, masquant le
 *   vrai 403. Ce handler écrit directement la réponse JSON — sans passer
 *   par sendError() — pour éviter ce forward et ce 401 trompeur.
 *
 *   Le contrôleur GlobalExceptionHandler (@ExceptionHandler(AccessDeniedException))
 *   ne suffit pas seul : il ne s'applique qu'aux refus déclenchés DANS
 *   Spring MVC (ex: @PreAuthorize évalué pendant l'invocation du Controller).
 *   Les refus déclenchés par les règles d'URL de SecurityConfig
 *   (.requestMatchers(...).hasRole(...)) sont évalués AVANT Spring MVC,
 *   au niveau du filtre — c'est ce handler qui les intercepte.
 */
@Component
@RequiredArgsConstructor
@Slf4j
public class JwtAccessDeniedHandler implements AccessDeniedHandler {

    private final ObjectMapper objectMapper;

    @Override
    public void handle(
            HttpServletRequest request,
            HttpServletResponse response,
            AccessDeniedException accessDeniedException
    ) throws IOException {

        log.warn("Accès refusé (rôle insuffisant) à {} {} : {}",
                request.getMethod(), request.getRequestURI(), accessDeniedException.getMessage());

        response.setStatus(HttpStatus.FORBIDDEN.value());
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        response.setCharacterEncoding("UTF-8");

        Map<String, Object> body = new LinkedHashMap<>();
        body.put("timestamp", LocalDateTime.now().toString());
        body.put("status", HttpStatus.FORBIDDEN.value());
        body.put("erreur", "ACCES_REFUSE");
        body.put("message", "Vous n'avez pas les droits pour cette action.");
        body.put("details", null);

        objectMapper.writeValue(response.getOutputStream(), body);
    }
}
