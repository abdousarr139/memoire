package com.agridistrib.entity;

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.UUID;

/**
 * Un approvisionnement d'un distributeur en intrant, effectué par l'administrateur.
 *
 * La ligne de Stock donne la quantité disponible à un instant donné ; cette
 * entité en garde l'historique : chaque livraison reçue par le distributeur,
 * avec sa quantité, sa date et l'administrateur qui l'a enregistrée.
 */
@Entity
@Table(name = "approvisionnements")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Approvisionnement {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(name = "id", updatable = false, nullable = false)
    private UUID id;

    /** Le stock approvisionné (couple distributeur × intrant). */
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(
            name = "stock_id",
            nullable = false,
            foreignKey = @ForeignKey(name = "fk_approvisionnement_stock")
    )
    private Stock stock;

    /** L'administrateur qui a enregistré l'approvisionnement. */
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(
            name = "administrateur_id",
            foreignKey = @ForeignKey(name = "fk_approvisionnement_administrateur")
    )
    private Utilisateur administrateur;

    /** Quantité livrée, dans l'unité de l'intrant. */
    @Column(name = "quantite", nullable = false, precision = 12, scale = 3)
    private BigDecimal quantite;

    @CreationTimestamp
    @Column(name = "date_approvisionnement", nullable = false, updatable = false)
    private LocalDateTime dateApprovisionnement;
}
