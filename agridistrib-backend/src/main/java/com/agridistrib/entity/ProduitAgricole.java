package com.agridistrib.entity;

import com.agridistrib.entity.enums.StatutProduit;
import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.UUID;

/**
 * Entité représentant une annonce de vente de produit agricole.
 *
 * C'est l'élément central de la marketplace : un agriculteur
 * publie ce qu'il veut vendre (tomates, arachides, mil...),
 * avec une quantité disponible et un prix unitaire.
 *
 * Quand une LigneCommande est validée, la quantiteDisponible
 * est décrémentée automatiquement par le service.
 * Si elle atteint 0, le statut passe automatiquement à EPUISE.
 */
@Entity
@Table(
    name = "produits_agricoles",
    indexes = {
        @Index(name = "idx_produit_statut", columnList = "statut"),
        @Index(name = "idx_produit_categorie", columnList = "categorie"),
        @Index(name = "idx_produit_agriculteur", columnList = "agriculteur_id")
    }
)
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ProduitAgricole {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(name = "id", updatable = false, nullable = false)
    private UUID id;

    /**
     * Agriculteur vendeur du produit.
     * Chargé en LAZY : on n'a pas toujours besoin de l'agriculteur
     * complet lors de l'affichage du catalogue.
     */
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(
        name = "agriculteur_id",
        nullable = false,
        foreignKey = @ForeignKey(name = "fk_produit_agriculteur")
    )
    private Agriculteur agriculteur;

    /** Nom du produit (ex: "Tomates cerises bio", "Arachides décortiquées"). */
    @Column(name = "nom", nullable = false, length = 150)
    private String nom;

    /**
     * Catégorie du produit pour le filtrage dans la marketplace.
     * Ex: "Cereales", "Legumes", "Fruits", "Oleagineux", "Tubercules"
     */
    @Column(name = "categorie", nullable = false, length = 80)
    private String categorie;

    /**
     * Prix de vente par unité, en FCFA.
     * BigDecimal pour la précision monétaire.
     */
    @Column(name = "prix_unitaire", nullable = false, precision = 12, scale = 2)
    private BigDecimal prixUnitaire;

    /** Unité de vente (ex: "kg", "sac_50kg", "cageot", "litre"). */
    @Column(name = "unite", nullable = false, length = 30)
    private String unite;

    /**
     * Stock actuel disponible à la vente.
     * Mis à jour à chaque commande confirmée.
     */
    @Column(name = "quantite_disponible", nullable = false, precision = 12, scale = 3)
    private BigDecimal quantiteDisponible;

    /** Description optionnelle (qualité, provenance, mode de culture...). */
    @Column(name = "description", columnDefinition = "TEXT")
    private String description;

    /**
     * Statut de visibilité de l'annonce.
     * DISPONIBLE par défaut à la publication.
     */
    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.NAMED_ENUM)
    @Column(name = "statut", nullable = false, columnDefinition = "statut_produit")
    @Builder.Default
    private StatutProduit statut = StatutProduit.DISPONIBLE;

    /** Date de publication de l'annonce. */
    @CreationTimestamp
    @Column(name = "date_publication", nullable = false, updatable = false)
    private LocalDateTime datePublication;
}
