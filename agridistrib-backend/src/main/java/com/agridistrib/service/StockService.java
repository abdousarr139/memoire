package com.agridistrib.service;

import com.agridistrib.dto.response.StockResponseDTO;
import com.agridistrib.entity.Distributeur;
import com.agridistrib.entity.Intrant;
import com.agridistrib.entity.Stock;
import com.agridistrib.exception.BusinessException;
import com.agridistrib.exception.ResourceNotFoundException;
import com.agridistrib.mapper.StockMapper;
import com.agridistrib.repository.DistributeurRepository;
import com.agridistrib.repository.IntrantRepository;
import com.agridistrib.repository.StockRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.UUID;

/**
 * Service gérant les stocks d'intrants chez les distributeurs.
 *
 * Règles métier :
 *   - Un distributeur ne peut avoir qu'un seul stock par intrant
 *   - Le stock ne peut jamais être négatif
 *   - Un approvisionnement ajoute à la quantité existante (pas de remplacement)
 *   - Seul l'ADMIN peut approvisionner un distributeur
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class StockService {

    private final StockRepository stockRepository;
    private final DistributeurRepository distributeurRepository;
    private final IntrantRepository intrantRepository;
    private final StockMapper stockMapper;

    /**
     * Approvisionne un distributeur en intrant.
     *
     * Si un stock existe déjà pour ce couple (distributeur, intrant),
     * on ajoute la quantité. Sinon on crée une nouvelle ligne de stock.
     *
     * Logique "upsert" : INSERT ou UPDATE selon l'existence.
     *
     * @param distributeurId ID du distributeur à approvisionner
     * @param intrantId      ID de l'intrant à ajouter
     * @param quantite       Quantité à ajouter (doit être positive)
     * @throws BusinessException si la quantité est nulle ou négative
     */
    @Transactional
    public StockResponseDTO approvisionner(UUID distributeurId, UUID intrantId, BigDecimal quantite) {

        // Validation de la quantité
        if (quantite == null || quantite.compareTo(BigDecimal.ZERO) <= 0) {
            throw new BusinessException(
                    "La quantité d'approvisionnement doit être strictement positive."
            );
        }

        Distributeur distributeur = distributeurRepository.findById(distributeurId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Distributeur introuvable : " + distributeurId
                ));

        Intrant intrant = intrantRepository.findById(intrantId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Intrant introuvable : " + intrantId
                ));

        // Vérifier si un stock existe déjà pour ce couple
        Stock stock = stockRepository
                .findByDistributeurIdAndIntrantId(distributeurId, intrantId)
                .orElse(null);

        if (stock != null) {
            // Stock existant : on incrémente les deux quantités
            stock.setQuantiteDisponible(stock.getQuantiteDisponible().add(quantite));
            stock.setQuantiteInitiale(stock.getQuantiteInitiale().add(quantite));
            log.info("Stock approvisionné : distributeur={}, intrant={}, +{}",
                    distributeurId, intrantId, quantite);
        } else {
            // Nouveau stock : première livraison pour ce distributeur
            stock = Stock.builder()
                    .distributeur(distributeur)
                    .intrant(intrant)
                    .quantiteDisponible(quantite)
                    .quantiteInitiale(quantite)
                    .build();
            log.info("Nouveau stock créé : distributeur={}, intrant={}, quantite={}",
                    distributeurId, intrantId, quantite);
        }

        return stockMapper.toResponse(stockRepository.save(stock));
    }

    /**
     * Liste les stocks d'un distributeur avec pagination.
     *
     * @param distributeurId ID du distributeur
     * @param pageable       Pagination
     */
    @Transactional(readOnly = true)
    public Page<StockResponseDTO> listerParDistributeur(UUID distributeurId, Pageable pageable) {

        // Vérifier que le distributeur existe
        if (!distributeurRepository.existsById(distributeurId)) {
            throw new ResourceNotFoundException(
                    "Distributeur introuvable : " + distributeurId
            );
        }
        return stockRepository.findByDistributeurId(distributeurId, pageable).map(stockMapper::toResponse);
    }

    /**
     * Liste tous les stocks présents dans la plateforme.
     *
     * Utilisé par les administrateurs pour consulter l'inventaire global.
     *
     * @param pageable Pagination
     */
    @Transactional(readOnly = true)
    public Page<StockResponseDTO> listerTousLesStocks(Pageable pageable) {
        return stockRepository.findAllWithDistributeurAndIntrant(pageable).map(stockMapper::toResponse);
    }

    /**
     * Récupère tous les stocks en alerte critique (< 10% initial).
     *
     * Utilisé par le tableau de bord ADMIN pour les alertes de réapprovisionnement.
     *
     * @param pageable Pagination
     */
    @Transactional(readOnly = true)
    public Page<StockResponseDTO> listerStocksCritiques(Pageable pageable) {
        return stockRepository.findStocksCritiques(pageable).map(stockMapper::toResponse);
    }

    /**
     * Décrémente le stock lors d'une distribution.
     *
     * Méthode INTERNE appelée uniquement par DistributionService.
     * Elle utilise une requête UPDATE atomique avec vérification de stock
     * pour éviter les problèmes de concurrence (deux distributeurs
     * qui livrent en même temps sur le même stock).
     *
     * @param distributeurId ID du distributeur
     * @param intrantId      ID de l'intrant distribué
     * @param quantite       Quantité à déduire du stock
     * @throws BusinessException si stock insuffisant ou introuvable
     */
    @Transactional
    public void decrementerPourDistribution(
            UUID distributeurId,
            UUID intrantId,
            BigDecimal quantite
    ) {
        Stock stock = stockRepository
                .findByDistributeurIdAndIntrantId(distributeurId, intrantId)
                .orElseThrow(() -> new BusinessException(
                        "Aucun stock disponible pour cet intrant chez ce distributeur."
                ));

        // Vérification préliminaire (avant la requête atomique)
        if (stock.getQuantiteDisponible().compareTo(quantite) < 0) {
            throw new BusinessException(String.format(
                    "Stock insuffisant. Disponible : %.2f %s — Demandé : %.2f %s",
                    stock.getQuantiteDisponible(),
                    stock.getIntrant().getUnite(),
                    quantite,
                    stock.getIntrant().getUnite()
            ));
        }

        // Requête UPDATE atomique avec double vérification en base
        // Retourne 0 si une autre transaction a modifié le stock entre-temps
        int lignesMisesAJour = stockRepository.decrementerStock(stock.getId(), quantite);

        if (lignesMisesAJour == 0) {
            throw new BusinessException(
                    "Stock insuffisant (modifié par une opération concurrente). " +
                            "Veuillez réessayer."
            );
        }

        log.info("Stock décrémenté : stock={}, -{}", stock.getId(), quantite);
    }
}