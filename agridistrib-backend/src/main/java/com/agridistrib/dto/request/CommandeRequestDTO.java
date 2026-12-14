package com.agridistrib.dto.request;

import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

/**
 * DTO de requête pour passer une commande sur la marketplace.
 *
 * Utilisé par : POST /api/commandes
 *
 * Contient une liste de lignes de commande. Le montant total
 * est calculé côté serveur (jamais fait confiance au client
 * pour les calculs financiers).
 *
 * @param adresseLivraison Adresse complète de livraison
 * @param lignes           Liste des produits commandés (min 1 ligne)
 */
public record CommandeRequestDTO(

        @NotBlank(message = "L'adresse de livraison est obligatoire")
        @Size(max = 300, message = "Adresse trop longue")
        String adresseLivraison,

        @NotEmpty(message = "La commande doit contenir au moins un produit")
        @Valid
        List<LigneCommandeRequestDTO> lignes

) {

    /**
     * DTO imbriqué représentant une ligne dans la commande.
     *
     * @param produitId ID du produit agricole commandé
     * @param quantite  Quantité souhaitée (dans l'unité du produit)
     */
    public record LigneCommandeRequestDTO(

            @NotNull(message = "Le produit est obligatoire")
            UUID produitId,

            @NotNull(message = "La quantité est obligatoire")
            @DecimalMin(value = "0.001", message = "La quantité doit être positive")
            BigDecimal quantite

    ) {}
}