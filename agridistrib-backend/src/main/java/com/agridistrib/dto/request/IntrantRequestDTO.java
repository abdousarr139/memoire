package com.agridistrib.dto.request;

import com.agridistrib.entity.enums.TypeIntrant;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;

/**
 * DTO de requête pour la création/modification d'un intrant du référentiel.
 *
 * Utilisé par : POST /api/intrants, PUT /api/intrants/{id} (ADMIN uniquement)
 * Empêche le mass assignment sur l'entité (id, ou tout autre champ imprévu).
 */
public record IntrantRequestDTO(

        @NotBlank(message = "Le nom de l'intrant est obligatoire")
        @Size(max = 150, message = "Nom trop long (max 150 caractères)")
        String nom,

        @NotNull(message = "Le type d'intrant est obligatoire")
        TypeIntrant type,

        @NotBlank(message = "L'unité est obligatoire")
        String unite,

        String description,

        @DecimalMin(value = "0.0", message = "Le prix subventionné ne peut pas être négatif")
        BigDecimal prixSubventionne

) {}
