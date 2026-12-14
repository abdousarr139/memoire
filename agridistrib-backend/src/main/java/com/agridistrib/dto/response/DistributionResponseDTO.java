package com.agridistrib.dto.response;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.UUID;

/**
 * DTO de réponse pour une distribution (livraison).
 *
 * Représente une livraison physique
 * d’intrants à un agriculteur.
 *
 * Utilisé par :
 *   - GET /api/distributions
 *   - GET /api/distributions/{id}
 *   - GET /api/distributions/quota/{id}
 */
public record DistributionResponseDTO(
        UUID id,
        UUID quotaId,
        String agriculteurNom,
        String intrantNom,
        UUID distributeurId,
        String distributeurNom,
        BigDecimal quantiteDistribuee,
        LocalDateTime dateDistribution,
        String reference,
        String observations
) {}