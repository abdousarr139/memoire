package com.agridistrib.service;

import com.agridistrib.dto.request.DistributionRequestDTO;
import com.agridistrib.dto.response.DistributionResponseDTO;
import com.agridistrib.entity.Distributeur;
import com.agridistrib.entity.Distribution;
import com.agridistrib.entity.Quota;
import com.agridistrib.entity.Utilisateur;
import com.agridistrib.entity.enums.Role;
import com.agridistrib.exception.BusinessException;
import com.agridistrib.exception.ResourceNotFoundException;
import com.agridistrib.mapper.DistributionMapper;
import com.agridistrib.repository.DistributeurRepository;
import com.agridistrib.repository.DistributionRepository;
import com.agridistrib.repository.QuotaRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

/**
 * Service gérant l'enregistrement des distributions physiques d'intrants.
 *
 * C'est le service le plus critique de la traçabilité :
 * il orchestre 3 opérations atomiques dans une seule transaction :
 *   1. Créer l'enregistrement de distribution (audit trail)
 *   2. Décrémenter le stock du distributeur
 *   3. Incrémenter la quantité reçue sur le quota
 *
 * Si UNE des 3 opérations échoue, TOUTE la transaction est annulée
 * (@Transactional garantit l'atomicité).
 *
 * Règles métier :
 *   - Seul le distributeur connecté peut enregistrer ses propres livraisons
 *   - Le quota doit être au statut ATTRIBUE ou EN_COURS
 *   - La quantité ne peut pas dépasser le quota restant
 *   - La référence du bon papier doit être unique si fournie
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class DistributionService {

    private final DistributionRepository distributionRepository;
    private final QuotaRepository quotaRepository;
    private final DistributeurRepository distributeurRepository;
    private final StockService stockService;     // Pour décrémenter le stock
    private final QuotaService quotaService;     // Pour mettre à jour le quota
    private final DistributionMapper distributionMapper;

    /**
     * Enregistre une livraison d'intrant à un agriculteur.
     *
     * Cette méthode est @Transactional : si une erreur survient
     * à n'importe quelle étape, PostgreSQL annule tout (rollback).
     * L'intégrité des données est garantie même en cas de panne.
     *
     * @param dto            Données de la livraison
     * @param distributeurId UUID du distributeur connecté (extrait du JWT)
     * @return Distribution créée et persistée
     * @throws BusinessException si une règle métier est violée
     */
    @Transactional
    public DistributionResponseDTO enregistrer(DistributionRequestDTO dto, UUID distributeurId) {

        // --- Vérification 1 : Le distributeur existe ---
        Distributeur distributeur = distributeurRepository.findById(distributeurId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Distributeur introuvable : " + distributeurId
                ));

        // --- Vérification 2 : Le quota existe et est actif ---
        Quota quota = quotaRepository.findById(dto.quotaId())
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Quota introuvable : " + dto.quotaId()
                ));

        // Vérifier que le quota est dans un état permettant une livraison
        switch (quota.getStatut()) {
            case COMPLETE -> throw new BusinessException(
                    "Ce quota est déjà complet : toute la quantité allouée a été livrée."
            );
            case EXPIRE -> throw new BusinessException(
                    "Ce quota a expiré : la saison " + quota.getSaison() + " est terminée."
            );
            case ANNULE -> throw new BusinessException(
                    "Ce quota a été annulé et ne peut plus être utilisé."
            );
            default -> { /* ATTRIBUE ou EN_COURS : on continue */ }
        }

        // --- Vérification 3 : Unicité de la référence papier ---
        if (dto.reference() != null && !dto.reference().isBlank()) {
            if (distributionRepository.existsByReference(dto.reference())) {
                throw new BusinessException(
                        "Une distribution avec la référence '" + dto.reference() +
                                "' existe déjà. Vérifiez le numéro du bon de livraison."
                );
            }
        }

        // --- Opération 1 : Décrémenter le stock du distributeur ---
        // Si le stock est insuffisant, une BusinessException est levée ici
        // et toute la transaction est annulée (pas de distribution créée)
        stockService.decrementerPourDistribution(
                distributeurId,
                quota.getIntrant().getId(),
                dto.quantiteDistribuee()
        );

        // --- Opération 2 : Mettre à jour le quota de l'agriculteur ---
        // Si la quantité dépasse le quota restant, BusinessException + rollback
        quotaService.enregistrerReception(dto.quotaId(), dto.quantiteDistribuee());

        // --- Opération 3 : Créer l'enregistrement de traçabilité ---
        Distribution distribution = Distribution.builder()
                .quota(quota)
                .distributeur(distributeur)
                .quantiteDistribuee(dto.quantiteDistribuee())
                .dateDistribution(dto.dateDistribution())
                .reference(dto.reference())
                .observations(dto.observations())
                .build();

        distribution = distributionRepository.save(distribution);

        log.info("Distribution enregistrée : quota={}, distributeur={}, quantite={}, ref={}",
                dto.quotaId(), distributeurId,
                dto.quantiteDistribuee(), dto.reference());

        return distributionMapper.toResponse(distribution);
    }

    /**
     * Récupère toutes les distributions d'un quota (historique livraisons).
     *
     * Un agriculteur ne peut consulter que les livraisons de ses propres quotas.
     *
     * @param quotaId  ID du quota
     * @param auteur   Utilisateur connecté (contrôle d'accès)
     * @param pageable Pagination
     */
    @Transactional(readOnly = true)
    public Page<DistributionResponseDTO> listerParQuota(UUID quotaId, Utilisateur auteur, Pageable pageable) {

        Quota quota = quotaRepository.findById(quotaId)
                .orElseThrow(() -> new ResourceNotFoundException("Quota introuvable : " + quotaId));

        if (auteur.getRole() == Role.AGRICULTEUR &&
                !quota.getAgriculteur().getUtilisateur().getId().equals(auteur.getId())) {
            throw new BusinessException("Accès refusé : ce quota ne vous appartient pas.");
        }
        return distributionRepository.findByQuotaId(quotaId, pageable).map(distributionMapper::toResponse);
    }

    /**
     * Récupère les distributions effectuées par un distributeur.
     *
     * Tableau de bord distributeur : son historique de livraisons.
     *
     * @param distributeurId ID du distributeur
     * @param pageable       Pagination
     */
    @Transactional(readOnly = true)
    public Page<DistributionResponseDTO> listerParDistributeur(UUID distributeurId, Pageable pageable) {

        if (!distributeurRepository.existsById(distributeurId)) {
            throw new ResourceNotFoundException(
                    "Distributeur introuvable : " + distributeurId
            );
        }
        return distributionRepository.findByDistributeurId(distributeurId, pageable).map(distributionMapper::toResponse);
    }
}