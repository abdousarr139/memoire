package com.agridistrib.mapper;

import com.agridistrib.dto.response.ProduitAgricoleResponseDTO;
import com.agridistrib.entity.Agriculteur;
import com.agridistrib.entity.ProduitAgricole;
import com.agridistrib.entity.Utilisateur;
import org.springframework.stereotype.Component;

/**
 * Mapper pour convertir ProduitAgricole (entité JPA) en DTO de réponse.
 *
 * Indispensable pour ne jamais exposer l'entité Agriculteur/Utilisateur
 * complète (et donc le hash du mot de passe) sur le catalogue PUBLIC.
 */
@Component
public class ProduitMapper {

    public ProduitAgricoleResponseDTO toResponse(ProduitAgricole produit) {
        Agriculteur agriculteur = produit.getAgriculteur();
        Utilisateur u = agriculteur.getUtilisateur();

        return new ProduitAgricoleResponseDTO(
                produit.getId(),
                agriculteur.getId(),
                u.getPrenom() + " " + u.getNom(),
                u.getRegion(),
                produit.getNom(),
                produit.getCategorie(),
                produit.getPrixUnitaire(),
                produit.getUnite(),
                produit.getQuantiteDisponible(),
                produit.getDescription(),
                produit.getStatut(),
                produit.getDatePublication()
        );
    }
}
