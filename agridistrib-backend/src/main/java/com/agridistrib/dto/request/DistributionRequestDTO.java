package com.agridistrib.dto.request;

import jakarta.validation.constraints.*;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.UUID;

/**
 * DTO de requête pour enregistrer une livraison d'intrant.
 *
 * Utilisé par : POST /api/distributions (DISTRIBUTEUR uniquement)
 *
 * Le distributeurId est déduit du JWT : seul le distributeur
 * connecté peut enregistrer ses propres livraisons.
 *
 * @param quotaId             Quota dans le cadre duquel on distribue
 * @param quantiteDistribuee  Quantité réellement remise à l'agriculteur
 * @param dateDistribution    Date/heure de la livraison (peut être rétroactive)
 * @param reference           Référence du bon papier (optionnel)
 * @param observations        Notes libres (optionnel)
 */
public record DistributionRequestDTO(

        @NotNull(message = "Le quota est obligatoire")
        UUID quotaId,

        @NotNull(message = "La quantité distribuée est obligatoire")
        @DecimalMin(value = "0.001", message = "La quantité doit être positive")
        BigDecimal quantiteDistribuee,

        @NotNull(message = "La date de distribution est obligatoire")
        LocalDateTime dateDistribution,

        @Size(max = 50, message = "Référence trop longue (max 50 caractères)")
        String reference,

        String observations

) {}