package com.agridistrib.dto.request;

import jakarta.validation.constraints.*;
import java.math.BigDecimal;

/**
 * DTO de requête pour l'enregistrement du profil agriculteur.
 *
 * Utilisé par : POST /api/agriculteurs
 *
 * Note : le champ utilisateurId est déduit du JWT en entrée,
 * pas fourni dans le body (sécurité : évite l'usurpation d'identité).
 *
 * @param nin           Numéro d'Identification Nationale (unique)
 * @param superficieHa  Surface cultivée en hectares (>0)
 * @param typeCulture   Culture principale (ex: "Arachide, Mil")
 */
public record AgriculteurRequestDTO(

        @NotBlank(message = "Le NIN est obligatoire")
        @Size(min = 10, max = 20, message = "NIN invalide")
        String nin,

        @NotNull(message = "La superficie est obligatoire")
        @DecimalMin(value = "0.1", message = "La superficie doit être supérieure à 0.1 ha")
        @DecimalMax(value = "10000.0", message = "Superficie maximum : 10 000 ha")
        BigDecimal superficieHa,

        @Size(max = 200, message = "Description trop longue")
        String typeCulture

) {}