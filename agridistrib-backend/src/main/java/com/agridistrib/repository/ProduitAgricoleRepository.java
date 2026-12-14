package com.agridistrib.repository;

import com.agridistrib.entity.ProduitAgricole;
import com.agridistrib.entity.enums.StatutProduit;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.math.BigDecimal;
import java.util.UUID;

/**
 * Repository pour la marketplace de produits agricoles.
 *
 * Fournit les requêtes de catalogue public (recherche, filtres)
 * et les mises à jour de stock lors des commandes.
 *
 * La plupart des requêtes filtrent sur statut = DISPONIBLE
 * pour ne montrer que les annonces actives aux acheteurs.
 */
@Repository
public interface ProduitAgricoleRepository extends JpaRepository<ProduitAgricole, UUID> {

    /**
     * Catalogue public : tous les produits disponibles (paginé).
     *
     * Requête de base de la marketplace, filtrée sur DISPONIBLE.
     * JOIN FETCH sur agriculteur + utilisateur pour afficher
     * le nom du vendeur et sa région sans requête supplémentaire.
     *
     * @param pageable Pagination + tri (ex: tri par date, par prix)
     */
    @Query("""
        SELECT p FROM ProduitAgricole p
        JOIN FETCH p.agriculteur a
        JOIN FETCH a.utilisateur u
        WHERE p.statut = 'DISPONIBLE'
        ORDER BY p.datePublication DESC
        """)
    Page<ProduitAgricole> findCatalogueDisponible(Pageable pageable);

    /**
     * Catalogue filtré par catégorie.
     *
     * Permet la navigation dans la marketplace par catégorie :
     * "Céréales", "Légumes", "Fruits", etc.
     *
     * @param categorie Catégorie à filtrer
     * @param pageable  Pagination
     */
    @Query("""
        SELECT p FROM ProduitAgricole p
        JOIN FETCH p.agriculteur a
        JOIN FETCH a.utilisateur u
        WHERE p.statut = 'DISPONIBLE'
          AND LOWER(p.categorie) = LOWER(:categorie)
        ORDER BY p.datePublication DESC
        """)
    Page<ProduitAgricole> findByCategorie(
            @Param("categorie") String categorie,
            Pageable pageable
    );

    /**
     * Recherche full-text dans le nom et la description des produits.
     *
     * Permet aux acheteurs de chercher par mot-clé.
     * LOWER() + LIKE pour une recherche insensible à la casse.
     *
     * NOTE : Pour de meilleures performances à grande échelle,
     * cette requête peut être remplacée par une recherche
     * PostgreSQL full-text (to_tsvector / to_tsquery).
     *
     * @param motCle   Terme de recherche
     * @param pageable Pagination
     */
    @Query("""
        SELECT p FROM ProduitAgricole p
        JOIN FETCH p.agriculteur a
        JOIN FETCH a.utilisateur u
        WHERE p.statut = 'DISPONIBLE'
          AND (
            LOWER(p.nom) LIKE LOWER(CONCAT('%', :motCle, '%'))
            OR LOWER(p.description) LIKE LOWER(CONCAT('%', :motCle, '%'))
          )
        ORDER BY p.datePublication DESC
        """)
    Page<ProduitAgricole> rechercherProduits(
            @Param("motCle") String motCle,
            Pageable pageable
    );

    /**
     * Liste les annonces publiées par un agriculteur.
     *
     * Utilisé dans le tableau de bord de l'agriculteur :
     * "Mes annonces" — tous statuts confondus (actives + archivées).
     *
     * @param agriculteurId ID de l'agriculteur
     * @param pageable      Pagination
     */
    Page<ProduitAgricole> findByAgriculteurId(UUID agriculteurId, Pageable pageable);

    /**
     * Décrémente le stock d'un produit après une commande confirmée.
     *
     * @Modifying : requête UPDATE, nécessite @Transactional dans le Service.
     *
     * La condition "quantiteDisponible >= :quantite" est une sécurité
     * contre les ventes en négatif (race condition).
     *
     * @param produitId ID du produit
     * @param quantite  Quantité commandée à soustraire
     * @return Nombre de lignes mises à jour (0 = stock insuffisant)
     */
    @Modifying
    @Query("""
        UPDATE ProduitAgricole p
        SET p.quantiteDisponible = p.quantiteDisponible - :quantite
        WHERE p.id = :produitId
          AND p.quantiteDisponible >= :quantite
        """)
    int decrementerStock(
            @Param("produitId") UUID produitId,
            @Param("quantite") BigDecimal quantite
    );

    /**
     * Passe automatiquement les produits épuisés en statut EPUISE.
     *
     * Appelé après chaque commande pour nettoyer les annonces vides.
     * Met à jour en une requête tous les produits à 0.
     *
     * @return Nombre de produits mis à jour
     */
    @Modifying
    @Query("""
        UPDATE ProduitAgricole p
        SET p.statut = 'EPUISE'
        WHERE p.statut = 'DISPONIBLE'
          AND p.quantiteDisponible <= 0
        """)
    int marquerProduitsEpuises();

    /**
     * Remet en stock une quantité (annulation d'une commande).
     * Pendant de decrementerStock() : UPDATE atomique, sans lecture préalable.
     */
    @Modifying
    @Query("""
        UPDATE ProduitAgricole p
        SET p.quantiteDisponible = p.quantiteDisponible + :quantite
        WHERE p.id = :produitId
        """)
    int incrementerStock(
            @Param("produitId") UUID produitId,
            @Param("quantite") BigDecimal quantite
    );

    /**
     * Repasse en DISPONIBLE les produits épuisés qui ont retrouvé du stock
     * (après annulation d'une commande). Les produits SUSPENDU / ARCHIVE
     * ne sont pas touchés : c'est un choix volontaire de l'agriculteur.
     */
    @Modifying
    @Query("""
        UPDATE ProduitAgricole p
        SET p.statut = 'DISPONIBLE'
        WHERE p.statut = 'EPUISE'
          AND p.quantiteDisponible > 0
        """)
    int remettreEnVenteProduitsReapprovisionnes();

    /**
     * Compte les produits disponibles par catégorie.
     *
     * Utilisé pour afficher les compteurs de la marketplace :
     * "Céréales (23)", "Légumes (15)"...
     *
     * Retourne Object[] : [categorie, count]
     */
    @Query("""
        SELECT p.categorie, COUNT(p)
        FROM ProduitAgricole p
        WHERE p.statut = 'DISPONIBLE'
        GROUP BY p.categorie
        ORDER BY COUNT(p) DESC
        """)
    java.util.List<Object[]> countByCategorie();
}