package com.agridistrib.mapper;

import com.agridistrib.dto.response.ApprovisionnementResponseDTO;
import com.agridistrib.dto.response.IntrantResponseDTO;
import com.agridistrib.dto.response.StockResponseDTO;
import com.agridistrib.entity.Approvisionnement;
import com.agridistrib.entity.Intrant;
import com.agridistrib.entity.Stock;
import org.springframework.stereotype.Component;

/**
 * Mapper pour convertir Stock (entité JPA) en DTO de réponse.
 *
 * Indispensable pour ne jamais exposer l'entité Distributeur/Utilisateur
 * complète (et donc le hash du mot de passe) sur les endpoints stocks.
 */
@Component
public class StockMapper {

    public StockResponseDTO toResponse(Stock stock) {
        return new StockResponseDTO(
                stock.getId(),
                stock.getDistributeur().getId(),
                stock.getDistributeur().getUtilisateur().getPrenom() + " " +
                        stock.getDistributeur().getUtilisateur().getNom(),
                toIntrantResponse(stock.getIntrant()),
                stock.getQuantiteDisponible(),
                stock.getQuantiteInitiale(),
                stock.estCritique(),
                stock.getDateApprovisionnement()
        );
    }

    public ApprovisionnementResponseDTO toResponse(Approvisionnement a) {
        Stock stock = a.getStock();
        return new ApprovisionnementResponseDTO(
                a.getId(),
                stock.getDistributeur().getId(),
                stock.getDistributeur().getUtilisateur().getPrenom() + " " +
                        stock.getDistributeur().getUtilisateur().getNom(),
                stock.getIntrant().getNom(),
                stock.getIntrant().getUnite(),
                a.getQuantite(),
                a.getDateApprovisionnement(),
                a.getAdministrateur() == null ? null
                        : a.getAdministrateur().getPrenom() + " " + a.getAdministrateur().getNom()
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
