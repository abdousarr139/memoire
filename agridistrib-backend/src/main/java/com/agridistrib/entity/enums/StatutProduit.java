package com.agridistrib.entity.enums;

/**
 * Statut d'une annonce produit sur la marketplace.
 *
 * DISPONIBLE   → Visible et achetable par tous
 * EPUISE       → Plus de stock, annonce masquée automatiquement
 * SUSPENDU     → Masqué par l'admin (vérification en cours)
 * ARCHIVE      → Supprimé par l'agriculteur (conservation audit)
 */
public enum StatutProduit {
    DISPONIBLE,
    EPUISE,
    SUSPENDU,
    ARCHIVE
}