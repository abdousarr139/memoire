package com.agridistrib.controller;

import com.agridistrib.dto.response.ApprovisionnementResponseDTO;
import com.agridistrib.dto.response.StockResponseDTO;
import com.agridistrib.entity.Utilisateur;
import com.agridistrib.entity.enums.Role;
import com.agridistrib.repository.DistributeurRepository;
import com.agridistrib.service.StockService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.util.UUID;

@RestController
@RequestMapping("/api/stocks")
@RequiredArgsConstructor
@Tag(name = "Stocks", description = "Gestion des stocks d'intrants")
@SecurityRequirement(name = "bearerAuth")
public class StockController {

    private final StockService stockService;
    private final DistributeurRepository distributeurRepository;

    /**
     * IMPORTANT : /mes-stocks doit être déclaré AVANT /{distributeurId}
     * sinon Spring Boot intercepte "mes-stocks" comme un UUID de distributeur.
     */
    @GetMapping("/mes-stocks")
    @PreAuthorize("hasAnyRole('DISTRIBUTEUR', 'ADMIN')")
    @Operation(summary = "Mes stocks (distributeur connecté ou admin)")
    public ResponseEntity<Page<StockResponseDTO>> mesStocks(
            @AuthenticationPrincipal Utilisateur utilisateur,
            @PageableDefault(size = 20) Pageable pageable
    ) {
        if (utilisateur.getRole() == Role.ADMIN) {
            return ResponseEntity.ok(stockService.listerTousLesStocks(pageable));
        }

        UUID distributeurId = distributeurRepository
                .findByUtilisateurId(utilisateur.getId())
                .orElseThrow(() -> new com.agridistrib.exception.ResourceNotFoundException(
                        "Aucun profil distributeur trouvé pour cet utilisateur."
                ))
                .getId();

        return ResponseEntity.ok(
                stockService.listerParDistributeur(distributeurId, pageable)
        );
    }

    @GetMapping("/alertes")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Stocks en alerte critique (ADMIN)")
    public ResponseEntity<Page<StockResponseDTO>> alertesCritiques(
            @PageableDefault(size = 50) Pageable pageable
    ) {
        return ResponseEntity.ok(stockService.listerStocksCritiques(pageable));
    }

    @GetMapping("/{distributeurId}")
    @PreAuthorize("hasAnyRole('ADMIN', 'DISTRIBUTEUR')")
    @Operation(summary = "Stocks d'un distributeur par son ID")
    public ResponseEntity<Page<StockResponseDTO>> listerParDistributeur(
            @PathVariable UUID distributeurId,
            @PageableDefault(size = 20) Pageable pageable
    ) {
        return ResponseEntity.ok(
                stockService.listerParDistributeur(distributeurId, pageable)
        );
    }

    @PostMapping("/approvisionner")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Approvisionner un distributeur en intrant (ADMIN)")
    public ResponseEntity<StockResponseDTO> approvisionner(
            @RequestParam UUID distributeurId,
            @RequestParam UUID intrantId,
            @RequestParam BigDecimal quantite,
            @AuthenticationPrincipal Utilisateur administrateur
    ) {
        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(stockService.approvisionner(distributeurId, intrantId, quantite, administrateur));
    }

    /**
     * Historique de tous les approvisionnements (ADMIN), filtrable par distributeur.
     */
    @GetMapping("/approvisionnements")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Historique des approvisionnements (ADMIN)")
    public ResponseEntity<Page<ApprovisionnementResponseDTO>> approvisionnements(
            @RequestParam(required = false) UUID distributeurId,
            @PageableDefault(size = 20) Pageable pageable
    ) {
        return ResponseEntity.ok(stockService.historiqueApprovisionnements(distributeurId, pageable));
    }

    /**
     * Approvisionnements reçus par le distributeur connecté.
     */
    @GetMapping("/mes-approvisionnements")
    @PreAuthorize("hasRole('DISTRIBUTEUR')")
    @Operation(summary = "Approvisionnements reçus (distributeur connecté)")
    public ResponseEntity<Page<ApprovisionnementResponseDTO>> mesApprovisionnements(
            @AuthenticationPrincipal Utilisateur utilisateur,
            @PageableDefault(size = 20) Pageable pageable
    ) {
        UUID distributeurId = distributeurRepository
                .findByUtilisateurId(utilisateur.getId())
                .orElseThrow(() -> new com.agridistrib.exception.ResourceNotFoundException(
                        "Aucun profil distributeur trouvé pour cet utilisateur."
                ))
                .getId();
        return ResponseEntity.ok(stockService.historiqueApprovisionnements(distributeurId, pageable));
    }
}