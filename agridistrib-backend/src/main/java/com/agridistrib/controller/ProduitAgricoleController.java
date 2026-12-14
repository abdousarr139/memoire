package com.agridistrib.controller;

import com.agridistrib.dto.request.ProduitAgricoleRequestDTO;
import com.agridistrib.dto.response.ProduitAgricoleResponseDTO;
import com.agridistrib.entity.Utilisateur;
import com.agridistrib.service.ProduitAgricoleService;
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
 * Controller gérant la marketplace de produits agricoles.
 *
 * Points importants :
 *   - Les GET (catalogue, détail, recherche) sont PUBLICS (pas de JWT)
 *     → SecurityConfig : .requestMatchers("GET", "/api/produits/**").permitAll()
 *   - Les POST/PUT/DELETE nécessitent le rôle AGRICULTEUR
 *   - L'ADMIN peut suspendre n'importe quelle annonce
 */
@RestController
@RequestMapping("/api/produits")
@RequiredArgsConstructor
@Tag(name = "Marketplace", description = "Catalogue et vente de produits agricoles")
public class ProduitAgricoleController {

    private final ProduitAgricoleService produitService;

    /**
     * Catalogue public : tous les produits disponibles.
     *
     * Endpoint PUBLIC — pas de JWT requis.
     * Supporte le tri : ?sort=prixUnitaire,asc ou ?sort=datePublication,desc
     */
    @GetMapping
    @Operation(summary = "Catalogue public des produits disponibles")
    public ResponseEntity<Page<ProduitAgricoleResponseDTO>> catalogue(
            @PageableDefault(size = 20, sort = "datePublication") Pageable pageable
    ) {
        return ResponseEntity.ok(produitService.listerCatalogue(pageable));
    }

    /**
     * Catalogue filtré par catégorie.
     *
     * Endpoint PUBLIC.
     * Exemple : GET /api/produits/categorie/Céréales
     */
    @GetMapping("/categorie/{categorie}")
    @Operation(summary = "Produits par catégorie")
    public ResponseEntity<Page<ProduitAgricoleResponseDTO>> parCategorie(
            @PathVariable String categorie,
            @PageableDefault(size = 20) Pageable pageable
    ) {
        return ResponseEntity.ok(produitService.listerParCategorie(categorie, pageable));
    }

    /**
     * Recherche full-text dans les produits disponibles.
     *
     * Endpoint PUBLIC.
     * Exemple : GET /api/produits/recherche?q=arachide
     */
    @GetMapping("/recherche")
    @Operation(summary = "Recherche de produits par mot-clé")
    public ResponseEntity<Page<ProduitAgricoleResponseDTO>> rechercher(
            @RequestParam String q,
            @PageableDefault(size = 20) Pageable pageable
    ) {
        return ResponseEntity.ok(produitService.rechercher(q, pageable));
    }

    /**
     * Détail d'un produit spécifique.
     * Endpoint PUBLIC — accessible sans JWT.
     */
    @GetMapping("/{id}")
    @Operation(summary = "Détail d'un produit")
    public ResponseEntity<ProduitAgricoleResponseDTO> detail(@PathVariable UUID id) {
        return ResponseEntity.ok(
                produitService.trouverParId(id)
        );
    }

    /**
     * Publie une nouvelle annonce sur la marketplace.
     *
     * Nécessite le rôle AGRICULTEUR + dossier VERIFIE (vérifié dans le Service).
     * L'agriculteurId est extrait du JWT, jamais fourni par le client.
     */
    @PostMapping
    @PreAuthorize("hasRole('AGRICULTEUR')")
    @SecurityRequirement(name = "bearerAuth")
    @Operation(summary = "Publier une annonce (AGRICULTEUR vérifié)")
    public ResponseEntity<ProduitAgricoleResponseDTO> publier(
            @Valid @RequestBody ProduitAgricoleRequestDTO dto,
            @AuthenticationPrincipal Utilisateur utilisateur
    ) {
        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(produitService.publier(dto, utilisateur.getId()));
    }

    /**
     * Modifie une annonce existante.
     *
     * Seul le propriétaire de l'annonce peut la modifier.
     * La vérification est faite dans ProduitAgricoleService.modifier().
     */
    @PutMapping("/{id}")
    @PreAuthorize("hasRole('AGRICULTEUR')")
    @SecurityRequirement(name = "bearerAuth")
    @Operation(summary = "Modifier une annonce")
    public ResponseEntity<ProduitAgricoleResponseDTO> modifier(
            @PathVariable UUID id,
            @Valid @RequestBody ProduitAgricoleRequestDTO dto,
            @AuthenticationPrincipal Utilisateur utilisateur
    ) {
        return ResponseEntity.ok(
                produitService.modifier(id, dto, utilisateur.getId())
        );
    }

    /**
     * Archive une annonce (suppression logique).
     *
     * On n'utilise pas de DELETE physique pour préserver l'historique
     * des commandes qui référencent ce produit.
     * HTTP 204 No Content : pas de corps dans la réponse.
     */
    @DeleteMapping("/{id}")
    @PreAuthorize("hasAnyRole('AGRICULTEUR', 'ADMIN')")
    @SecurityRequirement(name = "bearerAuth")
    @Operation(summary = "Archiver une annonce")
    public ResponseEntity<Void> archiver(
            @PathVariable UUID id,
            @AuthenticationPrincipal Utilisateur utilisateur
    ) {
        produitService.archiver(id, utilisateur.getId());
        return ResponseEntity.noContent().build();
    }

    /**
     * Liste les annonces d'un agriculteur spécifique (son tableau de bord).
     *
     * Endpoint PUBLIC : permet aux acheteurs de voir toutes les annonces
     * d'un même vendeur.
     */
    @GetMapping("/agriculteur/{agriculteurId}")
    @Operation(summary = "Annonces d'un agriculteur")
    public ResponseEntity<Page<ProduitAgricoleResponseDTO>> parAgriculteur(
            @PathVariable UUID agriculteurId,
            @PageableDefault(size = 20) Pageable pageable
    ) {
        return ResponseEntity.ok(
                produitService.listerParAgriculteur(agriculteurId, pageable)
        );
    }
}