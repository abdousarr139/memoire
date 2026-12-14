package com.agridistrib.dto.response;

import com.agridistrib.entity.enums.StatutVerification;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.UUID;

/**
 * DTO de réponse pour un profil agriculteur.
 * Inclut le profil utilisateur imbriqué (sans mot de passe).
 */
public record AgriculteurResponseDTO(
        UUID id,
        UtilisateurResponseDTO utilisateur,
        String nin,
        BigDecimal superficieHa,
        String typeCulture,
        StatutVerification statutVerification,
        LocalDateTime createdAt
) {}