package com.agridistrib.dto.response;

import com.agridistrib.entity.enums.StatutCommande;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

/**
 * DTO de réponse pour une commande avec ses lignes.
 *
 * Contient les informations complètes
 * d’une commande avec :
 *   - ses lignes
 *   - son paiement éventuel
 *
 * Utilisé par :
 *   - GET /api/commandes
 *   - GET /api/commandes/{id}
 *   - Historique des commandes utilisateur
 */
public record CommandeResponseDTO(
        UUID id,
        UUID acheteurId,
        String acheteurNom,
        BigDecimal montantTotal,
        StatutCommande statut,
        String adresseLivraison,
        LocalDateTime dateCommande,
        List<LigneCommandeResponseDTO> lignes,
        PaiementResponseDTO paiement
) {}