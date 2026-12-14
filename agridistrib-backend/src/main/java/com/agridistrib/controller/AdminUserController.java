package com.agridistrib.controller;

import com.agridistrib.dto.request.RegisterRequestDTO;
import com.agridistrib.dto.response.UtilisateurResponseDTO;
import com.agridistrib.service.AuthService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

/**
 * Endpoints administratifs pour la gestion des utilisateurs.
 * Accessible uniquement aux comptes avec le rôle ADMIN.
 */
@RestController
@RequestMapping("/api/admin/users")
@RequiredArgsConstructor
@Tag(name = "Admin - Utilisateurs", description = "Gestion des comptes par l'admin")
@PreAuthorize("hasRole('ADMIN')")
public class AdminUserController {

    private final AuthService authService;

    @PostMapping("/distributeur")
    @Operation(summary = "Créer un compte DISTRIBUTEUR (ADMIN)")
    public ResponseEntity<UtilisateurResponseDTO> creerDistributeur(
            @Valid @RequestBody RegisterRequestDTO dto
    ) {
        UtilisateurResponseDTO created = authService.creerCompteParAdmin(dto);
        return ResponseEntity.status(HttpStatus.CREATED).body(created);
    }
}
