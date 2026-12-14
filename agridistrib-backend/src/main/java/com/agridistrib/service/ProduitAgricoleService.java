package com.agridistrib.service;

import com.agridistrib.dto.request.ProduitAgricoleRequestDTO;
import com.agridistrib.dto.response.ProduitAgricoleResponseDTO;
import com.agridistrib.entity.Agriculteur;
import com.agridistrib.entity.ProduitAgricole;
import com.agridistrib.entity.enums.StatutProduit;
import com.agridistrib.exception.BusinessException;
import com.agridistrib.exception.ResourceNotFoundException;
import com.agridistrib.mapper.ProduitMapper;
import com.agridistrib.repository.AgriculteurRepository;
import com.agridistrib.repository.ProduitAgricoleRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

/**
 * Service gérant les annonces de la marketplace agricole.
 *
 * Règles métier :
 *   - Seul un agriculteur VERIFIE peut publier des annonces
 *   - Un agriculteur ne peut modifier/supprimer que ses propres annonces
 *   - Un produit épuisé passe automatiquement en statut EPUISE
 *   - La suppression archive l'annonce (pas de DELETE physique pour l'audit)
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class ProduitAgricoleService {

    private final ProduitAgricoleRepository produitRepository;
    private final AgriculteurRepository agriculteurRepository;
    private final ProduitMapper produitMapper;

    /**
     * Récupère un produit par son ID (public).
     *
     * @param id UUID du produit
     * @return DTO du produit (sans données sensibles de l'agriculteur)
     * @throws ResourceNotFoundException si introuvable
     */
    @Transactional(readOnly = true)
    public ProduitAgricoleResponseDTO trouverParId(UUID id) {
        ProduitAgricole produit = produitRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Produit introuvable : " + id
                ));
        return produitMapper.toResponse(produit);
    }

    /**
     * Publie une nouvelle annonce sur la marketplace.
     *
     * @param dto           Données du produit (nom, prix, quantité...)
     * @param utilisateurId UUID de l'agriculteur connecté
     * @return Produit publié
     */
    @Transactional
    public ProduitAgricoleResponseDTO publier(ProduitAgricoleRequestDTO dto, UUID utilisateurId) {

        Agriculteur agriculteur = agriculteurRepository
                .findByUtilisateurId(utilisateurId)
                .orElseThrow(() -> new BusinessException(
                        "Vous devez avoir un profil agriculteur pour publier une annonce."
                ));

        // Seul un agriculteur vérifié peut vendre sur la marketplace
        if (agriculteur.getStatutVerification() !=
                com.agridistrib.entity.enums.StatutVerification.VERIFIE) {
            throw new BusinessException(
                    "Votre dossier agriculteur doit être vérifié par l'administration " +
                            "avant de pouvoir publier des annonces."
            );
        }

        ProduitAgricole produit = ProduitAgricole.builder()
                .agriculteur(agriculteur)
                .nom(dto.nom())
                .categorie(dto.categorie())
                .prixUnitaire(dto.prixUnitaire())
                .unite(dto.unite())
                .quantiteDisponible(dto.quantiteDisponible())
                .description(dto.description())
                .statut(StatutProduit.DISPONIBLE)
                .build();

        produit = produitRepository.save(produit);
        log.info("Produit publié : '{}' par agriculteur={}", dto.nom(), utilisateurId);
        return produitMapper.toResponse(produit);
    }

    /**
     * Catalogue public : tous les produits disponibles.
     *
     * @param pageable Pagination
     */
    @Transactional(readOnly = true)
    public Page<ProduitAgricoleResponseDTO> listerCatalogue(Pageable pageable) {
        return produitRepository.findCatalogueDisponible(pageable).map(produitMapper::toResponse);
    }

    /**
     * Catalogue filtré par catégorie.
     *
     * @param categorie Catégorie (ex: "Céréales", "Légumes")
     * @param pageable  Pagination
     */
    @Transactional(readOnly = true)
    public Page<ProduitAgricoleResponseDTO> listerParCategorie(String categorie, Pageable pageable) {
        return produitRepository.findByCategorie(categorie, pageable).map(produitMapper::toResponse);
    }

    /**
     * Recherche full-text par mot-clé dans nom et description.
     *
     * @param motCle   Terme de recherche
     * @param pageable Pagination
     */
    @Transactional(readOnly = true)
    public Page<ProduitAgricoleResponseDTO> rechercher(String motCle, Pageable pageable) {
        if (motCle == null || motCle.isBlank()) {
            return listerCatalogue(pageable);
        }
        return produitRepository.rechercherProduits(motCle.trim(), pageable).map(produitMapper::toResponse);
    }

    /**
     * Liste les annonces publiées par un agriculteur spécifique.
     *
     * @param agriculteurId ID de l'agriculteur
     * @param pageable      Pagination
     */
    @Transactional(readOnly = true)
    public Page<ProduitAgricoleResponseDTO> listerParAgriculteur(UUID agriculteurId, Pageable pageable) {
        if (!agriculteurRepository.existsById(agriculteurId)) {
            throw new ResourceNotFoundException("Agriculteur introuvable : " + agriculteurId);
        }
        return produitRepository.findByAgriculteurId(agriculteurId, pageable).map(produitMapper::toResponse);
    }

    /**
     * Modifie une annonce existante.
     *
     * Règle : seul le propriétaire de l'annonce peut la modifier.
     *
     * @param produitId     ID du produit
     * @param dto           Nouvelles données
     * @param utilisateurId UUID de l'agriculteur connecté
     */
    @Transactional
    public ProduitAgricoleResponseDTO modifier(UUID produitId, ProduitAgricoleRequestDTO dto, UUID utilisateurId) {

        ProduitAgricole produit = produitRepository.findById(produitId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Produit introuvable : " + produitId
                ));

        // Contrôle d'accès propriétaire
        if (!produit.getAgriculteur().getUtilisateur().getId().equals(utilisateurId)) {
            throw new BusinessException(
                    "Vous ne pouvez modifier que vos propres annonces."
            );
        }

        if (produit.getStatut() == StatutProduit.ARCHIVE) {
            throw new BusinessException("Une annonce archivée ne peut plus être modifiée.");
        }

        produit.setNom(dto.nom());
        produit.setCategorie(dto.categorie());
        produit.setPrixUnitaire(dto.prixUnitaire());
        produit.setUnite(dto.unite());
        produit.setQuantiteDisponible(dto.quantiteDisponible());
        produit.setDescription(dto.description());

        // Remettre en DISPONIBLE si on remet du stock
        if (produit.getStatut() == StatutProduit.EPUISE &&
                dto.quantiteDisponible().compareTo(java.math.BigDecimal.ZERO) > 0) {
            produit.setStatut(StatutProduit.DISPONIBLE);
        }

        log.info("Produit {} modifié par {}", produitId, utilisateurId);
        return produitMapper.toResponse(produitRepository.save(produit));
    }

    /**
     * Archive une annonce (suppression logique).
     *
     * On n'utilise pas DELETE physique pour conserver l'historique
     * des commandes qui référencent ce produit.
     *
     * @param produitId     ID du produit à archiver
     * @param utilisateurId UUID de l'agriculteur connecté
     */
    @Transactional
    public void archiver(UUID produitId, UUID utilisateurId) {

        ProduitAgricole produit = produitRepository.findById(produitId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Produit introuvable : " + produitId
                ));

        if (!produit.getAgriculteur().getUtilisateur().getId().equals(utilisateurId)) {
            throw new BusinessException(
                    "Vous ne pouvez supprimer que vos propres annonces."
            );
        }

        produit.setStatut(StatutProduit.ARCHIVE);
        produitRepository.save(produit);
        log.info("Produit {} archivé par {}", produitId, utilisateurId);
    }
}