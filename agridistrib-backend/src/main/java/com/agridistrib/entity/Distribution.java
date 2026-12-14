package com.agridistrib.entity;

import jakarta.persistence.*;
import lombok.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.UUID;

/**
 * Entité traçant une livraison physique d'intrant à un agriculteur.
 *
 * Une Distribution = une transaction réelle entre un Distributeur
 * et un Agriculteur, dans le cadre d'un Quota autorisé.
 *
 * C'est LA pièce maîtresse de la traçabilité :
 * elle relie le quota (autorisation) à la réalité terrain.
 *
 * Immutabilité : une Distribution ne doit pas être modifiée après création.
 * En cas d'erreur, une Distribution corrective (quantité négative) peut
 * être créée avec une observation explicative.
 */
@Entity
@Table(name = "distributions")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Distribution {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(name = "id", updatable = false, nullable = false)
    private UUID id;

    /**
     * Quota dans le cadre duquel cette livraison est effectuée.
     * La livraison est refusée si quota.getQuantiteRestante() < quantiteDistribuee.
     */
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(
            name = "quota_id",
            nullable = false,
            foreignKey = @ForeignKey(name = "fk_distribution_quota")
    )
    private Quota quota;

    /** Distributeur qui effectue la livraison physique. */
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(
            name = "distributeur_id",
            nullable = false,
            foreignKey = @ForeignKey(name = "fk_distribution_distributeur")
    )
    private Distributeur distributeur;

    /**
     * Quantité réellement livrée lors de cet acte de distribution.
     * Peut être inférieure au quota restant (livraison partielle).
     */
    @Column(name = "quantite_distribuee", nullable = false, precision = 12, scale = 3)
    private BigDecimal quantiteDistribuee;

    /** Horodatage de la livraison. Défini explicitement (pas @CreationTimestamp). */
    @Column(name = "date_distribution", nullable = false)
    private LocalDateTime dateDistribution;

    /**
     * Référence du bon de livraison papier.
     * Permet de recouper les enregistrements numériques
     * avec les documents physiques en cas d'audit.
     */
    @Column(name = "reference", length = 50)
    private String reference;

    /** Observations libres (incidents, justifications de livraison partielle...). */
    @Column(name = "observations", columnDefinition = "TEXT")
    private String observations;
}