package com.agridistrib.dto.request;

import jakarta.validation.constraints.*;
import java.math.BigDecimal;

/**
 * DTO de requête pour la publication d'un produit sur la marketplace.
 *
 * Utilisé par : POST /api/produits (AGRICULTEUR uniquement)
 * L'agriculteurId est déduit du JWT (pas dans le body).
 */
public record ProduitAgricoleRequestDTO(

        @NotBlank(message = "Le nom du produit est obligatoire")
        @Size(max = 150, message = "Nom trop long (max 150 caractères)")
        String nom,

        @NotBlank(message = "La catégorie est obligatoire")
        String categorie,

        @NotNull(message = "Le prix unitaire est obligatoire")
        @DecimalMin(value = "1.0", message = "Le prix doit être d'au moins 1 FCFA")
        BigDecimal prixUnitaire,

        @NotBlank(message = "L'unité est obligatoire")
        String unite,

        @NotNull(message = "La quantité disponible est obligatoire")
        @DecimalMin(value = "0.001", message = "La quantité doit être positive")
        BigDecimal quantiteDisponible,

        String description

) {}