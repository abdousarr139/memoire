package com.agridistrib.entity.enums;

/**
 * Cycle de vie d'un quota attribué à un agriculteur.
 *
 * ATTRIBUE  → L'agriculteur peut se présenter au distributeur
 * EN_COURS  → Distribution partiellement effectuée
 * COMPLETE  → Totalité du quota livré
 * EXPIRE    → Saison terminée sans retrait complet
 */
public enum StatutQuota {
    ATTRIBUE,
    EN_COURS,
    COMPLETE,
    ANNULE, EXPIRE
}