package com.agridistrib.dto.response;

import java.math.BigDecimal;
import java.util.UUID;

/**
 * DTO de réponse pour une ligne de commande.
 *
 * Représente un produit présent
 * dans une commande.
 *
 * Utilisé par :
 *   - Imbriqué dans CommandeResponseDTO
 */
public record LigneCommandeResponseDTO(
        UUID id,
        UUID produitId,
        String produitNom,
        BigDecimal quantite,
        String unite,
        BigDecimal prixUnitaire,
        BigDecimal sousTotal
) {}