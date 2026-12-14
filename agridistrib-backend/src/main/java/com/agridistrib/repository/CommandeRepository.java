package com.agridistrib.repository;

import com.agridistrib.entity.Commande;
import com.agridistrib.entity.enums.StatutCommande;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.UUID;

/**
 * Repository pour la gestion des commandes de la marketplace.
 *
 * Fournit les requêtes pour :
 *   - L'historique des commandes d'un acheteur
 *   - La supervision des commandes par l'ADMIN
 *   - Les rapports de ventes
 */
@Repository
public interface CommandeRepository extends JpaRepository<Commande, UUID> {

    /**
     * Commandes d'un acheteur spécifique (son historique).
     *
     * Utilisé par GET /api/commandes/mes-commandes (token JWT).
     * Charge le paiement associé en même temps pour l'affichage.
     *
     * @param acheteurId ID de l'acheteur (extrait du JWT dans le Service)
     * @param pageable   Pagination
     */
    @Query("""
        SELECT c FROM Commande c
        LEFT JOIN FETCH c.paiement p
        WHERE c.acheteur.id = :acheteurId
        ORDER BY c.dateCommande DESC
        """)
    Page<Commande> findByAcheteurId(
            @Param("acheteurId") UUID acheteurId,
            Pageable pageable
    );

    /**
     * Commandes filtrées par statut (supervision ADMIN).
     *
     * Permet à l'ADMIN de voir toutes les commandes EN_ATTENTE,
     * EN_LIVRAISON, etc.
     *
     * @param statut   Statut à filtrer
     * @param pageable Pagination
     */
    Page<Commande> findByStatut(StatutCommande statut, Pageable pageable);

    /**
     * Commandes contenant au moins un produit de l'agriculteur (ses ventes).
     * DISTINCT : une commande avec plusieurs produits du même vendeur
     * ne doit apparaître qu'une fois.
     */
    @Query(value = """
        SELECT DISTINCT c FROM Commande c
        JOIN c.lignes l
        WHERE l.produit.agriculteur.utilisateur.id = :vendeurId
        """,
        countQuery = """
        SELECT COUNT(DISTINCT c) FROM Commande c
        JOIN c.lignes l
        WHERE l.produit.agriculteur.utilisateur.id = :vendeurId
        """)
    Page<Commande> findByVendeurId(
            @Param("vendeurId") UUID vendeurId,
            Pageable pageable
    );

    /**
     * Commandes d'un acheteur filtrées par statut.
     *
     * Permet à l'acheteur de voir uniquement ses commandes actives,
     * ou uniquement l'historique des commandes livrées.
     *
     * @param acheteurId ID de l'acheteur
     * @param statut     Statut à filtrer
     * @param pageable   Pagination
     */
    Page<Commande> findByAcheteurIdAndStatut(
            UUID acheteurId,
            StatutCommande statut,
            Pageable pageable
    );

    /**
     * Chiffre d'affaires total sur une période (rapport ventes).
     *
     * SUM du montant des commandes dont le paiement est REUSSI.
     * Utilisé dans les rapports financiers de la marketplace.
     *
     * @param debut Date de début de période
     * @param fin   Date de fin de période
     */
    @Query("""
        SELECT SUM(c.montantTotal)
        FROM Commande c
        JOIN c.paiement p
        WHERE p.statut = 'REUSSI'
          AND c.dateCommande BETWEEN :debut AND :fin
        """)
    Double chiffreAffairesBySuivantPeriode(
            @Param("debut") LocalDateTime debut,
            @Param("fin") LocalDateTime fin
    );

    /**
     * Nombre de commandes par statut pour le tableau de bord ADMIN.
     *
     * Retourne Object[] : [statut, count]
     */
    @Query("""
        SELECT c.statut, COUNT(c)
        FROM Commande c
        GROUP BY c.statut
        """)
    java.util.List<Object[]> countByStatut();
}