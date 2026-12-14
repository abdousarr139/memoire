package com.agridistrib.repository;

import com.agridistrib.entity.Distributeur;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.Optional;
import java.util.UUID;

/**
 * Repository pour la gestion des distributeurs d'intrants.
 *
 * Un distributeur est lié à une zone géographique et gère
 * des stocks d'engrais/semences à distribuer aux agriculteurs.
 */
@Repository
public interface DistributeurRepository extends JpaRepository<Distributeur, UUID> {

    /**
     * Recherche un distributeur par l'ID de son utilisateur.
     *
     * Utilisé après décodage du JWT pour identifier quel distributeur
     * est en train d'effectuer une livraison.
     *
     * @param utilisateurId UUID de l'utilisateur connecté
     */
    Optional<Distributeur> findByUtilisateurId(UUID utilisateurId);

    /**
     * Recherche un distributeur par son code d'agence.
     *
     * Le code agence est l'identifiant officiel (ex: "DKR-0042").
     * Utilisé pour les rapports et la traçabilité papier.
     *
     * @param codeAgence Code de l'agence
     */
    Optional<Distributeur> findByCodeAgence(String codeAgence);

    /**
     * Vérifie si un code agence est déjà utilisé.
     * Appelé lors de la création d'un nouveau distributeur.
     */
    boolean existsByCodeAgence(String codeAgence);

    /**
     * Recherche les distributeurs dont la zone couvre un terme donné.
     *
     * Recherche textuelle sur la zone couverte pour trouver
     * les distributeurs d'une région ou d'une commune.
     *
     * Exemple : rechercherParZone("Thiès") retourne tous les
     * distributeurs dont la zone contient "Thiès".
     *
     * @param zone     Terme de recherche géographique
     * @param pageable Pagination
     */
    @Query("""
        SELECT d FROM Distributeur d
        JOIN FETCH d.utilisateur u
        WHERE LOWER(d.zoneCuverte) LIKE LOWER(CONCAT('%', :zone, '%'))
        ORDER BY u.nom ASC
        """)
    Page<Distributeur> rechercherParZone(
            @Param("zone") String zone,
            Pageable pageable
    );
}