package com.agridistrib.dto.request;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;

/**
 * DTO de requête pour la connexion.
 *
 * Utilisé par : POST /api/auth/login
 * Retourne : un JWT dans la réponse si les credentials sont valides.
 */
public record LoginRequestDTO(

        @NotBlank(message = "L'email est obligatoire")
        @Email(message = "Format d'email invalide")
        String email,

        @NotBlank(message = "Le mot de passe est obligatoire")
        String motDePasse

) {}