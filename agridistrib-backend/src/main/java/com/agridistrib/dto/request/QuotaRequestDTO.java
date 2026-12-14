package com.agridistrib.dto.request;

import jakarta.validation.constraints.*;
import java.math.BigDecimal;
import java.util.UUID;

/**
 * DTO de requête pour l'attribution d'un quota à un agriculteur.
 *
 * Utilisé par : POST /api/quotas (ADMIN uniquement)
 *
 * @param agriculteurId   ID de l'agriculteur bénéficiaire
 * @param intrantId       ID de l'intrant alloué (engrais, semence...)
 * @param quantiteAllouee Quantité autorisée dans l'unité de l'intrant
 * @param saison          Campagne agricole (format: "YYYY-SAISON")
 */
public record QuotaRequestDTO(

        @NotNull(message = "L'agriculteur est obligatoire")
        UUID agriculteurId,

        @NotNull(message = "L'intrant est obligatoire")
        UUID intrantId,

        @NotNull(message = "La quantité allouée est obligatoire")
        @DecimalMin(value = "0.001", message = "La quantité doit être positive")
        BigDecimal quantiteAllouee,

        @NotBlank(message = "La saison est obligatoire")
        @Pattern(
                regexp = "^\\d{4}-(HIVERNAGE|CONTRE_SAISON|SAISON_SECHE)$",
                message = "Format saison invalide. Exemple: 2025-HIVERNAGE"
        )
        String saison

) {}