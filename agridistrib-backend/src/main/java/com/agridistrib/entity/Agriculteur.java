package com.agridistrib.entity;

import com.agridistrib.entity.enums.StatutVerification;
import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * Entité représentant le profil agriculteur d'un utilisateur.
 */
@Entity
@Table(name = "agriculteurs")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Agriculteur {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(name = "id", updatable = false, nullable = false)
    private UUID id;

    @OneToOne(fetch = FetchType.EAGER)
    @JoinColumn(
            name = "utilisateur_id",
            nullable = false,
            foreignKey = @ForeignKey(name = "fk_agriculteur_utilisateur")
    )
    private Utilisateur utilisateur;

    @Column(name = "nin", nullable = false, length = 20)
    private String nin;

    @Column(name = "superficie_ha", nullable = false, precision = 10, scale = 2)
    private BigDecimal superficieHa;

    @Column(name = "type_culture", length = 200)
    private String typeCulture;

    @Enumerated(EnumType.STRING)
    @Column(name = "statut_verification", nullable = false, length = 30)
    @Builder.Default
    private StatutVerification statutVerification = StatutVerification.EN_ATTENTE;

    @CreationTimestamp
    @Column(name = "created_at", updatable = false)
    private LocalDateTime createdAt;

    @JsonIgnore
    @OneToMany(
            mappedBy = "agriculteur",
            cascade = {CascadeType.PERSIST, CascadeType.MERGE},
            fetch = FetchType.LAZY
    )
    @Builder.Default
    private List<Quota> quotas = new ArrayList<>();

    @JsonIgnore
    @OneToMany(
            mappedBy = "agriculteur",
            cascade = CascadeType.ALL,
            orphanRemoval = true,
            fetch = FetchType.LAZY
    )
    @Builder.Default
    private List<ProduitAgricole> produits = new ArrayList<>();
}