package com.agridistrib.mapper;

import com.agridistrib.dto.request.AgriculteurRequestDTO;
import com.agridistrib.dto.response.AgriculteurResponseDTO;
import com.agridistrib.dto.response.UtilisateurResponseDTO;
import com.agridistrib.entity.Agriculteur;
import com.agridistrib.entity.Utilisateur;
import org.springframework.stereotype.Component;

/**
 * Mapper pour convertir entre Agriculteur (entité JPA) et ses DTOs.
 *
 * Pourquoi un mapper manuel plutôt que MapStruct ?
 * Pour une Licence Pro, le mapper manuel est plus pédagogique et
 * permet de voir exactement ce qui est mappé. MapStruct peut être
 * ajouté plus tard pour les projets plus larges.
 *
 * Responsabilité unique : ce composant ne fait QUE de la conversion.
 * Aucune logique métier ici.
 */
@Component
public class AgriculteurMapper {

    /**
     * Convertit une entité Agriculteur en DTO de réponse.
     *
     * @param agriculteur L'entité à convertir (ne doit pas être null)
     * @return Le DTO prêt à être sérialisé en JSON
     */
    public AgriculteurResponseDTO toResponse(Agriculteur agriculteur) {
        Utilisateur u = agriculteur.getUtilisateur();

        // Mapper d'abord l'utilisateur imbriqué
        UtilisateurResponseDTO utilisateurDTO = new UtilisateurResponseDTO(
                u.getId(),
                u.getNom(),
                u.getPrenom(),
                u.getEmail(),
                u.getTelephone(),
                u.getRole(),
                u.getRegion(),
                u.isActif(),
                u.getCreatedAt()
        );

        // Puis l'agriculteur complet
        return new AgriculteurResponseDTO(
                agriculteur.getId(),
                utilisateurDTO,
                agriculteur.getNin(),
                agriculteur.getSuperficieHa(),
                agriculteur.getTypeCulture(),
                agriculteur.getStatutVerification(),
                agriculteur.getCreatedAt()
        );
    }

    /**
     * Applique les modifications d'un DTO de requête sur une entité existante.
     *
     * Utilisé par : PUT /api/agriculteurs/{id}
     * Note : on ne touche PAS à l'utilisateur (email, NIN) ici,
     * ces champs sont modifiés via des endpoints dédiés avec vérification.
     *
     * @param dto     Données de mise à jour
     * @param entity  Entité à modifier (modifiée en place)
     */
    public void updateEntityFromDTO(AgriculteurRequestDTO dto, Agriculteur entity) {
        // Le NIN n'est pas modifiable après vérification
        entity.setSuperficieHa(dto.superficieHa());
        entity.setTypeCulture(dto.typeCulture());
        // statutVerification : modifié uniquement via l'endpoint /verifier (ADMIN)
    }
}