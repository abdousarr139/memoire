package com.agridistrib.entity.enums;

/**
 * Rôles disponibles dans la plateforme AgriDistrib.
 *
 * Chaque utilisateur possède UN seul rôle qui détermine
 * ses permissions d'accès aux endpoints REST.
 *
 * - ADMIN        : agents de l'État, supervision globale
 * - AGRICULTEUR  : bénéficiaires d'intrants + vendeurs sur la marketplace
 * - DISTRIBUTEUR : gèrent les stocks et effectuent les livraisons
 * - ACHETEUR     : achètent des produits agricoles sur la marketplace
 */
public enum Role {
    ADMIN,
    AGRICULTEUR,
    DISTRIBUTEUR,
    ACHETEUR
}