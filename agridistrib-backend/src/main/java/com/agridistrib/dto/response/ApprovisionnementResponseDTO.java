package com.agridistrib.dto.response;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.UUID;

/**
 * Une ligne de l'historique des approvisionnements.
 *
 * Utilisé par :
 *   - GET /api/stocks/approvisionnements       (ADMIN)
 *   - GET /api/stocks/mes-approvisionnements   (DISTRIBUTEUR)
 */
public record ApprovisionnementResponseDTO(
        UUID id,
        UUID distributeurId,
        String distributeurNom,
        String intrantNom,
        String unite,
        BigDecimal quantite,
        LocalDateTime dateApprovisionnement,
        String administrateurNom
) {}
