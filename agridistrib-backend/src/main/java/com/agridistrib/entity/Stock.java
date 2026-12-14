package com.agridistrib.entity;

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.UUID;

/**
 * Entité représentant le stock d'un intrant chez un distributeur donné.
 *
 * Modèle : un Stock = (Distributeur × Intrant) → quantité disponible.
 * La contrainte d'unicité sur (distributeur_id, intrant_id) garantit
 * qu'un distributeur n'a qu'une seule ligne de stock par intrant.
 *
 * Règle métier :
 *   - quantiteDisponible ne peut jamais être négative.
 *   - Cette contrainte est vérifiée au niveau service avant toute distribution.
 *   - Un trigger PostgreSQL (optionnel) peut doubler cette vérification en base.
 */
@Entity
@Table(
        name = "stocks",
        uniqueConstraints = {
                @UniqueConstraint(
                        name = "uk_stock_distributeur_intrant",
                        columnNames = {"distributeur_id", "intrant_id"}
                )
        }
)
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Stock {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(name = "id", updatable = false, nullable = false)
    private UUID id;

    /**
     * Le distributeur propriétaire de ce stock.
     * FetchType.LAZY : évite de charger tout le profil distributeur
     * lors d'un simple listing de stocks.
     */
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(
            name = "distributeur_id",
            nullable = false,
            foreignKey = @ForeignKey(name = "fk_stock_distributeur")
    )
    private Distributeur distributeur;

    /** L'intrant concerné par ce stock. */
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(
            name = "intrant_id",
            nullable = false,
            foreignKey = @ForeignKey(name = "fk_stock_intrant")
    )
    private Intrant intrant;

    /**
     * Quantité actuellement disponible pour distribution.
     * Décrémentée à chaque distribution enregistrée.
     * Unité : celle définie dans Intrant.unite.
     */
    @Column(name = "quantite_disponible", nullable = false, precision = 12, scale = 3)
    private BigDecimal quantiteDisponible;

    /**
     * Quantité reçue lors du dernier approvisionnement.
     * Gardée pour les rapports d'utilisation des stocks.
     */
    @Column(name = "quantite_initiale", nullable = false, precision = 12, scale = 3)
    private BigDecimal quantiteInitiale;

    /** Date du dernier approvisionnement de ce stock. */
    @CreationTimestamp
    @Column(name = "date_approvisionnement", nullable = false, updatable = false)
    private LocalDateTime dateApprovisionnement;

    // -------------------------------------------------------------------------
    // Méthode utilitaire métier
    // -------------------------------------------------------------------------

    /**
     * Vérifie si le stock est en alerte (inférieur à 10% de l'initial).
     * Utilisée par l'endpoint GET /api/stocks/alertes.
     *
     * @return true si le stock critique, false sinon
     */
    public boolean estCritique() {
        if (quantiteInitiale == null || quantiteInitiale.compareTo(BigDecimal.ZERO) == 0) {
            return false;
        }
        BigDecimal seuilCritique = quantiteInitiale.multiply(new BigDecimal("0.10"));
        return quantiteDisponible.compareTo(seuilCritique) <= 0;
    }
}