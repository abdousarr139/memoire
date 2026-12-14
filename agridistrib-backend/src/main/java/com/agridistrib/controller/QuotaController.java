package com.agridistrib.controller;

import com.agridistrib.dto.request.QuotaRequestDTO;
import com.agridistrib.dto.response.QuotaResponseDTO;
import com.agridistrib.entity.enums.StatutQuota;
import com.agridistrib.service.QuotaService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

/**
 * Controller gérant les quotas d'intrants par saison agricole.
 *
 * Accès :
 *   - ADMIN       : attribution, modification, suppression, vue globale
 *   - DISTRIBUTEUR : vue des quotas pour valider une livraison
 *   - AGRICULTEUR  : vue de ses propres quotas uniquement
 */
@RestController
@RequestMapping("/api/quotas")
@RequiredArgsConstructor
@Tag(name = "Quotas", description = "Attribution et suivi des quotas d'intrants")
@SecurityRequirement(name = "bearerAuth")
public class QuotaController {

    private final QuotaService quotaService;

    /**
     * Attribue un quota à un agriculteur pour une saison (ADMIN).
     *
     * Retourne HTTP 201 Created car on crée une nouvelle ressource.
     */
    @PostMapping
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Attribuer un quota (ADMIN)")
    public ResponseEntity<QuotaResponseDTO> attribuer(
            @Valid @RequestBody QuotaRequestDTO dto
    ) {
        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(quotaService.attribuer(dto));
    }

    /**
     * Liste tous les quotas d'une saison avec pagination.
     *
     * Exemple : GET /api/quotas/saison/2025-HIVERNAGE?page=0&size=50
     */
    @GetMapping("/saison/{saison}")
    @PreAuthorize("hasAnyRole('ADMIN', 'DISTRIBUTEUR')")
    @Operation(summary = "Quotas d'une saison agricole")
    public ResponseEntity<Page<QuotaResponseDTO>> parSaison(
            @PathVariable String saison,
            @PageableDefault(size = 50) Pageable pageable
    ) {
        return ResponseEntity.ok(quotaService.listerParSaison(saison, pageable));
    }

    /**
     * Liste les quotas d'un agriculteur spécifique.
     *
     * Utilisé par :
     *   - L'agriculteur lui-même pour voir son historique
     *   - Le distributeur pour vérifier le quota avant une livraison
     *   - L'ADMIN pour superviser un agriculteur précis
     */
    @GetMapping("/agriculteur/{agriculteurId}")
    @PreAuthorize("hasAnyRole('ADMIN', 'DISTRIBUTEUR', 'AGRICULTEUR')")
    @Operation(summary = "Quotas d'un agriculteur")
    public ResponseEntity<Page<QuotaResponseDTO>> parAgriculteur(
            @PathVariable UUID agriculteurId,
            @PageableDefault(size = 20) Pageable pageable
    ) {
        return ResponseEntity.ok(
                quotaService.listerParAgriculteur(agriculteurId, pageable)
        );
    }

    /**
     * Modifie le statut d'un quota (ADMIN / DISTRIBUTEUR).
     *
     * PATCH sur un seul champ : le statut.
     * Exemple : PATCH /api/quotas/{id}/statut?statut=EXPIRE
     */
    @PatchMapping("/{id}/statut")
    @PreAuthorize("hasAnyRole('ADMIN', 'DISTRIBUTEUR')")
    @Operation(summary = "Changer le statut d'un quota")
    public ResponseEntity<QuotaResponseDTO> changerStatut(
            @PathVariable UUID id,
            @RequestParam StatutQuota statut
    ) {
        return ResponseEntity.ok(quotaService.changerStatut(id, statut));
    }

    /**
     * Supprime un quota (ADMIN uniquement).
     *
     * HTTP 204 No Content : convention REST pour une suppression réussie
     * (pas de corps dans la réponse).
     *
     * ATTENTION : ne pas supprimer un quota qui a déjà des distributions.
     * Cette vérification est à ajouter dans le Service en production.
     */
    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Supprimer un quota (ADMIN)")
    public ResponseEntity<Void> supprimer(@PathVariable UUID id) {
        quotaService.changerStatut(id, StatutQuota.EXPIRE); // Archive plutôt que suppression physique
        return ResponseEntity.noContent().build();
    }
}