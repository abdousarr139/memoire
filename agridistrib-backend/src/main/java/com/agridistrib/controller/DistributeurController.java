package com.agridistrib.controller;

import com.agridistrib.dto.request.DistributeurRequestDTO;
import com.agridistrib.dto.response.DistributeurResponseDTO;
import com.agridistrib.entity.Utilisateur;
import com.agridistrib.service.DistributeurService;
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
 * Controller gérant les profils distributeurs.
 *
 * Symétrique à AgriculteurController : un compte DISTRIBUTEUR est d'abord
 * créé par un ADMIN (POST /api/admin/users/distributeur), puis le
 * distributeur enregistre lui-même son profil (code agence, zone couverte)
 * ici — sans cette étape, les endpoints de stocks/distributions échouent
 * avec "Aucun profil distributeur trouvé".
 */
@RestController
@RequestMapping("/api/distributeurs")
@RequiredArgsConstructor
@Tag(name = "Distributeurs", description = "Gestion des profils distributeurs")
@SecurityRequirement(name = "bearerAuth")
public class DistributeurController {

    private final DistributeurService distributeurService;

    /**
     * Enregistre le profil distributeur de l'utilisateur connecté.
     *
     * L'utilisateurId est extrait du JWT via @AuthenticationPrincipal,
     * jamais fourni par le client (évite l'usurpation d'identité).
     */
    @PostMapping
    @PreAuthorize("hasRole('DISTRIBUTEUR')")
    @Operation(summary = "Créer son profil distributeur")
    public ResponseEntity<DistributeurResponseDTO> creer(
            @Valid @RequestBody DistributeurRequestDTO dto,
            @AuthenticationPrincipal Utilisateur utilisateur
    ) {
        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(distributeurService.creer(dto, utilisateur.getId()));
    }

    /**
     * Liste tous les distributeurs, avec filtre optionnel par zone géographique.
     *
     * Exemple : GET /api/distributeurs?zone=Thi%C3%A8s
     */
    @GetMapping
    @PreAuthorize("hasAnyRole('ADMIN', 'AGRICULTEUR')")
    @Operation(summary = "Lister les distributeurs (ADMIN / AGRICULTEUR)")
    public ResponseEntity<Page<DistributeurResponseDTO>> lister(
            @RequestParam(required = false) String zone,
            @PageableDefault(size = 20) Pageable pageable
    ) {
        return ResponseEntity.ok(distributeurService.lister(zone, pageable));
    }

    /**
     * Récupère le profil du distributeur connecté.
     */
    @GetMapping("/mon-profil")
    @PreAuthorize("hasRole('DISTRIBUTEUR')")
    @Operation(summary = "Mon profil distributeur (depuis JWT)")
    public ResponseEntity<DistributeurResponseDTO> monProfil(
            @AuthenticationPrincipal Utilisateur utilisateur
    ) {
        return ResponseEntity.ok(distributeurService.trouverParUtilisateurId(utilisateur.getId()));
    }

    /**
     * Récupère le profil complet d'un distributeur par son ID.
     */
    @GetMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN', 'DISTRIBUTEUR', 'AGRICULTEUR')")
    @Operation(summary = "Détail d'un distributeur")
    public ResponseEntity<DistributeurResponseDTO> trouverParId(@PathVariable UUID id) {
        return ResponseEntity.ok(distributeurService.trouverParId(id));
    }
}
