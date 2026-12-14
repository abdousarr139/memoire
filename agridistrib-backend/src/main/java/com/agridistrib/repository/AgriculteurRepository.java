package com.agridistrib.repository;

import com.agridistrib.entity.Agriculteur;
import com.agridistrib.entity.enums.StatutVerification;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.Optional;
import java.util.UUID;

/**
 * Repository pour la gestion des agriculteurs.
 *
 * Contient les requêtes nécessaires pour :
 *   - La vérification des dossiers (ADMIN)
 *   - Le filtrage géographique (par région)
 *   - Les statistiques (superficie totale, nb agriculteurs)
 *   - La recherche par NIN (identifiant national)
 */
@Repository
public interface AgriculteurRepository extends JpaRepository<Agriculteur, UUID> {

    /**
     * Recherche un agriculteur par son NIN (Numéro d'Identification Nationale).
     *
     * Utilisé lors de l'inscription pour détecter les doublons
     * et lors de la vérification manuelle par l'ADMIN.
     *
     * @param nin Numéro d'identification nationale
     */
    Optional<Agriculteur> findByNin(String nin);

    /**
     * Vérifie si un NIN est déjà enregistré.
     * Appelé avant chaque inscription pour éviter les fraudes
     * (un seul profil agriculteur par citoyen).
     */
    boolean existsByNin(String nin);

    /**
     * Recherche un agriculteur par l'ID de son utilisateur.
     *
     * Utilisé après décodage du JWT pour charger le profil agriculteur
     * de l'utilisateur connecté.
     *
     * @param utilisateurId UUID de l'utilisateur (issu du JWT)
     */
    Optional<Agriculteur> findByUtilisateurId(UUID utilisateurId);

    /**
     * Liste les agriculteurs par statut de vérification (paginé).
     *
     * Cas d'usage ADMIN :
     *   - findByStatutVerification(EN_ATTENTE) → dossiers à traiter
     *   - findByStatutVerification(VERIFIE)    → agriculteurs actifs
     *   - findByStatutVerification(REJETE)      → dossiers rejetés
     *
     * @param statut   Statut de vérification à filtrer
     * @param pageable Pagination
     */
    Page<Agriculteur> findByStatutVerification(
            StatutVerification statut,
            Pageable pageable
    );

    /**
     * Liste les agriculteurs d'une région donnée, filtrés par statut.
     *
     * Requête @Query car elle combine deux conditions sur des tables
     * joinées (agriculteur + utilisateur).
     *
     * JOIN FETCH : charge l'utilisateur en même temps pour éviter
     * les requêtes N+1 lors de la sérialisation JSON.
     *
     * @param region   Région administrative du Sénégal
     * @param statut   Statut de vérification
     * @param pageable Pagination
     */
    @Query("""
        SELECT a FROM Agriculteur a
        JOIN FETCH a.utilisateur u
        WHERE u.region = :region
          AND a.statutVerification = :statut
        ORDER BY a.createdAt DESC
        """)
    Page<Agriculteur> findByRegionAndStatut(
            @Param("region") String region,
            @Param("statut") StatutVerification statut,
            Pageable pageable
    );

    /**
     * Compte les agriculteurs par statut de vérification.
     *
     * Utilisé dans le tableau de bord admin :
     * "X dossiers en attente de vérification"
     *
     * @param statut Statut à compter
     */
    long countByStatutVerification(StatutVerification statut);

    /**
     * Calcule la superficie agricole totale enregistrée sur la plateforme.
     *
     * Utilisé dans les rapports nationaux.
     * SUM() retourne null si aucun agriculteur → Optional pour sécurité.
     */
    @Query("SELECT SUM(a.superficieHa) FROM Agriculteur a WHERE a.statutVerification = 'VERIFIE'")
    Optional<Double> calculerSuperficieTotaleVerifiee();

    /**
     * Liste les agriculteurs vérifiés d'une région, avec leur utilisateur.
     *
     * Version simplifiée sans filtre statut, pour les distributeurs
     * qui cherchent les agriculteurs de leur zone.
     *
     * @param region   Région à filtrer
     * @param pageable Pagination
     */
    @Query("""
        SELECT a FROM Agriculteur a
        JOIN FETCH a.utilisateur u
        WHERE u.region = :region
          AND a.statutVerification = 'VERIFIE'
        ORDER BY u.nom ASC
        """)
    Page<Agriculteur> findVerifiesByRegion(
            @Param("region") String region,
            Pageable pageable
    );
}