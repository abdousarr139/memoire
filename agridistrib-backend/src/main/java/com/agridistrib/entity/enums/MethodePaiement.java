package com.agridistrib.entity.enums;

/**
 * Méthodes de paiement acceptées sur la plateforme.
 *
 * Dans le cadre du Sénégal, les paiements mobiles
 * (Wave, Orange Money) sont prioritaires car très répandus
 * en zone rurale. ESPECES est utilisé pour les distributions
 * d'intrants en présentiel.
 */
public enum MethodePaiement {
    WAVE,
    ORANGE_MONEY,
    FREE_MONEY,
    CARTE_BANCAIRE,
    ESPECES
}