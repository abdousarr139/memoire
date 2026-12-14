package com.agridistrib.mapper;

import com.agridistrib.dto.response.DistributionResponseDTO;
import com.agridistrib.entity.Distribution;
import org.springframework.stereotype.Component;

/**
 * Mapper pour convertir Distribution (entité JPA) en DTO de réponse.
 *
 * Indispensable pour ne jamais exposer les entités Agriculteur/Distributeur/
 * Utilisateur complètes (et donc le hash du mot de passe) sur les endpoints
 * de traçabilité des distributions.
 */
@Component
public class DistributionMapper {

    public DistributionResponseDTO toResponse(Distribution distribution) {
        return new DistributionResponseDTO(
                distribution.getId(),
                distribution.getQuota().getId(),
                distribution.getQuota().getAgriculteur().getUtilisateur().getPrenom() + " " +
                        distribution.getQuota().getAgriculteur().getUtilisateur().getNom(),
                distribution.getQuota().getIntrant().getNom(),
                distribution.getDistributeur().getId(),
                distribution.getDistributeur().getUtilisateur().getPrenom() + " " +
                        distribution.getDistributeur().getUtilisateur().getNom(),
                distribution.getQuantiteDistribuee(),
                distribution.getDateDistribution(),
                distribution.getReference(),
                distribution.getObservations()
        );
    }
}
