 package com.agridistrib.exception;

/**
 * Exception levée quand une ressource demandée n'existe pas en base.
 *
 * Exemples d'usage :
 *   throw new ResourceNotFoundException("Agriculteur non trouvé avec l'id : " + id);
 *   throw new ResourceNotFoundException("Quota introuvable pour la saison : " + saison);
 *
 * Interceptée par GlobalExceptionHandler → HTTP 404 Not Found.
 */
public class ResourceNotFoundException extends RuntimeException {

    public ResourceNotFoundException(String message) {
        super(message);
    }
}

