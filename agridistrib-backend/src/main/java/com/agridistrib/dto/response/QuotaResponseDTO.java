package com.agridistrib.dto.response;

import com.agridistrib.entity.enums.StatutQuota;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.UUID;

/**
 * DTO de réponse pour un quota d'intrant.
 *
 * Représente une allocation d’intrants
 * attribuée à un agriculteur.
 *
 * Inclut les champs calculés :
 *   - quantiteRestante
 *   - complete
 *
 * Utilisé par :
 *   - GET /api/quotas
 *   - GET /api/quotas/{id}
 *   - GET /api/quotas/agriculteur/{id}
 */
public record QuotaResponseDTO(
        UUID id,
        UUID agriculteurId,
        String agriculteurNom,
        String region,
        IntrantResponseDTO intrant,
        BigDecimal quantiteAllouee,
        BigDecimal quantiteRecue,
        BigDecimal quantiteRestante,
        boolean complete,
        String saison,
        StatutQuota statut,
        LocalDateTime dateAttribution
) {}