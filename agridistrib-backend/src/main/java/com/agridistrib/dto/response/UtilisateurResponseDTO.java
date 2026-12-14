package com.agridistrib.dto.response;

import com.agridistrib.entity.enums.Role;
import java.time.LocalDateTime;
import java.util.UUID;

/**
 * DTO de réponse pour les données d'un utilisateur.
 *
 * Ce record est retourné par tous les endpoints qui exposent
 * un profil utilisateur. Le mot de passe n'est JAMAIS inclus.
 *
 * Utilisé par :
 *   - GET /api/utilisateurs/{id}
 *   - GET /api/utilisateurs/me
 *   - Imbriqué dans AgriculteurResponseDTO, DistributeurResponseDTO
 */
public record UtilisateurResponseDTO(
        UUID id,
        String nom,
        String prenom,
        String email,
        String telephone,
        Role role,
        String region,
        boolean actif,
        LocalDateTime createdAt
) {}