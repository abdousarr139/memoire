package com.agridistrib.controller;

import com.agridistrib.service.RapportService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.util.Map;

/**
 * Controller fournissant les rapports et statistiques de la plateforme.
 *
 * Tous les endpoints sont ADMIN uniquement (configuré dans SecurityConfig).
 * La logique d'agrégation est déléguée à RapportService.
 */
@RestController
@RequestMapping("/api/rapports")
@RequiredArgsConstructor
@PreAuthorize("hasRole('ADMIN')") // Sécurise TOUT le controller en une seule annotation
@Tag(name = "Rapports", description = "Tableaux de bord et statistiques (ADMIN)")
@SecurityRequirement(name = "bearerAuth")
public class RapportController {

    private final RapportService rapportService;

    /**
     * Tableau de bord global de la plateforme.
     *
     * Retourne les indicateurs clés en un seul appel :
     *   - Nombre d'agriculteurs par statut
     *   - Stocks en alerte
     *   - Commandes par statut
     *   - Chiffre d'affaires du mois en cours
     */
    @GetMapping("/dashboard")
    @Operation(summary = "Tableau de bord global")
    public ResponseEntity<Map<String, Object>> dashboard() {
        return ResponseEntity.ok(rapportService.dashboard());
    }

    /**
     * Statistiques des distributions pour une saison agricole.
     *
     * Rapport : "État de la campagne Hivernage 2025"
     * Exemple : GET /api/rapports/distributions?saison=2025-HIVERNAGE
     *
     * @param saison Saison agricole (format YYYY-SAISON)
     */
    @GetMapping("/distributions")
    @Operation(summary = "Rapport distributions par saison")
    public ResponseEntity<Map<String, Object>> distributions(
            @RequestParam String saison
    ) {
        return ResponseEntity.ok(rapportService.distributionsParSaison(saison));
    }

    /**
     * Rapport des ventes sur la marketplace pour une période donnée.
     *
     * Exemple : GET /api/rapports/ventes?debut=2025-06-01T00:00:00&fin=2025-06-30T23:59:59
     *
     * @param debut Date de début (format ISO : 2025-06-01T00:00:00)
     * @param fin   Date de fin
     */
    @GetMapping("/ventes")
    @Operation(summary = "Rapport des ventes marketplace")
    public ResponseEntity<Map<String, Object>> ventes(
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME)
            LocalDateTime debut,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME)
            LocalDateTime fin
    ) {
        return ResponseEntity.ok(rapportService.ventes(debut, fin));
    }

    /**
     * État global des stocks sur toute la plateforme.
     */
    @GetMapping("/stocks")
    @Operation(summary = "Rapport état des stocks")
    public ResponseEntity<Map<String, Object>> stocks() {
        return ResponseEntity.ok(rapportService.stocks());
    }
}
