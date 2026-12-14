package com.agridistrib.service;

import com.agridistrib.entity.enums.StatutQuota;
import com.agridistrib.entity.enums.StatutVerification;
import com.agridistrib.mapper.StockMapper;
import com.agridistrib.repository.AgriculteurRepository;
import com.agridistrib.repository.CommandeRepository;
import com.agridistrib.repository.QuotaRepository;
import com.agridistrib.repository.StockRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.Map;

/**
 * Service agrégeant les rapports et statistiques de la plateforme (ADMIN).
 *
 * Encapsule les appels aux repositories pour le RapportController,
 * et s'assure que les entités JPA (Stock → Distributeur → Utilisateur)
 * ne sont jamais renvoyées brutes dans les réponses JSON.
 */
@Service
@RequiredArgsConstructor
public class RapportService {

    private final AgriculteurRepository agriculteurRepository;
    private final CommandeRepository commandeRepository;
    private final QuotaRepository quotaRepository;
    private final StockRepository stockRepository;
    private final StockMapper stockMapper;

    @Transactional(readOnly = true)
    public Map<String, Object> dashboard() {
        Map<String, Object> stats = new HashMap<>();

        stats.put("agriculteurs_en_attente",
                agriculteurRepository.countByStatutVerification(StatutVerification.EN_ATTENTE));
        stats.put("agriculteurs_verifies",
                agriculteurRepository.countByStatutVerification(StatutVerification.VERIFIE));
        stats.put("superficie_totale_ha",
                agriculteurRepository.calculerSuperficieTotaleVerifiee().orElse(0.0));

        stats.put("stocks_critiques",
                stockRepository.findStocksCritiques(PageRequest.of(0, 100)).getTotalElements());

        stats.put("commandes_par_statut", commandeRepository.countByStatut());

        LocalDateTime debutMois = LocalDateTime.now().withDayOfMonth(1).withHour(0);
        LocalDateTime finMois = LocalDateTime.now();
        Double ca = commandeRepository.chiffreAffairesBySuivantPeriode(debutMois, finMois);
        stats.put("ca_mois_courant_fcfa", ca != null ? ca : 0.0);

        return stats;
    }

    @Transactional(readOnly = true)
    public Map<String, Object> distributionsParSaison(String saison) {
        Map<String, Object> rapport = new HashMap<>();

        rapport.put("saison", saison);
        rapport.put("statistiques_quotas", quotaRepository.statistiquesBySaison(saison));
        rapport.put("quotas_non_retires",
                quotaRepository.countBySaisonAndStatut(saison, StatutQuota.ATTRIBUE));

        return rapport;
    }

    @Transactional(readOnly = true)
    public Map<String, Object> ventes(LocalDateTime debut, LocalDateTime fin) {
        Map<String, Object> rapport = new HashMap<>();

        rapport.put("periode_debut", debut);
        rapport.put("periode_fin", fin);

        Double ca = commandeRepository.chiffreAffairesBySuivantPeriode(debut, fin);
        rapport.put("chiffre_affaires_fcfa", ca != null ? ca : 0.0);
        rapport.put("repartition_commandes", commandeRepository.countByStatut());

        return rapport;
    }

    @Transactional(readOnly = true)
    public Map<String, Object> stocks() {
        Map<String, Object> rapport = new HashMap<>();

        rapport.put("stocks_critiques",
                stockRepository.findStocksCritiques(PageRequest.of(0, 100))
                        .map(stockMapper::toResponse)
                        .getContent());
        rapport.put("nombre_stocks_critiques",
                stockRepository.findStocksCritiques(PageRequest.of(0, 1)).getTotalElements());

        return rapport;
    }
}
