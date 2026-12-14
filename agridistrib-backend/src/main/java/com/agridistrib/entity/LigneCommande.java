package com.agridistrib.entity;

import jakarta.persistence.*;
import lombok.*;

import java.math.BigDecimal;
import java.util.UUID;

/**
 * Entité représentant une ligne dans une commande.
 *
 * Chaque LigneCommande = un produit + une quantité + le prix au moment
 * de la commande (snapshot prix).
 *
 * IMPORTANT : prixUnitaire et sousTotal sont des snapshots.
 * Ils reflètent le prix au moment de la commande, pas le prix actuel
 * du produit. C'est essentiel pour l'intégrité des factures.
 */
@Entity
@Table(name = "lignes_commande")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class LigneCommande {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(name = "id", updatable = false, nullable = false)
    private UUID id;

    /** Commande parente. */
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(
            name = "commande_id",
            nullable = false,
            foreignKey = @ForeignKey(name = "fk_ligne_commande")
    )
    private Commande commande;

    /**
     * Produit commandé.
     * On garde la référence vers le produit (pour l'historique),
     * mais le prix est copié dans prixUnitaire (snapshot).
     */
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(
            name = "produit_id",
            nullable = false,
            foreignKey = @ForeignKey(name = "fk_ligne_produit")
    )
    private ProduitAgricole produit;

    /** Quantité commandée dans l'unité définie par le produit. */
    @Column(name = "quantite", nullable = false, precision = 12, scale = 3)
    private BigDecimal quantite;

    /**
     * Prix unitaire au moment de la commande (snapshot).
     * Ne change pas même si l'agriculteur modifie son prix ensuite.
     */
    @Column(name = "prix_unitaire", nullable = false, precision = 12, scale = 2)
    private BigDecimal prixUnitaire;

    /**
     * Sous-total de cette ligne = quantite × prixUnitaire.
     * Calculé et stocké pour éviter les recalculs.
     */
    @Column(name = "sous_total", nullable = false, precision = 14, scale = 2)
    private BigDecimal sousTotal;
}