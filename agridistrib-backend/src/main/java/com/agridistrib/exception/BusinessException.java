package com.agridistrib.exception;

/**
 * Exception levée quand une règle métier est violée.
 *
 * Différente de ResourceNotFoundException (ressource inexistante) :
 * ici la ressource existe mais l'opération est interdite par les règles
 * de gestion de la plateforme.
 *
 * Exemples d'usage :
 *   throw new BusinessException("Quota dépassé : reste " + restant + " kg disponibles");
 *   throw new BusinessException("Stock insuffisant chez ce distributeur");
 *   throw new BusinessException("L'agriculteur n'est pas encore vérifié");
 *   throw new BusinessException("Commande déjà payée, impossible d'annuler");
 *
 * Interceptée par GlobalExceptionHandler → HTTP 422 Unprocessable Entity.
 */
public class BusinessException extends RuntimeException {

    public BusinessException(String message) {
        super(message);
    }
}