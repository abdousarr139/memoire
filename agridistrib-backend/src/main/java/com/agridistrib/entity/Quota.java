package com.agridistrib.entity;

import com.agridistrib.entity.enums.StatutQuota;
import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Entity
@Table(name = "quotas")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Quota {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(name = "id", updatable = false, nullable = false)
    private UUID id;

    @ManyToOne(fetch = FetchType.EAGER)
    @JoinColumn(name = "agriculteur_id", nullable = false)
    private Agriculteur agriculteur;

    @ManyToOne(fetch = FetchType.EAGER)
    @JoinColumn(name = "intrant_id", nullable = false)
    private Intrant intrant;

    @Column(name = "saison", nullable = false, length = 30)
    private String saison;

    @Column(name = "quantite_allouee", nullable = false, precision = 12, scale = 3)
    private BigDecimal quantiteAllouee;

    @Column(name = "quantite_recue", nullable = false, precision = 12, scale = 3)
    @Builder.Default
    private BigDecimal quantiteRecue = BigDecimal.ZERO;

    @Enumerated(EnumType.STRING)
    @Column(name = "statut", nullable = false, length = 30)
    @Builder.Default
    private StatutQuota statut = StatutQuota.ATTRIBUE;

    /**
     * Date d'attribution du quota. Générée automatiquement (Hibernate écrit
     * toujours une valeur explicite à l'insert, un DEFAULT SQL seul ne
     * suffirait pas) — sans @CreationTimestamp, cette colonne restait NULL
     * indéfiniment car aucun code appelant ne la renseignait.
     */
    @CreationTimestamp
    @Column(name = "date_attribution", nullable = false, updatable = false)
    private LocalDateTime dateAttribution;

    @JsonIgnore
    @OneToMany(
            mappedBy = "quota",
            cascade = CascadeType.ALL,
            fetch = FetchType.LAZY
    )
    @Builder.Default
    private List<Distribution> distributions = new ArrayList<>();

    /**
     * Calcule la quantité restante à distribuer (allouée - reçue).
     * Utilisé par QuotaService.enregistrerReception() pour la validation.
     */
    public BigDecimal getQuantiteRestante() {
        if (quantiteRecue == null) return quantiteAllouee;
        return quantiteAllouee.subtract(quantiteRecue);
    }
}