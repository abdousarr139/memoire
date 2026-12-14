package com.agridistrib.entity;

import com.agridistrib.entity.enums.TypeIntrant;
import jakarta.persistence.*;
import lombok.*;

import java.math.BigDecimal;
import java.util.UUID;

/**
 * Entité représentant un type d'intrant agricole (engrais, semence...).
 *
 * Un Intrant est un référentiel : il définit les caractéristiques
 * d'un produit (nom, type, unité, prix subventionné).
 * Les quantités réelles sont gérées dans l'entité {@link Stock}.
 *
 * Exemple : "Urée 46%" est un Intrant, les 200kg disponibles
 * chez le distributeur de Thiès sont un Stock.
 */
@Entity
@Table(name = "intrants")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Intrant {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(name = "id", updatable = false, nullable = false)
    private UUID id;

    /** Nom commercial de l'intrant (ex: "Urée 46%", "NPK 15-15-15"). */
    @Column(name = "nom", nullable = false, length = 150)
    private String nom;

    /** Catégorie de l'intrant. Stocké en String pour la lisibilité en base. */
    @Enumerated(EnumType.STRING)
    @Column(name = "type", nullable = false, length = 30)
    private TypeIntrant type;

    /**
     * Unité de mesure pour les quantités.
     * Exemples : "kg", "litre", "sac_50kg", "tonne"
     * Toutes les quantités (stock, quota, distribution) utilisent cette unité.
     */
    @Column(name = "unite", nullable = false, length = 30)
    private String unite;

    /** Description technique optionnelle (composition, usage recommandé...). */
    @Column(name = "description", columnDefinition = "TEXT")
    private String description;

    /**
     * Prix subventionné par l'État (en FCFA).
     * Ce prix est affiché à l'agriculteur lors du retrait.
     * BigDecimal utilisé pour la précision monétaire (pas de float/double).
     */
    @Column(name = "prix_subventionne", precision = 12, scale = 2)
    private BigDecimal prixSubventionne;
}
