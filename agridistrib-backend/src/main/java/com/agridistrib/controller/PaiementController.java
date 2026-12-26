package com.agridistrib.controller;

import com.agridistrib.dto.response.PaiementResponseDTO;
import com.agridistrib.entity.Utilisateur;
import com.agridistrib.entity.enums.MethodePaiement;
import com.agridistrib.service.PaiementService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

/**
 * Controller gérant les transactions de paiement.
 *
 * Flux standard :
 *   1. POST /api/paiements?commandeId=...&methode=WAVE
 *      → Crée le paiement EN_ATTENTE
 *   2. L'acheteur paie sur l'app Wave/OM et récupère la référence
 *   3. PATCH /api/paiements/{id}/confirmer?reference=WAVE-TXN-123
 *      → Confirme le paiement → commande passe en CONFIRMEE
 */
@RestController
@RequestMapping("/api/paiements")
@RequiredArgsConstructor
@Tag(name = "Paiements", description = "Gestion des transactions Wave, Orange Money, etc.")
@SecurityRequirement(name = "bearerAuth")
public class PaiementController {

    private final PaiementService paiementService;

    /**
     * Initie un paiement pour une commande.
     *
     * @param commandeId ID de la commande à payer
     * @param methode    Méthode choisie : WAVE, ORANGE_MONEY, FREE_MONEY...
     */
    @PostMapping
    @PreAuthorize("hasRole('ACHETEUR')")
    @Operation(summary = "Initier un paiement")
    public ResponseEntity<PaiementResponseDTO> initier(
            @RequestParam UUID commandeId,
            @RequestParam MethodePaiement methode,
            @AuthenticationPrincipal Utilisateur utilisateur
    ) {
        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(paiementService.initier(commandeId, methode, utilisateur.getId()));
    }

    /**
     * Confirme un paiement après validation de l'opérateur mobile.
     *
     * Cet endpoint peut être appelé :
     *   - Par l'acheteur manuellement avec sa référence Wave/OM
     *   - Par un webhook de l'opérateur (sans JWT, à sécuriser par IP ou signature)
     *
     * Idempotent : un double appel avec la même référence retourne
     * le paiement existant sans créer de doublon.
     *
     * @param id        ID du paiement à confirmer
     * @param reference Référence de transaction retournée par l'opérateur
     */
    @PatchMapping("/{id}/confirmer")
    @PreAuthorize("hasAnyRole('ACHETEUR', 'AGRICULTEUR', 'ADMIN')")
    @Operation(summary = "Confirmer un paiement (référence de l'acheteur, ou réception des espèces par le vendeur)")
    public ResponseEntity<PaiementResponseDTO> confirmer(
            @PathVariable UUID id,
            @RequestParam(required = false) String reference,
            @AuthenticationPrincipal Utilisateur utilisateur
    ) {
        return ResponseEntity.ok(paiementService.confirmer(id, reference, utilisateur));
    }

    /**
     * Récupère le paiement associé à une commande.
     *
     * Utilisé pour afficher le statut du paiement dans le suivi de commande.
     */
    @GetMapping("/commande/{commandeId}")
    @PreAuthorize("isAuthenticated()")
    @Operation(summary = "Paiement d'une commande")
    public ResponseEntity<PaiementResponseDTO> parCommande(
            @PathVariable UUID commandeId,
            @AuthenticationPrincipal Utilisateur utilisateur
    ) {
        return ResponseEntity.ok(paiementService.trouverParCommande(commandeId, utilisateur));
    }
}