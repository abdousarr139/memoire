package com.agridistrib.entity.enums;

/**
 * États d'une commande sur la marketplace.
 *
 * EN_ATTENTE → CONFIRMEE → EN_LIVRAISON → LIVREE
 *                        ↘ ANNULEE (à tout moment avant LIVREE)
 */
public enum StatutCommande {
    EN_ATTENTE,
    CONFIRMEE,
    EN_LIVRAISON,
    LIVREE,
    ANNULEE
}