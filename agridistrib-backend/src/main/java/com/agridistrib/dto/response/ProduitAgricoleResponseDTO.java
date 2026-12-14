package com.agridistrib.dto.response;

import com.agridistrib.entity.enums.StatutProduit;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.UUID;

/**
 * DTO de réponse pour un produit agricole sur la marketplace.
 *
 * Représente une annonce publiée
 * par un agriculteur.
 *
 * Utilisé par :
 *   - GET /api/produits
 *   - GET /api/produits/{id}
 *   - Recherche marketplace
 */
public record ProduitAgricoleResponseDTO(
        UUID id,
        UUID agriculteurId,
        String agriculteurNom,
        String region,
        String nom,
        String categorie,
        BigDecimal prixUnitaire,
        String unite,
        BigDecimal quantiteDisponible,
        String description,
        StatutProduit statut,
        LocalDateTime datePublication
) {}