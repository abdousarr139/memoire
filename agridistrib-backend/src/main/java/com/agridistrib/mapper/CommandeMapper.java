package com.agridistrib.mapper;

import com.agridistrib.dto.response.CommandeResponseDTO;
import com.agridistrib.dto.response.LigneCommandeResponseDTO;
import com.agridistrib.dto.response.PaiementResponseDTO;
import com.agridistrib.entity.Commande;
import com.agridistrib.entity.LigneCommande;
import com.agridistrib.entity.Paiement;
import org.springframework.stereotype.Component;

/**
 * Mapper pour convertir Commande (entité JPA) en DTO de réponse.
 *
 * Indispensable pour ne jamais exposer l'entité Utilisateur (acheteur)
 * complète (et donc le hash du mot de passe) sur les endpoints commandes.
 */
@Component
public class CommandeMapper {

    public CommandeResponseDTO toResponse(Commande commande) {
        return new CommandeResponseDTO(
                commande.getId(),
                commande.getAcheteur().getId(),
                commande.getAcheteur().getPrenom() + " " + commande.getAcheteur().getNom(),
                commande.getMontantTotal(),
                commande.getStatut(),
                commande.getAdresseLivraison(),
                commande.getDateCommande(),
                commande.getLignes().stream().map(this::toLigneResponse).toList(),
                commande.getPaiement() != null ? toPaiementResponse(commande.getPaiement()) : null
        );
    }

    private LigneCommandeResponseDTO toLigneResponse(LigneCommande ligne) {
        return new LigneCommandeResponseDTO(
                ligne.getId(),
                ligne.getProduit().getId(),
                ligne.getProduit().getNom(),
                ligne.getQuantite(),
                ligne.getProduit().getUnite(),
                ligne.getPrixUnitaire(),
                ligne.getSousTotal()
        );
    }

    private PaiementResponseDTO toPaiementResponse(Paiement paiement) {
        return new PaiementResponseDTO(
                paiement.getId(),
                paiement.getCommande().getId(),
                paiement.getMontant(),
                paiement.getMethode(),
                paiement.getStatut(),
                paiement.getReferenceTransaction(),
                paiement.getDatePaiement()
        );
    }
}
