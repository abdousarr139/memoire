package com.agridistrib.repository;

import com.agridistrib.entity.Distribution;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

/**
 * Repository pour la traçabilité des distributions d'intrants.
 *
 * Une Distribution est un enregistrement IMMUABLE d'une livraison physique.
 * Ce repository est principalement en lecture pour les rapports et audits.
 *
 * Toutes les requêtes chargent les données liées en JOIN FETCH
 * pour éviter les N+1 lors de la génération des rapports.
 */
@Repository
public interface DistributionRepository extends JpaRepository<Distribution, UUID> {

    /**
     * Toutes les distributions effectuées dans le cadre d'un quota.
     *
     * Permet de voir l'historique complet des livraisons partielles
     * pour un quota donné.
     *
     * @param quotaId  ID du quota
     * @param pageable Pagination
     */
    @Query("""
        SELECT d FROM Distribution d
        JOIN FETCH d.quota q
        JOIN FETCH q.agriculteur a
        JOIN FETCH a.utilisateur u
        WHERE d.quota.id = :quotaId
        ORDER BY d.dateDistribution DESC
        """)
    Page<Distribution> findByQuotaId(
            @Param("quotaId") UUID quotaId,
            Pageable pageable
    );

    /**
     * Toutes les distributions effectuées par un distributeur.
     *
     * Tableau de bord du distributeur : "Mes livraisons du jour / mois".
     * Chargement complet pour affichage sans requêtes supplémentaires.
     *
     * @param distributeurId ID du distributeur
     * @param pageable       Pagination
     */
    @Query("""
        SELECT d FROM Distribution d
        JOIN FETCH d.quota q
        JOIN FETCH q.agriculteur a
        JOIN FETCH a.utilisateur u
        JOIN FETCH q.intrant i
        WHERE d.distributeur.id = :distributeurId
        ORDER BY d.dateDistribution DESC
        """)
    Page<Distribution> findByDistributeurId(
            @Param("distributeurId") UUID distributeurId,
            Pageable pageable
    );

    /**
     * Distributions dans une plage de dates (pour les rapports périodiques).
     *
     * Utilisé pour générer les rapports mensuels ou par campagne.
     * Exemple : rapport "mois de juin 2025".
     *
     * @param debut    Date de début (incluse)
     * @param fin      Date de fin (incluse)
     * @param pageable Pagination
     */
    @Query("""
        SELECT d FROM Distribution d
        JOIN FETCH d.distributeur dist
        JOIN FETCH d.quota q
        JOIN FETCH q.intrant i
        JOIN FETCH q.agriculteur a
        JOIN FETCH a.utilisateur u
        WHERE d.dateDistribution BETWEEN :debut AND :fin
        ORDER BY d.dateDistribution DESC
        """)
    Page<Distribution> findByPeriode(
            @Param("debut") LocalDateTime debut,
            @Param("fin") LocalDateTime fin,
            Pageable pageable
    );

    /**
     * Quantité totale distribuée pour un intrant sur une saison.
     *
     * Utilisé dans les rapports : "Total engrais distribués - Hivernage 2025".
     *
     * @param intrantId ID de l'intrant
     * @param saison    Saison agricole
     */
    @Query("""
        SELECT SUM(d.quantiteDistribuee)
        FROM Distribution d
        WHERE d.quota.intrant.id = :intrantId
          AND d.quota.saison = :saison
        """)
    Double totalDistribueBySaisonAndIntrant(
            @Param("intrantId") UUID intrantId,
            @Param("saison") String saison
    );

    /**
     * Vérifie si une référence de bon de livraison existe déjà.
     *
     * Évite les doublons de saisie lors de l'enregistrement
     * d'une distribution avec un numéro de bon papier.
     *
     * @param reference Référence du bon papier
     */
    boolean existsByReference(String reference);
}