package com.agridistrib.controller;

import com.agridistrib.dto.request.CommandeRequestDTO;
import com.agridistrib.dto.response.CommandeResponseDTO;
import com.agridistrib.entity.Utilisateur;
import com.agridistrib.entity.enums.Role;
import com.agridistrib.entity.enums.StatutCommande;
import com.agridistrib.service.CommandeService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

/**
 * Controller gérant les commandes sur la marketplace.
 *
 * Cycle de vie d'une commande :
 *   POST /commandes          → crée la commande (EN_ATTENTE)
 *   POST /paiements          → initie le paiement
 *   PATCH /paiements/confirmer → confirme → commande passe en CONFIRMEE
 *   PATCH /commandes/{id}/statut → EN_LIVRAISON → LIVREE
 *   DELETE /commandes/{id}/annuler → ANNULEE (avant LIVREE seulement)
 */
@RestController
@RequestMapping("/api/commandes")
@RequiredArgsConstructor
@Tag(name = "Commandes", description = "Commandes sur la marketplace agricole")
@SecurityRequirement(name = "bearerAuth")
public class CommandeController {

    private final CommandeService commandeService;

    /**
     * Passe une nouvelle commande sur la marketplace.
     *
     * Le montant total est calculé CÔTÉ SERVEUR (jamais côté client).
     * Le stock des produits est décrémenté immédiatement à la commande.
     */
    @PostMapping
    @PreAuthorize("hasRole('ACHETEUR')")
    @Operation(summary = "Passer une commande")
    public ResponseEntity<CommandeResponseDTO> creer(
            @Valid @RequestBody CommandeRequestDTO dto,
            @AuthenticationPrincipal Utilisateur utilisateur
    ) {
        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(commandeService.creer(dto, utilisateur.getId()));
    }

    /**
     * Historique de commandes de l'utilisateur connecté.
     *
     * Chaque utilisateur ne voit QUE ses propres commandes.
     */
    @GetMapping("/mes-commandes")
    @PreAuthorize("isAuthenticated()")
    @Operation(summary = "Mes commandes (depuis JWT)")
    public ResponseEntity<Page<CommandeResponseDTO>> mesCommandes(
            @AuthenticationPrincipal Utilisateur utilisateur,
            @PageableDefault(size = 10, sort = "dateCommande") Pageable pageable
    ) {
        return ResponseEntity.ok(
                commandeService.listerMesCommandes(utilisateur.getId(), pageable)
        );
    }

    /**
     * Détail d'une commande.
     *
     * Un acheteur ne peut voir QUE ses propres commandes.
     * Un ADMIN peut voir toutes les commandes.
     * La vérification de propriété est dans CommandeService.trouverParId().
     */
    @GetMapping("/{id}")
    @PreAuthorize("isAuthenticated()")
    @Operation(summary = "Détail d'une commande")
    public ResponseEntity<CommandeResponseDTO> detail(
            @PathVariable UUID id,
            @AuthenticationPrincipal Utilisateur utilisateur
    ) {
        boolean isAdmin = utilisateur.getRole() == Role.ADMIN;
        return ResponseEntity.ok(
                commandeService.trouverParId(id, utilisateur.getId(), isAdmin)
        );
    }

    /**
     * Met à jour le statut d'une commande.
     *
     * Utilisé par l'agriculteur/vendeur pour confirmer ou expédier ses
     * commandes, et par l'ADMIN pour toutes. Les transitions autorisées
     * et la vérification de propriété sont dans CommandeService.changerStatut().
     */
    @PatchMapping("/{id}/statut")
    @PreAuthorize("hasAnyRole('ADMIN', 'AGRICULTEUR')")
    @Operation(summary = "Mettre à jour le statut d'une commande")
    public ResponseEntity<CommandeResponseDTO> changerStatut(
            @PathVariable UUID id,
            @RequestParam StatutCommande statut,
            @AuthenticationPrincipal Utilisateur utilisateur
    ) {
        return ResponseEntity.ok(commandeService.changerStatut(id, statut, utilisateur));
    }

    /**
     * Ventes de l'agriculteur connecté : commandes contenant ses produits.
     */
    @GetMapping("/mes-ventes")
    @PreAuthorize("hasRole('AGRICULTEUR')")
    @Operation(summary = "Mes ventes (commandes sur mes produits)")
    public ResponseEntity<Page<CommandeResponseDTO>> mesVentes(
            @AuthenticationPrincipal Utilisateur utilisateur,
            @PageableDefault(size = 10, sort = "dateCommande", direction = Sort.Direction.DESC) Pageable pageable
    ) {
        return ResponseEntity.ok(
                commandeService.listerMesVentes(utilisateur.getId(), pageable)
        );
    }

    /**
     * Annule une commande.
     *
     * PATCH (pas DELETE) car on conserve la commande en base (statut ANNULEE)
     * pour l'historique et les audits.
     */
    @PatchMapping("/{id}/annuler")
    @PreAuthorize("isAuthenticated()")
    @Operation(summary = "Annuler une commande")
    public ResponseEntity<CommandeResponseDTO> annuler(
            @PathVariable UUID id,
            @AuthenticationPrincipal Utilisateur utilisateur
    ) {
        // Vérification des droits + remise en stock dans le service
        return ResponseEntity.ok(commandeService.annuler(id, utilisateur));
    }

    /**
     * Liste toutes les commandes (ADMIN uniquement).
     *
     * Supervision globale avec filtrage par statut optionnel.
     */
    @GetMapping
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Toutes les commandes (ADMIN)")
    public ResponseEntity<Page<CommandeResponseDTO>> toutes(
            @PageableDefault(size = 20) Pageable pageable
    ) {
        return ResponseEntity.ok(commandeService.listerToutes(pageable));
    }
}