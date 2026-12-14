package com.agridistrib.mapper;

import com.agridistrib.dto.response.IntrantResponseDTO;
import com.agridistrib.dto.response.QuotaResponseDTO;
import com.agridistrib.entity.Intrant;
import com.agridistrib.entity.Quota;
import com.agridistrib.entity.enums.StatutQuota;
import org.springframework.stereotype.Component;

/**
 * Mapper pour convertir Quota (entité JPA) en DTO de réponse.
 *
 * Indispensable pour ne jamais exposer l'entité Agriculteur/Utilisateur
 * complète (et donc le hash du mot de passe) sur les endpoints quotas.
 */
@Component
public class QuotaMapper {

    public QuotaResponseDTO toResponse(Quota quota) {
        return new QuotaResponseDTO(
                quota.getId(),
                quota.getAgriculteur().getId(),
                quota.getAgriculteur().getUtilisateur().getPrenom() + " " +
                        quota.getAgriculteur().getUtilisateur().getNom(),
                quota.getAgriculteur().getUtilisateur().getRegion(),
                toIntrantResponse(quota.getIntrant()),
                quota.getQuantiteAllouee(),
                quota.getQuantiteRecue(),
                quota.getQuantiteRestante(),
                quota.getStatut() == StatutQuota.COMPLETE,
                quota.getSaison(),
                quota.getStatut(),
                quota.getDateAttribution()
        );
    }

    private IntrantResponseDTO toIntrantResponse(Intrant intrant) {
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
