package com.agridistrib.dto.response;

import com.agridistrib.entity.enums.TypeIntrant;

import java.math.BigDecimal;
import java.util.UUID;

/**
 * DTO de réponse pour un intrant agricole.
 *
 * Représente les informations d’un intrant
 * (engrais, semence, pesticide, matériel).
 *
 * Utilisé par :
 *   - GET /api/intrants
 *   - GET /api/intrants/{id}
 *   - Imbriqué dans StockResponseDTO
 *   - Imbriqué dans QuotaResponseDTO
 */
public record IntrantResponseDTO(
        UUID id,
        String nom,
        TypeIntrant type,
        String unite,
        String description,
        BigDecimal prixSubventionne
) {}