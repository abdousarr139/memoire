package com.agridistrib.dto.response;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.UUID;

/**
 * DTO de réponse pour un stock de distributeur.
 *
 * Contient les informations de stock
 * disponibles chez un distributeur.
 *
 * Inclut un indicateur de criticité calculé par l'entité.
 *
 * @param critique true si le stock est inférieur
 *                  à 10% de la quantité initiale
 *
 * Utilisé par :
 *   - GET /api/stocks
 *   - GET /api/stocks/{id}
 *   - GET /api/stocks/critiques
 */
public record StockResponseDTO(
        UUID id,
        UUID distributeurId,
        String distributeurNom,
        IntrantResponseDTO intrant,
        BigDecimal quantiteDisponible,
        BigDecimal quantiteInitiale,
        boolean critique,
        LocalDateTime dateApprovisionnement
) {}