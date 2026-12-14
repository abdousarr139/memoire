package com.agridistrib.dto.response;

/**
 * DTO de réponse après une authentification réussie.
 *
 * Retourné par :
 *   - POST /api/auth/login
 *   - POST /api/auth/refresh-token
 *
 * @param accessToken  JWT à inclure dans le header Authorization: Bearer {token}
 * @param refreshToken Token longue durée pour renouveler l'accessToken
 * @param tokenType    Toujours "Bearer"
 * @param expiresIn    Durée de validité du JWT en secondes (ex: 3600)
 * @param utilisateur  Profil complet de l'utilisateur connecté
 */
public record AuthResponseDTO(
        String accessToken,
        String refreshToken,
        String tokenType,
        long expiresIn,
        UtilisateurResponseDTO utilisateur
) {}