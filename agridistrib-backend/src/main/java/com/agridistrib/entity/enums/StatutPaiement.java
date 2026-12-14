package com.agridistrib.entity.enums;

/**
 * Statut d'une transaction de paiement.
 */
public enum StatutPaiement {
    /** Initié, en attente de confirmation de l'opérateur mobile */
    EN_ATTENTE,

    /** Confirmé par le webhook ou l'opérateur */
    REUSSI,

    /** Echec technique ou solde insuffisant */
    ECHOUE,

    /** Remboursement effectué */
    REMBOURSE
}