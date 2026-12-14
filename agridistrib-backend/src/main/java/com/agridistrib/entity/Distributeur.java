package com.agridistrib.entity;

import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.*;
import lombok.*;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * Entité représentant le profil d'un distributeur d'intrants.
 *
 * Un Distributeur est une spécialisation d'Utilisateur (comme Agriculteur).
 * Il gère des stocks et effectue des distributions physiques d'engrais/semences.
 *
 * La zone couverte (zoneCuverte) permet de géolocaliser les distributeurs
 * proches d'un agriculteur (fonctionnalité prévue en perspective).
 */
@Entity
@Table(name = "distributeurs")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Distributeur {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(name = "id", updatable = false, nullable = false)
    private UUID id;

    /**
     * Profil utilisateur lié à ce distributeur.
     * Le distributeur se connecte via son Utilisateur (email + mot de passe).
     */
    @OneToOne(fetch = FetchType.EAGER)
    @JoinColumn(
        name = "utilisateur_id",
        nullable = false,
        foreignKey = @ForeignKey(name = "fk_distributeur_utilisateur")
    )
    private Utilisateur utilisateur;

    /**
     * Code unique de l'agence de distribution.
     * Format suggéré : REGION-XXXX (ex: DKR-0042, THI-0015).
     */
    @Column(name = "code_agence", nullable = false, unique = true, length = 20)
    private String codeAgence;

    /**
     * Description textuelle de la zone géographique couverte.
     * Ex: "Département de Thiès, communes de Thiès et Keur Moussa"
     */
    @Column(name = "zone_couverte", length = 300)
    private String zoneCuverte;

    /**
     * Stocks gérés par ce distributeur.
     * Un distributeur peut avoir plusieurs intrants en stock.
     */
    @JsonIgnore
    @OneToMany(
        mappedBy = "distributeur",
        cascade = CascadeType.ALL,
        fetch = FetchType.LAZY
    )
    @Builder.Default
    private List<Stock> stocks = new ArrayList<>();
}
