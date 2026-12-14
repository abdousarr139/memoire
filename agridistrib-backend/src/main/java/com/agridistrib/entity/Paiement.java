package com.agridistrib.entity;

import com.agridistrib.entity.enums.MethodePaiement;
import com.agridistrib.entity.enums.StatutPaiement;
import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.UUID;

/**
 * Entité représentant une transaction de paiement liée à une commande.
 *
 * La plateforme supporte plusieurs méthodes de paiement adaptées
 * au contexte sénégalais (Wave, Orange Money, Free Money).
 *
 * Flux de paiement :
 *   1. POST /api/paiements → crée le paiement (statut EN_ATTENTE)
 *   2. L'opérateur mobile confirme via webhook ou l'utilisateur valide
 *   3. PATCH /api/paiements/{id}/confirmer → passe en REUSSI
 *   4. La commande associée passe automatiquement en CONFIRMEE
 *
 * La référenceTransaction est l'identifiant retourné par l'opérateur
 * mobile (ex: Wave transaction ID). Clé d'idempotence pour éviter
 * les doubles paiements.
 */
@Entity
@Table(
    name = "paiements",
    uniqueConstraints = {
        @UniqueConstraint(
            name = "uk_paiement_reference",
            columnNames = "reference_transaction"
        )
    }
)
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Paiement {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(name = "id", updatable = false, nullable = false)
    private UUID id;

    /**
     * Commande réglée par ce paiement.
     * Relation OneToOne : une commande → un paiement.
     * Le FK est dans cette table (paiements.commande_id).
     */
    @OneToOne(fetch = FetchType.LAZY)
    @JoinColumn(
        name = "commande_id",
        nullable = false,
        unique = true,
        foreignKey = @ForeignKey(name = "fk_paiement_commande")
    )
    private Commande commande;

    /** Montant payé en FCFA. Doit correspondre à commande.montantTotal. */
    @Column(name = "montant", nullable = false, precision = 14, scale = 2)
    private BigDecimal montant;

    /** Méthode de paiement choisie par l'acheteur. */
    @Enumerated(EnumType.STRING)
    @Column(name = "methode", nullable = false, length = 30)
    private MethodePaiement methode;

    /** Statut actuel de la transaction. */
    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.NAMED_ENUM)
    @Column(name = "statut", nullable = false, columnDefinition = "statut_paiement")
    @Builder.Default
    private StatutPaiement statut = StatutPaiement.EN_ATTENTE;

    /**
     * Référence unique retournée par l'opérateur mobile.
     * Utilisée pour l'idempotence et le support client.
     * Null jusqu'à confirmation par l'opérateur.
     */
    @Column(name = "reference_transaction", length = 100)
    private String referenceTransaction;

    /**
     * Horodatage de confirmation du paiement.
     * Null tant que le paiement n'est pas REUSSI.
     */
    @Column(name = "date_paiement")
    private LocalDateTime datePaiement;
}
