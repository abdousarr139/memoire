package com.agridistrib.repository;

import com.agridistrib.entity.Paiement;
import com.agridistrib.entity.enums.StatutPaiement;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Repository pour la gestion des paiements.
 *
 * Fournit les requêtes pour :
 *   - Récupérer le paiement d'une commande
 *   - Vérifier l'idempotence (référence unique Wave/Orange Money)
 *   - Générer les rapports financiers
 */
@Repository
public interface PaiementRepository extends JpaRepository<Paiement, UUID> {

    /**
     * Recherche le paiement d'une commande.
     *
     * Relation OneToOne : une commande a au plus un paiement.
     * Retourne Optional.empty() si la commande n'est pas encore payée.
     *
     * @param commandeId ID de la commande
     */
    Optional<Paiement> findByCommandeId(UUID commandeId);

    /**
     * Recherche par référence de transaction (idempotence).
     *
     * CRITIQUE pour éviter les doubles paiements :
     * Avant de créer un nouveau paiement, on vérifie que la
     * référenceTransaction retournée par Wave/Orange Money
     * n'existe pas déjà en base.
     *
     * @param referenceTransaction Référence unique de l'opérateur mobile
     */
    Optional<Paiement> findByReferenceTransaction(String referenceTransaction);

    /**
     * Vérifie si une référence de transaction existe déjà.
     * Version légère de findByReferenceTransaction() pour la vérification.
     *
     * @param referenceTransaction Référence à vérifier
     */
    boolean existsByReferenceTransaction(String referenceTransaction);

    /**
     * Liste les paiements par statut (supervision ADMIN).
     *
     * Permet de voir tous les paiements EN_ATTENTE pour les relancer,
     * ou les ECHOUE pour le support client.
     *
     * @param statut Statut du paiement
     */
    List<Paiement> findByStatut(StatutPaiement statut);

    /**
     * Total des paiements réussis par méthode de paiement.
     *
     * Rapport financier : "Répartition des paiements Wave vs Orange Money".
     * Retourne Object[] : [methode, count, somme]
     */
    @Query("""
        SELECT p.methode, COUNT(p), SUM(p.montant)
        FROM Paiement p
        WHERE p.statut = 'REUSSI'
        GROUP BY p.methode
        ORDER BY SUM(p.montant) DESC
        """)
    List<Object[]> statsParMethode();
}