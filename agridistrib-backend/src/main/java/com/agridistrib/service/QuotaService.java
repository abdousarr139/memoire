package com.agridistrib.service;

import com.agridistrib.dto.request.QuotaRequestDTO;
import com.agridistrib.dto.response.QuotaResponseDTO;
import com.agridistrib.entity.Agriculteur;
import com.agridistrib.entity.Intrant;
import com.agridistrib.entity.Quota;
import com.agridistrib.entity.enums.StatutQuota;
import com.agridistrib.entity.enums.StatutVerification;
import com.agridistrib.exception.BusinessException;
import com.agridistrib.exception.ResourceNotFoundException;
import com.agridistrib.mapper.QuotaMapper;
import com.agridistrib.repository.AgriculteurRepository;
import com.agridistrib.repository.IntrantRepository;
import com.agridistrib.repository.QuotaRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.UUID;

/**
 * Service gérant l'attribution et le suivi des quotas d'intrants.
 *
 * Règles métier clés :
 *   - L'agriculteur DOIT être vérifié (VERIFIE) pour recevoir un quota
 *   - Un seul quota par (agriculteur, intrant, saison)
 *   - La quantité reçue ne peut jamais dépasser la quantité allouée
 *   - Seul l'ADMIN peut attribuer, modifier ou supprimer des quotas
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class QuotaService {

    private final QuotaRepository quotaRepository;
    private final AgriculteurRepository agriculteurRepository;
    private final IntrantRepository intrantRepository;
    private final QuotaMapper quotaMapper;

    /**
     * Attribue un quota d'intrant à un agriculteur pour une saison.
     *
     * Vérifie en ordre :
     *   1. L'agriculteur existe et est VERIFIE
     *   2. L'intrant existe
     *   3. Aucun quota n'existe déjà pour ce triplet (agriculteur, intrant, saison)
     *
     * @param dto Données du quota (agriculteurId, intrantId, quantité, saison)
     * @return Quota créé
     * @throws BusinessException si une règle métier est violée
     */
    @Transactional
    public QuotaResponseDTO attribuer(QuotaRequestDTO dto) {

        // Vérifier que l'agriculteur existe et est vérifié
        Agriculteur agriculteur = agriculteurRepository.findById(dto.agriculteurId())
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Agriculteur introuvable : " + dto.agriculteurId()
                ));

        if (agriculteur.getStatutVerification() != StatutVerification.VERIFIE) {
            throw new BusinessException(
                    "Impossible d'attribuer un quota : le dossier de l'agriculteur " +
                            "n'est pas encore vérifié (statut actuel : " +
                            agriculteur.getStatutVerification() + ")."
            );
        }

        // Vérifier que l'intrant existe
        Intrant intrant = intrantRepository.findById(dto.intrantId())
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Intrant introuvable : " + dto.intrantId()
                ));

        // Vérifier l'unicité du quota pour cette saison
        boolean quotaExisteDeja = quotaRepository
                .findByAgriculteurIdAndIntrantIdAndSaison(
                        dto.agriculteurId(),
                        dto.intrantId(),
                        dto.saison()
                ).isPresent();

        if (quotaExisteDeja) {
            throw new BusinessException(String.format(
                    "Un quota de '%s' existe déjà pour cet agriculteur pour la saison %s.",
                    intrant.getNom(), dto.saison()
            ));
        }

        Quota quota = Quota.builder()
                .agriculteur(agriculteur)
                .intrant(intrant)
                .quantiteAllouee(dto.quantiteAllouee())
                .quantiteRecue(BigDecimal.ZERO)
                .saison(dto.saison())
                .statut(StatutQuota.ATTRIBUE)
                .build();

        quota = quotaRepository.save(quota);

        log.info("Quota attribué : agriculteur={}, intrant={}, quantite={}, saison={}",
                dto.agriculteurId(), intrant.getNom(), dto.quantiteAllouee(), dto.saison());

        return quotaMapper.toResponse(quota);
    }

    /**
     * Récupère tous les quotas d'un agriculteur (toutes saisons).
     *
     * @param agriculteurId ID de l'agriculteur
     * @param pageable      Pagination
     */
    @Transactional(readOnly = true)
    public Page<QuotaResponseDTO> listerParAgriculteur(UUID agriculteurId, Pageable pageable) {

        if (!agriculteurRepository.existsById(agriculteurId)) {
            throw new ResourceNotFoundException(
                    "Agriculteur introuvable : " + agriculteurId
            );
        }
        return quotaRepository.findByAgriculteurId(agriculteurId, pageable).map(quotaMapper::toResponse);
    }

    /**
     * Liste tous les quotas d'une saison agricole.
     *
     * @param saison   Saison (format "YYYY-SAISON")
     * @param pageable Pagination
     */
    @Transactional(readOnly = true)
    public Page<QuotaResponseDTO> listerParSaison(String saison, Pageable pageable) {
        return quotaRepository.findBySaison(saison, pageable).map(quotaMapper::toResponse);
    }

    /**
     * Met à jour le statut d'un quota (ADMIN ou DISTRIBUTEUR).
     *
     * @param id     ID du quota
     * @param statut Nouveau statut
     */
    @Transactional
    public QuotaResponseDTO changerStatut(UUID id, StatutQuota statut) {

        Quota quota = quotaRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Quota introuvable : " + id
                ));

        // On ne peut pas rouvrir un quota COMPLETE (intégrité des données)
        if (quota.getStatut() == StatutQuota.COMPLETE && statut != StatutQuota.COMPLETE) {
            throw new BusinessException(
                    "Un quota complet (totalité livrée) ne peut pas être réouvert."
            );
        }

        quota.setStatut(statut);
        log.info("Statut quota {} → {}", id, statut);
        return quotaMapper.toResponse(quotaRepository.save(quota));
    }

    /**
     * Incrémente la quantité reçue après une distribution.
     *
     * Méthode INTERNE appelée par DistributionService.
     * Met également à jour le statut automatiquement.
     *
     * @param quotaId  ID du quota à mettre à jour
     * @param quantite Quantité distribuée à ajouter
     * @throws BusinessException si la livraison dépasse le quota alloué
     */
    @Transactional
    public void enregistrerReception(UUID quotaId, BigDecimal quantite) {

        Quota quota = quotaRepository.findById(quotaId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Quota introuvable : " + quotaId
                ));

        // Vérification finale : la livraison ne doit pas dépasser le quota
        if (quantite.compareTo(quota.getQuantiteRestante()) > 0) {
            throw new BusinessException(String.format(
                    "Livraison impossible : %.2f %s demandé mais seulement %.2f %s restants dans le quota.",
                    quantite, quota.getIntrant().getUnite(),
                    quota.getQuantiteRestante(), quota.getIntrant().getUnite()
            ));
        }

        // Mise à jour atomique de la quantité reçue (avec garde anti-dépassement en base)
        int lignesMisesAJour = quotaRepository.incrementerQuantiteRecue(quotaId, quantite);
        if (lignesMisesAJour == 0) {
            throw new BusinessException(
                    "Livraison impossible : le quota a été modifié par une opération " +
                            "concurrente et ne peut plus absorber cette quantité. Veuillez réessayer."
            );
        }

        // Mettre à jour le statut selon l'avancement. Pas de save(quota) ici :
        // l'entité porte encore l'ancienne quantité reçue et l'écraserait en base.
        quotaRepository.passerEnCours(quotaId);

        // Passer en COMPLETE si tout a été livré
        quotaRepository.marquerQuotasCompletes();

        log.info("Quota {} : +{} reçus (total : {}/{})",
                quotaId, quantite,
                quota.getQuantiteRecue().add(quantite),
                quota.getQuantiteAllouee());
    }
}