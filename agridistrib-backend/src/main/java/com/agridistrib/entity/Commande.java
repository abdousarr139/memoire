package com.agridistrib.entity;

import com.agridistrib.entity.enums.StatutCommande;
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
@Table(name = "commandes")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Commande {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(name = "id", updatable = false, nullable = false)
    private UUID id;

    @ManyToOne(fetch = FetchType.EAGER)
    @JoinColumn(name = "acheteur_id", nullable = false)
    private Utilisateur acheteur;

    @Enumerated(EnumType.STRING)
    @Column(name = "statut", nullable = false, length = 30)
    @Builder.Default
    private StatutCommande statut = StatutCommande.EN_ATTENTE;

    @Column(name = "montant_total", nullable = false, precision = 14, scale = 2)
    private BigDecimal montantTotal;

    @Column(name = "adresse_livraison", nullable = false, length = 300)
    private String adresseLivraison;

    @CreationTimestamp
    @Column(name = "date_commande", updatable = false)
    private LocalDateTime dateCommande;

    @JsonIgnore
    @OneToMany(
            mappedBy = "commande",
            cascade = CascadeType.ALL,
            orphanRemoval = true,
            fetch = FetchType.LAZY
    )
    @Builder.Default
    private List<LigneCommande> lignes = new ArrayList<>();

    @OneToOne(
            mappedBy = "commande",
            cascade = CascadeType.ALL,
            fetch = FetchType.EAGER
    )
    private Paiement paiement;
}