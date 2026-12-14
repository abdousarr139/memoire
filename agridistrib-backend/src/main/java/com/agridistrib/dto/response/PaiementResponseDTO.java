package com.agridistrib.dto.response;

import com.agridistrib.entity.enums.MethodePaiement;
import com.agridistrib.entity.enums.StatutPaiement;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.UUID;

/**
 * DTO de réponse pour un paiement.
 *
 * Représente une transaction de paiement
 * liée à une commande.
 *
 * Utilisé par :
 *   - GET /api/paiements
 *   - GET /api/paiements/{id}
 *   - Imbriqué dans CommandeResponseDTO
 */
public record PaiementResponseDTO(
        UUID id,
        UUID commandeId,
        BigDecimal montant,
        MethodePaiement methode,
        StatutPaiement statut,
        String referenceTransaction,
        LocalDateTime datePaiement
) {}