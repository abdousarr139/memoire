package com.agridistrib.controller;

import com.agridistrib.dto.request.IntrantRequestDTO;
import com.agridistrib.dto.response.IntrantResponseDTO;
import com.agridistrib.entity.Intrant;
import com.agridistrib.exception.ResourceNotFoundException;
import com.agridistrib.repository.IntrantRepository;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

/**
 * Controller pour le référentiel des intrants agricoles.
 *
 * Les intrants (engrais, semences, pesticides, matériel) sont gérés
 * par l'administrateur et consultés par les distributeurs et agriculteurs.
 *
 * Endpoints :
 *   GET  /api/intrants        → liste tous les intrants (ADMIN, DISTRIBUTEUR)
 *   GET  /api/intrants/{id}   → détail d'un intrant
 *   POST /api/intrants        → créer un intrant (ADMIN)
 *   PUT  /api/intrants/{id}   → modifier un intrant (ADMIN)
 */
@RestController
@RequestMapping("/api/intrants")
@RequiredArgsConstructor
@Tag(name = "Intrants", description = "Référentiel des intrants agricoles")
public class IntrantController {

    private final IntrantRepository intrantRepository;

    /**
     * Liste tous les intrants disponibles sur la plateforme.
     *
     * Endpoint utilisé par :
     *   - QuotaFormPage (React) pour le select "Choisir un intrant"
     *   - DistributionFormPage pour le select des intrants à livrer
     *   - Admin pour la gestion du référentiel
     *
     * Pas de pagination : le nombre d'intrants est limité (~50 max)
     * et on a besoin de la liste complète dans les selects React.
     */
    @GetMapping
    @PreAuthorize("hasAnyRole('ADMIN', 'DISTRIBUTEUR')")
    @Operation(summary = "Liste tous les intrants")
    public ResponseEntity<List<IntrantResponseDTO>> listerTous() {
        return ResponseEntity.ok(
            intrantRepository.findAll(
                org.springframework.data.domain.Sort.by("nom").ascending()
            ).stream().map(this::toResponse).toList()
        );
    }

    /**
     * Détail d'un intrant par son ID.
     */
    @GetMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN', 'DISTRIBUTEUR', 'AGRICULTEUR')")
    @Operation(summary = "Détail d'un intrant")
    public ResponseEntity<IntrantResponseDTO> detail(@PathVariable UUID id) {
        return intrantRepository.findById(id)
            .map(intrant -> ResponseEntity.ok(toResponse(intrant)))
            .orElse(ResponseEntity.notFound().build());
    }

    /**
     * Créer un nouvel intrant dans le référentiel (ADMIN uniquement).
     */
    @PostMapping
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Créer un intrant")
    public ResponseEntity<IntrantResponseDTO> creer(@Valid @RequestBody IntrantRequestDTO dto) {
        Intrant intrant = Intrant.builder()
                .nom(dto.nom())
                .type(dto.type())
                .unite(dto.unite())
                .description(dto.description())
                .prixSubventionne(dto.prixSubventionne())
                .build();
        return ResponseEntity.status(201).body(toResponse(intrantRepository.save(intrant)));
    }

    /**
     * Modifier un intrant existant (ADMIN uniquement).
     */
    @PutMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Modifier un intrant")
    public ResponseEntity<IntrantResponseDTO> modifier(
        @PathVariable UUID id,
        @Valid @RequestBody IntrantRequestDTO dto
    ) {
        Intrant intrant = intrantRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Intrant introuvable : " + id));

        intrant.setNom(dto.nom());
        intrant.setType(dto.type());
        intrant.setUnite(dto.unite());
        intrant.setDescription(dto.description());
        intrant.setPrixSubventionne(dto.prixSubventionne());

        return ResponseEntity.ok(toResponse(intrantRepository.save(intrant)));
    }

    private IntrantResponseDTO toResponse(Intrant intrant) {
        return new IntrantResponseDTO(
                intrant.getId(),
                intrant.getNom(),
                intrant.getType(),
                intrant.getUnite(),
                intrant.getDescription(),
                intrant.getPrixSubventionne()
        );
    }
}
