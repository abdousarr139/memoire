package com.agridistrib.repository;

import com.agridistrib.entity.Utilisateur;
import com.agridistrib.entity.enums.Role;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.Optional;
import java.util.UUID;

/**
 * Repository pour la gestion des utilisateurs en base de données.
 *
 * Hérite de JpaRepository qui fournit automatiquement :
 *   - save(), findById(), findAll(), delete(), count()...
 *   - Pas besoin de les redéclarer ici.
 *
 * On ajoute uniquement les requêtes spécifiques au domaine AgriDistrib.
 *
 * Convention Spring Data JPA :
 *   Les méthodes qui commencent par findBy, existsBy, countBy
 *   sont automatiquement traduites en SQL par Spring.
 *   Exemple : findByEmail(email) → SELECT * FROM utilisateurs WHERE email = ?
 */
@Repository
public interface UtilisateurRepository extends JpaRepository<Utilisateur, UUID> {

    /**
     * Recherche un utilisateur par son email.
     *
     * USAGE CRITIQUE : appelé par UserDetailsServiceImpl pour charger
     * l'utilisateur lors de la validation du JWT à chaque requête.
     * Cette méthode doit être ultra-rapide → index sur la colonne email
     * (voir script SQL : idx_utilisateur_email).
     *
     * @param email Email de l'utilisateur
     * @return Optional.empty() si aucun compte avec cet email
     */
    Optional<Utilisateur> findByEmail(String email);

    /**
     * Vérifie si un email est déjà utilisé (inscription).
     *
     * Plus efficace que findByEmail() pour une simple vérification
     * car Spring génère un SELECT 1 au lieu de charger toute l'entité.
     *
     * @param email Email à vérifier
     * @return true si l'email existe déjà en base
     */
    boolean existsByEmail(String email);

    /**
     * Vérifie si un numéro de téléphone est déjà utilisé.
     *
     * Appelé lors de l'inscription pour éviter les doublons.
     *
     * @param telephone Numéro à vérifier
     * @return true si le téléphone existe déjà
     */
    boolean existsByTelephone(String telephone);

    /**
     * Liste tous les utilisateurs d'un rôle donné (paginé).
     *
     * Utilisé par l'ADMIN pour lister tous les agriculteurs,
     * tous les distributeurs, etc.
     *
     * Pageable permet de contrôler : numéro de page, taille, tri.
     * Exemple d'appel : findByRole(Role.AGRICULTEUR, PageRequest.of(0, 20))
     *
     * @param role     Rôle à filtrer
     * @param pageable Paramètres de pagination
     * @return Page d'utilisateurs (contient aussi le total)
     */
    Page<Utilisateur> findByRole(Role role, Pageable pageable);

    /**
     * Liste les utilisateurs d'une région donnée.
     *
     * Utilisé pour les rapports régionaux et l'affectation
     * des agriculteurs aux distributeurs locaux.
     *
     * @param region   Région administrative (ex: "Dakar", "Thiès")
     * @param pageable Pagination
     */
    Page<Utilisateur> findByRegion(String region, Pageable pageable);

    /**
     * Compte le nombre d'utilisateurs actifs par rôle.
     *
     * Utilisé dans le tableau de bord admin :
     * "Nombre d'agriculteurs enregistrés ce mois-ci"
     *
     * @param role  Rôle à compter
     * @param actif true pour compter les actifs, false les désactivés
     */
    long countByRoleAndActif(Role role, boolean actif);

    /**
     * Recherche d'utilisateurs par nom ou prénom (insensible à la casse).
     *
     * @Query JPQL custom car Spring Data ne génère pas automatiquement
     * les requêtes avec OR sur plusieurs colonnes.
     *
     * LOWER() rend la recherche insensible à la casse.
     * Le % autour du paramètre permet la recherche partielle (LIKE).
     *
     * @param motCle   Terme de recherche
     * @param pageable Pagination
     */
    @Query("""
        SELECT u FROM Utilisateur u
        WHERE LOWER(u.nom) LIKE LOWER(CONCAT('%', :motCle, '%'))
           OR LOWER(u.prenom) LIKE LOWER(CONCAT('%', :motCle, '%'))
        ORDER BY u.nom ASC
        """)
    Page<Utilisateur> rechercherParNom(
            @Param("motCle") String motCle,
            Pageable pageable
    );
}