package com.agridistrib.entity.enums;

/**
 * Statut de vérification d'un agriculteur par l'administration.
 *
 * Flux normal : EN_ATTENTE → VERIFIE
 * En cas de problème : EN_ATTENTE → REJETE
 *
 * Un agriculteur non VERIFIE ne peut pas recevoir de quota.
 */
public enum StatutVerification {
    /** Dossier soumis, en cours d'examen */
    EN_ATTENTE,

    /** Identité et NIN confirmés par un agent */
    VERIFIE,

    /** Dossier incomplet ou frauduleux */
    REJETE
}