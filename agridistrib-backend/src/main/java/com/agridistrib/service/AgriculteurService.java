package com.agridistrib.service;

import com.agridistrib.dto.request.AgriculteurRequestDTO;
import com.agridistrib.dto.response.AgriculteurResponseDTO;
import com.agridistrib.dto.response.UtilisateurResponseDTO;
import com.agridistrib.entity.Agriculteur;
import com.agridistrib.entity.Utilisateur;
import com.agridistrib.entity.enums.Role;
import com.agridistrib.entity.enums.StatutVerification;
import com.agridistrib.exception.BusinessException;
import com.agridistrib.exception.ResourceNotFoundException;
import com.agridistrib.repository.AgriculteurRepository;
import com.agridistrib.repository.UtilisateurRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

/**
 * Service gérant les opérations sur les profils agriculteurs.
 *
 * Règles métier importantes :
 *   - Un seul profil agriculteur par NIN (numéro national unique)
 *   - Un agriculteur doit être VERIFIE avant de recevoir des quotas
 *   - Seul un ADMIN peut modifier le statut de vérification
 *   - Un agriculteur ne peut modifier que son propre profil
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class AgriculteurService {

    private final AgriculteurRepository agriculteurRepository;
    private final UtilisateurRepository utilisateurRepository;

    /**
     * Enregistre le profil agriculteur d'un utilisateur inscrit.
     *
     * Précondition : l'utilisateur doit avoir le rôle AGRICULTEUR.
     * Un utilisateur ACHETEUR ne peut pas créer un profil agriculteur.
     *
     * @param dto           Données du profil (NIN, superficie, culture)
     * @param utilisateurId UUID de l'utilisateur connecté (extrait du JWT)
     * @return Profil agriculteur créé
     * @throws BusinessException si l'utilisateur a déjà un profil ou NIN dupliqué
     */
    @Transactional
    public AgriculteurResponseDTO creer(AgriculteurRequestDTO dto, UUID utilisateurId) {

        Utilisateur utilisateur = utilisateurRepository.findById(utilisateurId)
                .orElseThrow(() -> new ResourceNotFoundException("Utilisateur introuvable."));

        // Vérifier que l'utilisateur est bien un AGRICULTEUR
        if (utilisateur.getRole() != Role.AGRICULTEUR) {
            throw new BusinessException(
                    "Seuls les utilisateurs avec le rôle AGRICULTEUR peuvent créer un profil agriculteur."
            );
        }

        // Vérifier qu'un profil n'existe pas déjà pour cet utilisateur
        if (agriculteurRepository.findByUtilisateurId(utilisateurId).isPresent()) {
            throw new BusinessException(
                    "Vous avez déjà un profil agriculteur enregistré."
            );
        }

        // Vérifier l'unicité du NIN (un NIN = un seul profil)
        if (agriculteurRepository.existsByNin(dto.nin())) {
            throw new BusinessException(
                    "Un profil agriculteur existe déjà avec ce NIN. " +
                            "Contactez l'administration si c'est une erreur."
            );
        }

        Agriculteur agriculteur = Agriculteur.builder()
                .utilisateur(utilisateur)
                .nin(dto.nin())
                .superficieHa(dto.superficieHa())
                .typeCulture(dto.typeCulture())
                .statutVerification(StatutVerification.EN_ATTENTE) // Toujours EN_ATTENTE à la création
                .build();

        agriculteur = agriculteurRepository.save(agriculteur);
        log.info("Profil agriculteur créé pour {} (NIN: {})", utilisateur.getEmail(), dto.nin());

        return mapperVersDTO(agriculteur);
    }

    /**
     * Récupère le profil d'un agriculteur par son ID.
     *
     * @param id ID de l'agriculteur
     * @return Profil complet avec utilisateur imbriqué
     * @throws ResourceNotFoundException si l'agriculteur n'existe pas
     */
    @Transactional(readOnly = true)
    public AgriculteurResponseDTO trouverParId(UUID id) {
        Agriculteur agriculteur = agriculteurRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Agriculteur introuvable avec l'ID : " + id
                ));
        return mapperVersDTO(agriculteur);
    }

    /**
     * Récupère le profil agriculteur de l'utilisateur connecté.
     *
     * Utilisé par l'agriculteur pour voir son propre profil
     * via GET /api/agriculteurs/mon-profil (token JWT).
     *
     * @param utilisateurId UUID issu du token JWT
     */
    @Transactional(readOnly = true)
    public AgriculteurResponseDTO trouverParUtilisateurId(UUID utilisateurId) {
        Agriculteur agriculteur = agriculteurRepository
                .findByUtilisateurId(utilisateurId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Aucun profil agriculteur trouvé pour cet utilisateur."
                ));
        return mapperVersDTO(agriculteur);
    }

    /**
     * Liste les agriculteurs paginés (ADMIN / DISTRIBUTEUR).
     *
     * Filtrage optionnel par région et statut de vérification.
     *
     * @param region   Région à filtrer (null = toutes régions)
     * @param statut   Statut de vérification (null = tous statuts)
     * @param pageable Pagination + tri
     */
    @Transactional(readOnly = true)
    public Page<AgriculteurResponseDTO> lister(
            String region,
            StatutVerification statut,
            Pageable pageable
    ) {
        // Filtrage combiné région + statut
        if (region != null && statut != null) {
            return agriculteurRepository
                    .findByRegionAndStatut(region, statut, pageable)
                    .map(this::mapperVersDTO);
        }

        // Filtrage par statut uniquement
        if (statut != null) {
            return agriculteurRepository
                    .findByStatutVerification(statut, pageable)
                    .map(this::mapperVersDTO);
        }

        // Aucun filtre : tous les agriculteurs
        return agriculteurRepository.findAll(pageable).map(this::mapperVersDTO);
    }

    /**
     * Modifie le profil d'un agriculteur.
     *
     * Règle : un agriculteur ne peut modifier QUE son propre profil.
     * Le NIN n'est pas modifiable après vérification.
     *
     * @param id            ID de l'agriculteur à modifier
     * @param dto           Nouvelles données
     * @param utilisateurId UUID de l'utilisateur connecté (contrôle d'accès)
     */
    @Transactional
    public AgriculteurResponseDTO modifier(UUID id, AgriculteurRequestDTO dto, UUID utilisateurId) {

        Agriculteur agriculteur = agriculteurRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Agriculteur introuvable avec l'ID : " + id
                ));

        // Contrôle d'accès : seul le propriétaire du profil peut le modifier
        // (sauf ADMIN géré par @PreAuthorize dans le Controller)
        if (!agriculteur.getUtilisateur().getId().equals(utilisateurId)) {
            throw new BusinessException(
                    "Vous ne pouvez modifier que votre propre profil agriculteur."
            );
        }

        // Le NIN ne peut pas changer si le profil est déjà vérifié
        if (agriculteur.getStatutVerification() == StatutVerification.VERIFIE
                && !agriculteur.getNin().equals(dto.nin())) {
            throw new BusinessException(
                    "Le NIN ne peut pas être modifié après vérification du dossier."
            );
        }

        agriculteur.setSuperficieHa(dto.superficieHa());
        agriculteur.setTypeCulture(dto.typeCulture());

        log.info("Profil agriculteur {} mis à jour", id);
        return mapperVersDTO(agriculteurRepository.save(agriculteur));
    }

    /**
     * Change le statut de vérification d'un dossier agriculteur.
     *
     * RÉSERVÉ À L'ADMIN. Appelé après examen manuel du dossier.
     *
     * Transitions autorisées :
     *   EN_ATTENTE → VERIFIE  (dossier accepté)
     *   EN_ATTENTE → REJETE   (dossier refusé)
     *   REJETE     → EN_ATTENTE (re-soumission après correction)
     *
     * @param id     ID de l'agriculteur
     * @param statut Nouveau statut
     */
    @Transactional
    public AgriculteurResponseDTO changerStatutVerification(
            UUID id,
            StatutVerification statut
    ) {
        Agriculteur agriculteur = agriculteurRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Agriculteur introuvable avec l'ID : " + id
                ));

        StatutVerification ancienStatut = agriculteur.getStatutVerification();
        agriculteur.setStatutVerification(statut);
        agriculteurRepository.save(agriculteur);

        log.info("Statut agriculteur {} : {} → {}", id, ancienStatut, statut);
        return mapperVersDTO(agriculteur);
    }

    // -------------------------------------------------------------------------
    // Mapper Entity → DTO (méthode interne)
    // -------------------------------------------------------------------------

    /**
     * Convertit une entité Agriculteur en DTO de réponse.
     * Inclut le profil utilisateur imbriqué (sans mot de passe).
     *
     * @param a Entité Agriculteur
     * @return DTO prêt à sérialiser en JSON
     */
    private AgriculteurResponseDTO mapperVersDTO(Agriculteur a) {
        Utilisateur u = a.getUtilisateur();
        UtilisateurResponseDTO utilisateurDTO = new UtilisateurResponseDTO(
                u.getId(), u.getNom(), u.getPrenom(), u.getEmail(),
                u.getTelephone(), u.getRole(), u.getRegion(),
                u.isActif(), u.getCreatedAt()
        );
        return new AgriculteurResponseDTO(
                a.getId(), utilisateurDTO, a.getNin(),
                a.getSuperficieHa(), a.getTypeCulture(),
                a.getStatutVerification(), a.getCreatedAt()
        );
    }
}