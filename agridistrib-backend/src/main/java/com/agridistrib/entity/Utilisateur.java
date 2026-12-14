package com.agridistrib.entity;

import com.agridistrib.entity.enums.Role;
import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;

import java.time.LocalDateTime;
import java.util.Collection;
import java.util.List;
import java.util.UUID;

/**
 * Entité représentant un utilisateur de la plateforme AgriDistrib.
 *
 * Cette classe implémente {@link UserDetails} de Spring Security
 * afin d'être utilisée directement dans le mécanisme d'authentification JWT
 * sans couche de transformation supplémentaire.
 *
 * Pattern d'héritage : Utilisateur est la table centrale.
 * Les spécialisations (Agriculteur, Distributeur) ont leur propre table
 * reliée par une clé étrangère (stratégie TABLE_PER_CLASS évitée
 * au profit d'une relation OneToOne explicite pour la lisibilité SQL).
 *
 * Champs d'audit (createdAt, updatedAt) sont gérés automatiquement
 * par Hibernate via les annotations @CreationTimestamp / @UpdateTimestamp.
 */
@Entity
@Table(
    name = "utilisateurs",
    uniqueConstraints = {
        @UniqueConstraint(name = "uk_utilisateur_email", columnNames = "email"),
        @UniqueConstraint(name = "uk_utilisateur_telephone", columnNames = "telephone")
    }
)
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Utilisateur implements UserDetails {

    /**
     * Identifiant unique généré automatiquement.
     * UUID choisi à la place d'un Long auto-increment pour éviter
     * l'énumération d'IDs en production (sécurité).
     */
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(name = "id", updatable = false, nullable = false)
    private UUID id;

    /** Nom de famille de l'utilisateur. Obligatoire. */
    @Column(name = "nom", nullable = false, length = 100)
    private String nom;

    /** Prénom(s) de l'utilisateur. Obligatoire. */
    @Column(name = "prenom", nullable = false, length = 100)
    private String prenom;

    /**
     * Email utilisé comme identifiant de connexion.
     * Contrainte d'unicité définie au niveau de la table (voir @UniqueConstraints).
     */
    @Column(name = "email", nullable = false, length = 150)
    private String email;

    /**
     * Numéro de téléphone sénégalais (format : 77XXXXXXX).
     * Utilisé pour les paiements mobiles et les notifications SMS.
     */
    @Column(name = "telephone", nullable = false, length = 20)
    private String telephone;

    /**
     * Mot de passe hashé avec BCrypt.
     * JAMAIS stocké en clair. Le hachage est effectué dans le service
     * avant la persistance.
     */
    @JsonIgnore
    @Column(name = "mot_de_passe", nullable = false)
    private String motDePasse;

    /**
     * Région administrative du Sénégal (ex: Dakar, Thiès, Kaolack...).
     * Utilisé pour le filtrage géographique des quotas et des produits.
     */
    @Column(name = "region", length = 100)
    private String region;

    /**
     * Rôle unique de l'utilisateur, stocké comme String en base
     * (plus lisible dans PostgreSQL que le code ordinal).
     */
    @Enumerated(EnumType.STRING)
    @Column(name = "role", nullable = false, length = 30)
    private Role role;

    /**
     * Indique si le compte est actif.
     * Un compte désactivé ne peut pas se connecter
     * même avec des credentials valides.
     */
    @Column(name = "actif", nullable = false)
    @Builder.Default
    private boolean actif = true;

    /** Date de création du compte. Gérée automatiquement par Hibernate. */
    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    /** Date de dernière modification. Gérée automatiquement par Hibernate. */
    @UpdateTimestamp
    @Column(name = "updated_at")
    private LocalDateTime updatedAt;

    // -------------------------------------------------------------------------
    // Implémentation de UserDetails (Spring Security)
    // -------------------------------------------------------------------------

    /**
     * Retourne les autorités Spring Security à partir du rôle.
     * Convention : préfixe "ROLE_" requis par Spring Security
     * pour @PreAuthorize("hasRole('ADMIN')").
     */
    @Override
    public Collection<? extends GrantedAuthority> getAuthorities() {
        return List.of(new SimpleGrantedAuthority("ROLE_" + role.name()));
    }

    /** L'email est utilisé comme username pour l'authentification JWT. */
    @Override
    public String getUsername() {
        return email;
    }

    /** Le mot de passe BCrypt stocké en base. */
    @JsonIgnore
    @Override
    public String getPassword() {
        return motDePasse;
    }

    /** Le compte n'expire jamais (géré par le champ 'actif'). */
    @Override
    public boolean isAccountNonExpired() {
        return true;
    }

    /** Pas de mécanisme de verrouillage pour l'instant. */
    @Override
    public boolean isAccountNonLocked() {
        return true;
    }

    /** Les credentials n'expirent pas. */
    @Override
    public boolean isCredentialsNonExpired() {
        return true;
    }

    /** Délègue au champ 'actif'. */
    @Override
    public boolean isEnabled() {
        return actif;
    }
}
