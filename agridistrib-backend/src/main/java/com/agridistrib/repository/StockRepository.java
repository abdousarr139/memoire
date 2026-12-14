package com.agridistrib.repository;

import com.agridistrib.entity.Stock;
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
 * Repository pour la gestion des stocks d'intrants chez les distributeurs.
 *
 * Contient des requêtes critiques pour :
 *   - Décrémenter le stock lors d'une distribution
 *   - Détecter les stocks en alerte (seuil critique)
 *   - Approvisionner un distributeur
 *
 * IMPORTANT : La mise à jour du stock (@Modifying) doit toujours
 * être appelée dans une transaction (@Transactional dans le Service).
 */
@Repository
public interface StockRepository extends JpaRepository<Stock, UUID> {

    /**
     * Recherche le stock d'un intrant précis chez un distributeur précis.
     *
     * Appelé avant chaque distribution pour :
     *   1. Vérifier que le stock existe
     *   2. Vérifier que la quantité disponible est suffisante
     *
     * @param distributeurId ID du distributeur
     * @param intrantId      ID de l'intrant concerné
     */
    Optional<Stock> findByDistributeurIdAndIntrantId(
        UUID distributeurId,
        UUID intrantId
    );

    /**
     * Liste tous les stocks d'un distributeur, avec les détails de l'intrant.
     *
     * JOIN FETCH sur l'intrant pour éviter les requêtes N+1 lors
     * de l'affichage du tableau de bord du distributeur.
     *
     * @param distributeurId ID du distributeur
     * @param pageable       Pagination
     */
    @Query("""
        SELECT s FROM Stock s
        JOIN FETCH s.intrant i
        WHERE s.distributeur.id = :distributeurId
        ORDER BY i.nom ASC
        """)
    Page<Stock> findByDistributeurId(
        @Param("distributeurId") UUID distributeurId,
        Pageable pageable
    );

    /**
     * Liste tous les stocks de tous les distributeurs.
     *
     * Utilisé par les administrateurs qui consultent l'inventaire global.
     * Le JOIN FETCH évite les problèmes de N+1 lors de l'affichage du tableau.
     *
     * @param pageable Pagination
     */
    @Query(value = """
        SELECT s FROM Stock s
        JOIN FETCH s.distributeur d
        JOIN FETCH s.intrant i
        ORDER BY d.codeAgence ASC, i.nom ASC
        """,
        countQuery = "SELECT COUNT(s) FROM Stock s"
    )
    Page<Stock> findAllWithDistributeurAndIntrant(Pageable pageable);

    /**
     * Récupère tous les stocks en alerte critique sur la plateforme.
     *
     * Un stock est critique quand sa quantité disponible est inférieure
     * à 10% de la quantité initiale reçue lors du dernier approvisionnement.
     *
     * Utilisé par : GET /api/stocks/alertes (ADMIN uniquement).
     *
     * La logique 10% est appliquée ici en SQL pour la performance :
     * on évite de charger TOUS les stocks en mémoire pour les filtrer en Java.
     *
     * @param pageable Pagination
     */
    @Query(value = """
        SELECT s FROM Stock s
        JOIN FETCH s.distributeur d
        JOIN FETCH s.intrant i
        WHERE s.quantiteDisponible <= (s.quantiteInitiale * 0.10)
        ORDER BY s.quantiteDisponible ASC
        """,
        countQuery = """
        SELECT COUNT(s) FROM Stock s
        WHERE s.quantiteDisponible <= (s.quantiteInitiale * 0.10)
        """)
    Page<Stock> findStocksCritiques(Pageable pageable);

    /**
     * Décrémente le stock disponible lors d'une distribution.
     *
     * @Modifying indique à Spring qu'il s'agit d'un UPDATE (pas un SELECT).
     * Doit être dans une méthode @Transactional du Service.
     *
     * La condition "AND s.quantiteDisponible >= :quantite" est une
     * sécurité supplémentaire côté base de données pour éviter
     * les stocks négatifs en cas de concurrence (deux distributions
     * simultanées sur le même stock).
     *
     * @param stockId  ID du stock à décrémenter
     * @param quantite Quantité à soustraire
     * @return Nombre de lignes mises à jour (0 si stock insuffisant)
     */
    @Modifying
    @Query("""
        UPDATE Stock s
        SET s.quantiteDisponible = s.quantiteDisponible - :quantite
        WHERE s.id = :stockId
          AND s.quantiteDisponible >= :quantite
        """)
    int decrementerStock(
        @Param("stockId") UUID stockId,
        @Param("quantite") BigDecimal quantite
    );

    /**
     * Récupère les stocks d'un intrant spécifique dans toutes les agences.
     *
     * Utilisé pour les rapports nationaux sur la disponibilité d'un intrant.
     * Exemple : "Où est disponible l'Urée 46% en ce moment ?"
     *
     * @param intrantId ID de l'intrant recherché
     */
    @Query("""
        SELECT s FROM Stock s
        JOIN FETCH s.distributeur d
        JOIN FETCH d.utilisateur u
        WHERE s.intrant.id = :intrantId
          AND s.quantiteDisponible > 0
        ORDER BY u.region ASC
        """)
    List<Stock> findDisponiblesByIntrantId(@Param("intrantId") UUID intrantId);
}
