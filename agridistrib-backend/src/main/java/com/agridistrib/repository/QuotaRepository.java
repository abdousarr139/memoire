package com.agridistrib.repository;

import com.agridistrib.entity.Quota;
import com.agridistrib.entity.enums.StatutQuota;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Repository pour la gestion des quotas d'intrants.
 *
 * Le Quota est la pièce centrale du système de distribution :
 * il lie un agriculteur, un intrant, une saison et une quantité autorisée.
 *
 * Requêtes clés :
 *   - Vérifier qu'un quota existe avant distribution
 *   - Mettre à jour la quantité reçue après chaque livraison
 *   - Générer les rapports par saison
 */
@Repository
public interface QuotaRepository extends JpaRepository<Quota, UUID> {

    /**
     * Recherche le quota d'un agriculteur pour un intrant et une saison.
     *
     * REQUÊTE CRITIQUE : appelée systématiquement avant toute distribution
     * pour vérifier :
     *   1. Le quota existe pour cette saison
     *   2. La quantité restante est suffisante
     *
     * La contrainte d'unicité en base (agriculteur_id, intrant_id, saison)
     * garantit qu'on ne peut avoir qu'un seul quota par combinaison.
     *
     * @param agriculteurId ID de l'agriculteur
     * @param intrantId     ID de l'intrant
     * @param saison        Campagne agricole (ex: "2025-HIVERNAGE")
     */
    Optional<Quota> findByAgriculteurIdAndIntrantIdAndSaison(
        UUID agriculteurId,
        UUID intrantId,
        String saison
    );

    /**
     * Liste tous les quotas d'un agriculteur (toutes saisons confondues).
     *
     * Utilisé pour l'historique complet d'un agriculteur.
     * JOIN FETCH pour charger l'intrant en même temps (évite N+1).
     *
     * @param agriculteurId ID de l'agriculteur
     * @param pageable      Pagination
     */
    @Query(value = """
        SELECT q FROM Quota q
        JOIN FETCH q.intrant i
        WHERE q.agriculteur.id = :agriculteurId
        ORDER BY q.dateAttribution DESC
        """,
        countQuery = """
        SELECT COUNT(q) FROM Quota q
        WHERE q.agriculteur.id = :agriculteurId
        """)
    Page<Quota> findByAgriculteurId(
        @Param("agriculteurId") UUID agriculteurId,
        Pageable pageable
    );

    /**
     * Liste tous les quotas d'une saison agricole (paginé).
     *
     * Utilisé par l'ADMIN pour superviser une campagne complète.
     * Charge agriculteur + utilisateur + intrant en une seule requête.
     *
     * @param saison   Campagne (ex: "2025-HIVERNAGE")
     * @param pageable Pagination
     */
    @Query(value = """
        SELECT q FROM Quota q
        JOIN FETCH q.agriculteur a
        JOIN FETCH a.utilisateur u
        JOIN FETCH q.intrant i
        WHERE q.saison = :saison
        ORDER BY u.region ASC, u.nom ASC
        """,
        countQuery = """
        SELECT COUNT(q) FROM Quota q
        WHERE q.saison = :saison
        """)
    Page<Quota> findBySaison(
        @Param("saison") String saison,
        Pageable pageable
    );

    /**
     * Liste les quotas d'une saison avec un statut précis.
     *
     * Permet de voir les quotas non encore retirés :
     * findBySaisonAndStatut("2025-HIVERNAGE", ATTRIBUE)
     *
     * @param saison   Saison agricole
     * @param statut   Statut du quota
     * @param pageable Pagination
     */
    Page<Quota> findBySaisonAndStatut(String saison, StatutQuota statut, Pageable pageable);

    /**
     * Met à jour la quantité reçue après une livraison partielle ou complète.
     *
     * @Modifying : requête d'écriture, nécessite @Transactional dans le Service.
     *
     * La quantite passée en paramètre est la quantité livrée lors
     * de CETTE distribution (pas le total).
     * On l'ajoute à quantiteRecue pour un calcul incrémental.
     *
     * La clause "quantiteRecue + :quantite <= quantiteAllouee" est une
     * sécurité au niveau base de données (comme pour le stock) : elle
     * empêche deux distributions concurrentes sur le même quota de
     * dépasser ensemble la quantité allouée.
     *
     * @param quotaId  ID du quota à mettre à jour
     * @param quantite Quantité ajoutée lors de cette livraison
     * @return Nombre de lignes mises à jour (0 = quota dépassé par une opération concurrente)
     */
    @Modifying
    @Query("""
        UPDATE Quota q
        SET q.quantiteRecue = q.quantiteRecue + :quantite
        WHERE q.id = :quotaId
          AND q.quantiteRecue + :quantite <= q.quantiteAllouee
        """)
    int incrementerQuantiteRecue(
        @Param("quotaId") UUID quotaId,
        @Param("quantite") BigDecimal quantite
    );

    /**
     * Passe un quota de ATTRIBUE à EN_COURS (première livraison).
     *
     * Requête ciblée plutôt que save() sur l'entité : l'entité chargée
     * avant incrementerQuantiteRecue() porte encore l'ancienne quantité
     * reçue, et la sauvegarder écraserait l'incrément fait en base.
     */
    @Modifying
    @Query("""
        UPDATE Quota q
        SET q.statut = 'EN_COURS'
        WHERE q.id = :quotaId
          AND q.statut = 'ATTRIBUE'
        """)
    int passerEnCours(@Param("quotaId") UUID quotaId);

    /**
     * Marque automatiquement les quotas complets comme COMPLETE.
     *
     * Appelé après chaque distribution pour nettoyer les statuts.
     * Met à jour en une seule requête tous les quotas dont
     * quantiteRecue >= quantiteAllouee.
     *
     * @return Nombre de quotas mis à jour
     */
    @Modifying
    @Query("""
        UPDATE Quota q
        SET q.statut = 'COMPLETE'
        WHERE q.statut = 'EN_COURS'
          AND q.quantiteRecue >= q.quantiteAllouee
        """)
    int marquerQuotasCompletes();

    /**
     * Statistiques d'une saison : total alloué et total distribué.
     *
     * Retourne un tableau Object[] : [totalAlloue, totalDistribue]
     * Utilisé dans les rapports nationaux par saison.
     *
     * @param saison Saison agricole
     */
    @Query("""
        SELECT SUM(q.quantiteAllouee), SUM(q.quantiteRecue)
        FROM Quota q
        WHERE q.saison = :saison
        """)
    List<Object[]> statistiquesBySaison(@Param("saison") String saison);

    /**
     * Compte les quotas non retirés (ATTRIBUE) pour une saison.
     *
     * Alerte l'ADMIN sur les bénéficiaires qui n'ont pas encore
     * retiré leurs intrants avant la fin de campagne.
     *
     * @param saison Saison agricole
     */
    long countBySaisonAndStatut(String saison, StatutQuota statut);
}
