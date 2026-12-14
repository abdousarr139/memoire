package com.agridistrib.exception;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.Map;

/**
 * Gestionnaire global des exceptions pour tous les controllers REST.
 *
 * Centralise la gestion des erreurs pour garantir un format de réponse
 * uniforme quelle que soit l'exception levée.
 *
 * Format de réponse d'erreur standard :
 * {
 *   "timestamp": "2025-06-01T10:30:00",
 *   "status": 400,
 *   "erreur": "VALIDATION_ECHOUEE",
 *   "message": "Données invalides",
 *   "details": { "email": "Format d'email invalide" }
 * }
 *
 * Avantage : le frontend React peut toujours parser le même format JSON,
 * peu importe l'erreur côté serveur.
 */
@RestControllerAdvice
public class GlobalExceptionHandler {

    // -------------------------------------------------------------------------
    // Erreurs métier personnalisées
    // -------------------------------------------------------------------------

    /**
     * Ressource introuvable (agriculteur, quota, produit inexistant...).
     * → HTTP 404 Not Found
     */
    @ExceptionHandler(ResourceNotFoundException.class)
    public ResponseEntity<ErrorResponseDTO> handleNotFound(ResourceNotFoundException ex) {
        return buildError(HttpStatus.NOT_FOUND, "RESSOURCE_INTROUVABLE", ex.getMessage(), null);
    }

    /**
     * Règle métier violée (quota dépassé, stock insuffisant, statut invalide...).
     * → HTTP 422 Unprocessable Entity
     */
    @ExceptionHandler(BusinessException.class)
    public ResponseEntity<ErrorResponseDTO> handleBusiness(BusinessException ex) {
        return buildError(HttpStatus.UNPROCESSABLE_ENTITY, "ERREUR_METIER", ex.getMessage(), null);
    }

    // -------------------------------------------------------------------------
    // Erreurs de validation (@Valid sur les DTOs)
    // -------------------------------------------------------------------------

    /**
     * Violation de contraintes @Valid sur un DTO de requête.
     * → HTTP 400 Bad Request
     *
     * Le map "details" contient les champs invalides avec leur message :
     * { "email": "Format d'email invalide", "nin": "NIN invalide" }
     */
    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ErrorResponseDTO> handleValidation(MethodArgumentNotValidException ex) {
        Map<String, String> details = new HashMap<>();
        for (FieldError error : ex.getBindingResult().getFieldErrors()) {
            details.put(error.getField(), error.getDefaultMessage());
        }
        return buildError(HttpStatus.BAD_REQUEST, "VALIDATION_ECHOUEE", "Données invalides", details);
    }

    // -------------------------------------------------------------------------
    // Erreurs de sécurité
    // -------------------------------------------------------------------------

    /**
     * Accès refusé par @PreAuthorize (rôle insuffisant).
     * → HTTP 403 Forbidden
     */
    @ExceptionHandler(AccessDeniedException.class)
    public ResponseEntity<ErrorResponseDTO> handleAccessDenied(AccessDeniedException ex) {
        return buildError(
                HttpStatus.FORBIDDEN,
                "ACCES_REFUSE",
                "Vous n'avez pas les droits pour cette action",
                null
        );
    }

    // -------------------------------------------------------------------------
    // Erreur générique (catch-all)
    // -------------------------------------------------------------------------

    /**
     * Toute exception non gérée explicitement.
     * → HTTP 500 Internal Server Error
     *
     * Le message générique évite d'exposer des détails techniques
     * (stack trace, noms de tables...) au client.
     */
    @ExceptionHandler(Exception.class)
    public ResponseEntity<ErrorResponseDTO> handleGeneric(Exception ex) {
        return buildError(
                HttpStatus.INTERNAL_SERVER_ERROR,
                "ERREUR_INTERNE",
                "Une erreur interne est survenue. Veuillez réessayer.",
                null
        );
    }

    // -------------------------------------------------------------------------
    // Méthode utilitaire
    // -------------------------------------------------------------------------

    private ResponseEntity<ErrorResponseDTO> buildError(
            HttpStatus status,
            String erreur,
            String message,
            Map<String, String> details
    ) {
        ErrorResponseDTO body = new ErrorResponseDTO(
                LocalDateTime.now(),
                status.value(),
                erreur,
                message,
                details
        );
        return ResponseEntity.status(status).body(body);
    }

    /**
     * Structure standard de toute réponse d'erreur de l'API.
     */
    public record ErrorResponseDTO(
            LocalDateTime timestamp,
            int status,
            String erreur,
            String message,
            Map<String, String> details   // null sauf pour les erreurs de validation
    ) {}
}