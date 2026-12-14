package com.agridistrib.dto.request;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/**
 * DTO de requête pour l'inscription d'un nouvel utilisateur.
 *
 * Utilisé par : POST /api/auth/register
 *
 * Principe DTO : on n'expose jamais l'entité Utilisateur directement
 * dans le controller pour éviter la surexposition de données
 * sensibles (mot de passe, statut actif...).
 *
 * @param nom          Nom de famille (2-100 caractères)
 * @param prenom       Prénom(s) (2-100 caractères)
 * @param email        Email valide, sera l'identifiant de connexion
 * @param telephone    Numéro sénégalais (format 7X XXX XX XX)
 * @param motDePasse   Mot de passe en clair (sera hashé dans le service)
 * @param role         Rôle demandé (AGRICULTEUR, ACHETEUR, DISTRIBUTEUR)
 * @param region       Région administrative du Sénégal
 */
public record RegisterRequestDTO(

        @NotBlank(message = "Le nom est obligatoire")
        @Size(min = 2, max = 100, message = "Le nom doit contenir entre 2 et 100 caractères")
        String nom,

        @NotBlank(message = "Le prénom est obligatoire")
        @Size(min = 2, max = 100, message = "Le prénom doit contenir entre 2 et 100 caractères")
        String prenom,

        @NotBlank(message = "L'email est obligatoire")
        @Email(message = "Format d'email invalide")
        String email,

        @NotBlank(message = "Le téléphone est obligatoire")
        @Pattern(
                regexp = "^(7[0-8])[0-9]{7}$",
                message = "Numéro sénégalais invalide (format : 7X XXX XX XX sans espaces)"
        )
        String telephone,

        @NotBlank(message = "Le mot de passe est obligatoire")
        @Size(min = 8, message = "Le mot de passe doit contenir au moins 8 caractères")
        String motDePasse,

        @NotBlank(message = "Le rôle est obligatoire")
        String role,

        String region

) {}