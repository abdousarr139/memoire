package com.agridistrib.dto.response;

import java.util.UUID;

/**
 * DTO de réponse pour un profil distributeur.
 * Inclut le profil utilisateur imbriqué (sans mot de passe).
 * Symétrique à AgriculteurResponseDTO.
 */
public record DistributeurResponseDTO(
        UUID id,
        UtilisateurResponseDTO utilisateur,
        String codeAgence,
        String zoneCouverte
) {}
