package com.agridistrib.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * DTO de requête pour l'enregistrement du profil distributeur.
 *
 * Utilisé par : POST /api/distributeurs
 *
 * Note : le champ utilisateurId est déduit du JWT en entrée,
 * pas fourni dans le body (sécurité : évite l'usurpation d'identité).
 * Symétrique à AgriculteurRequestDTO.
 *
 * @param codeAgence   Code unique de l'agence (ex: "DKR-0042")
 * @param zoneCouverte Description de la zone géographique couverte
 */
public record DistributeurRequestDTO(

        @NotBlank(message = "Le code agence est obligatoire")
        @Size(max = 20, message = "Code agence trop long (max 20 caractères)")
        String codeAgence,

        @Size(max = 300, message = "Description de zone trop longue")
        String zoneCouverte

) {}
