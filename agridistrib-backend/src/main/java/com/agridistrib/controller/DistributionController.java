package com.agridistrib.controller;

import com.agridistrib.dto.request.DistributionRequestDTO;
import com.agridistrib.dto.response.DistributionResponseDTO;
import com.agridistrib.entity.Utilisateur;
import com.agridistrib.repository.DistributeurRepository;
import com.agridistrib.service.DistributionService;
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
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

/**
 * Controller gérant la traçabilité des distributions d'intrants.
 *
 * Ce controller orchestre l'opération la plus critique du système :
 * l'enregistrement d'une livraison physique qui déclenche
 * simultanément le décrément de stock et la mise à jour du quota.
 */
@RestController
@RequestMapping("/api/distributions")
@RequiredArgsConstructor
@Tag(name = "Distributions", description = "Traçabilité des livraisons d'intrants")
@SecurityRequirement(name = "bearerAuth")
public class DistributionController {

    private final DistributionService distributionService;
    private final DistributeurRepository distributeurRepository;

    /**
     * Enregistre une livraison physique d'intrant à un agriculteur.
     *
     * Le distributeurId est TOUJOURS extrait du JWT (@AuthenticationPrincipal).
     * Le distributeur connecté ne peut enregistrer que SES propres livraisons.
     *
     * Cette opération est atomique :
     *   - Crée la distribution
     *   - Décrémente le stock du distributeur
     *   - Met à jour le quota de l'agriculteur
     * Si l'une échoue → tout est annulé (rollback PostgreSQL).
     */
    @PostMapping
    @PreAuthorize("hasRole('DISTRIBUTEUR')")
    @Operation(summary = "Enregistrer une livraison d'intrant")
    public ResponseEntity<DistributionResponseDTO> enregistrer(
            @Valid @RequestBody DistributionRequestDTO dto,
            @AuthenticationPrincipal Utilisateur utilisateur
    ) {
        // Trouver le profil distributeur de l'utilisateur connecté
        UUID distributeurId = distributeurRepository
                .findByUtilisateurId(utilisateur.getId())
                .orElseThrow(() -> new com.agridistrib.exception.ResourceNotFoundException(
                        "Aucun profil distributeur trouvé pour cet utilisateur."
                ))
                .getId();

        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(distributionService.enregistrer(dto, distributeurId));
    }

    /**
     * Historique de toutes les livraisons d'un quota précis.
     *
     * Permet de voir toutes les livraisons partielles pour un quota.
     * Exemple : un quota de 200 kg livré en 3 fois (50+100+50).
     */
    @GetMapping("/quota/{quotaId}")
    @PreAuthorize("hasAnyRole('ADMIN', 'DISTRIBUTEUR', 'AGRICULTEUR')")
    @Operation(summary = "Livraisons d'un quota")
    public ResponseEntity<Page<DistributionResponseDTO>> parQuota(
            @PathVariable UUID quotaId,
            @PageableDefault(size = 20) Pageable pageable,
            @AuthenticationPrincipal Utilisateur utilisateur
    ) {
        return ResponseEntity.ok(
                distributionService.listerParQuota(quotaId, utilisateur, pageable)
        );
    }

    /**
     * Tableau de bord du distributeur connecté : ses livraisons.
     *
     * Extrait l'ID du distributeur du JWT pour n'afficher
     * que SES livraisons, sans exposer les données des autres.
     */
    @GetMapping("/mes-distributions")
    @PreAuthorize("hasRole('DISTRIBUTEUR')")
    @Operation(summary = "Mes distributions (distributeur connecté)")
    public ResponseEntity<Page<DistributionResponseDTO>> mesDistributions(
            @AuthenticationPrincipal Utilisateur utilisateur,
            @PageableDefault(size = 20, sort = "dateDistribution") Pageable pageable
    ) {
        UUID distributeurId = distributeurRepository
                .findByUtilisateurId(utilisateur.getId())
                .orElseThrow(() -> new com.agridistrib.exception.ResourceNotFoundException(
                        "Aucun profil distributeur trouvé."
                ))
                .getId();

        return ResponseEntity.ok(
                distributionService.listerParDistributeur(distributeurId, pageable)
        );
    }

    /**
     * Toutes les distributions d'un distributeur donné (ADMIN).
     *
     * L'ADMIN peut consulter les livraisons de n'importe quel distributeur
     * pour les audits et rapports.
     */
    @GetMapping("/distributeur/{distributeurId}")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Distributions d'un distributeur (ADMIN)")
    public ResponseEntity<Page<DistributionResponseDTO>> parDistributeur(
            @PathVariable UUID distributeurId,
            @PageableDefault(size = 20) Pageable pageable
    ) {
        return ResponseEntity.ok(
                distributionService.listerParDistributeur(distributeurId, pageable)
        );
    }
}