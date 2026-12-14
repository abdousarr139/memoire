package com.agridistrib.controller;

import com.agridistrib.dto.request.AgriculteurRequestDTO;
import com.agridistrib.dto.response.AgriculteurResponseDTO;
import com.agridistrib.entity.Utilisateur;
import com.agridistrib.entity.enums.StatutVerification;
import com.agridistrib.service.AgriculteurService;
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
 * Controller gérant les profils agriculteurs.
 *
 * @AuthenticationPrincipal Utilisateur utilisateur :
 *   Injecte automatiquement l'utilisateur connecté depuis le SecurityContext.
 *   Spring récupère l'objet Utilisateur placé dans le contexte par JwtAuthFilter.
 *   C'est la façon propre d'accéder à l'utilisateur courant dans un Controller.
 *
 * @PreAuthorize("hasRole('ADMIN')") :
 *   Spring Security vérifie le rôle AVANT d'exécuter la méthode.
 *   Si le rôle ne correspond pas → HTTP 403 Forbidden automatiquement.
 */
@RestController
@RequestMapping("/api/agriculteurs")
@RequiredArgsConstructor
@Tag(name = "Agriculteurs", description = "Gestion des profils agriculteurs")
@SecurityRequirement(name = "bearerAuth") // Swagger : indique que le JWT est requis
public class AgriculteurController {

    private final AgriculteurService agriculteurService;

    /**
     * Enregistre le profil agriculteur de l'utilisateur connecté.
     *
     * L'utilisateurId est extrait du JWT via @AuthenticationPrincipal,
     * jamais fourni par le client (évite l'usurpation d'identité).
     */
    @PostMapping
    @PreAuthorize("hasRole('AGRICULTEUR')")
    @Operation(summary = "Créer son profil agriculteur")
    public ResponseEntity<AgriculteurResponseDTO> creer(
            @Valid @RequestBody AgriculteurRequestDTO dto,
            @AuthenticationPrincipal Utilisateur utilisateur
    ) {
        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(agriculteurService.creer(dto, utilisateur.getId()));
    }

    /**
     * Liste tous les agriculteurs avec filtres optionnels.
     *
     * @PageableDefault : définit la pagination par défaut si le client
     * ne précise pas de paramètres. Ici : page 0, 20 éléments par page.
     *
     * Paramètres de requête acceptés :
     *   GET /api/agriculteurs?page=0&size=20&sort=createdAt,desc
     *   GET /api/agriculteurs?region=Dakar&statut=VERIFIE
     */
    @GetMapping
    @PreAuthorize("hasAnyRole('ADMIN', 'DISTRIBUTEUR')")
    @Operation(summary = "Lister les agriculteurs (ADMIN / DISTRIBUTEUR)")
    public ResponseEntity<Page<AgriculteurResponseDTO>> lister(
            @RequestParam(required = false) String region,
            @RequestParam(required = false) StatutVerification statut,
            @PageableDefault(size = 20, sort = "createdAt") Pageable pageable
    ) {
        return ResponseEntity.ok(
                agriculteurService.lister(region, statut, pageable)
        );
    }

    /**
     * Récupère le profil de l'agriculteur connecté.
     *
     * Utilisé par l'agriculteur pour voir son propre tableau de bord.
     * L'ID vient du JWT, pas de l'URL.
     */
    @GetMapping("/mon-profil")
    @PreAuthorize("hasRole('AGRICULTEUR')")
    @Operation(summary = "Mon profil agriculteur (depuis JWT)")
    public ResponseEntity<AgriculteurResponseDTO> monProfil(
            @AuthenticationPrincipal Utilisateur utilisateur
    ) {
        return ResponseEntity.ok(
                agriculteurService.trouverParUtilisateurId(utilisateur.getId())
        );
    }

    /**
     * Récupère le profil complet d'un agriculteur par son ID.
     */
    @GetMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN', 'DISTRIBUTEUR', 'AGRICULTEUR')")
    @Operation(summary = "Détail d'un agriculteur")
    public ResponseEntity<AgriculteurResponseDTO> trouverParId(
            @PathVariable UUID id
    ) {
        return ResponseEntity.ok(agriculteurService.trouverParId(id));
    }


    /**
     * Modifie le profil d'un agriculteur.
     *
     * Un agriculteur peut modifier son propre profil.
     * L'ADMIN peut modifier n'importe quel profil.
     * La vérification de propriété est faite dans le Service.
     */
    @PutMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN', 'AGRICULTEUR')")
    @Operation(summary = "Modifier un profil agriculteur")
    public ResponseEntity<AgriculteurResponseDTO> modifier(
            @PathVariable UUID id,
            @Valid @RequestBody AgriculteurRequestDTO dto,
            @AuthenticationPrincipal Utilisateur utilisateur
    ) {
        return ResponseEntity.ok(
                agriculteurService.modifier(id, dto, utilisateur.getId())
        );
    }

    /**
     * Change le statut de vérification d'un dossier (ADMIN uniquement).
     *
     * PATCH est utilisé (pas PUT) car on ne modifie qu'un seul champ.
     * Convention REST : PUT = remplacement complet, PATCH = modification partielle.
     *
     * Exemple : PATCH /api/agriculteurs/{id}/verifier?statut=VERIFIE
     */
    @PatchMapping("/{id}/verifier")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Vérifier/rejeter un dossier agriculteur (ADMIN)")
    public ResponseEntity<AgriculteurResponseDTO> changerStatut(
            @PathVariable UUID id,
            @RequestParam StatutVerification statut
    ) {
        return ResponseEntity.ok(
                agriculteurService.changerStatutVerification(id, statut)
        );
    }
}