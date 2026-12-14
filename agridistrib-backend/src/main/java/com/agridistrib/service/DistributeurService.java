package com.agridistrib.service;

import com.agridistrib.dto.request.DistributeurRequestDTO;
import com.agridistrib.dto.response.DistributeurResponseDTO;
import com.agridistrib.dto.response.UtilisateurResponseDTO;
import com.agridistrib.entity.Distributeur;
import com.agridistrib.entity.Utilisateur;
import com.agridistrib.entity.enums.Role;
import com.agridistrib.exception.BusinessException;
import com.agridistrib.exception.ResourceNotFoundException;
import com.agridistrib.repository.DistributeurRepository;
import com.agridistrib.repository.UtilisateurRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

/**
 * Service gérant les opérations sur les profils distributeurs.
 *
 * Symétrique à AgriculteurService : un compte DISTRIBUTEUR est d'abord
 * créé par un ADMIN (POST /api/admin/users/distributeur), puis le
 * distributeur enregistre lui-même son profil (code agence, zone couverte)
 * via cet endpoint — exactement comme un agriculteur enregistre son
 * profil après inscription.
 *
 * Règles métier :
 *   - Un seul profil distributeur par utilisateur
 *   - Le code agence est unique sur toute la plateforme
 *   - Seul un utilisateur avec le rôle DISTRIBUTEUR peut créer ce profil
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class DistributeurService {

    private final DistributeurRepository distributeurRepository;
    private final UtilisateurRepository utilisateurRepository;

    /**
     * Enregistre le profil distributeur de l'utilisateur connecté.
     *
     * @param dto           Données du profil (code agence, zone couverte)
     * @param utilisateurId UUID de l'utilisateur connecté (extrait du JWT)
     * @return Profil distributeur créé
     * @throws BusinessException si l'utilisateur a déjà un profil ou code agence dupliqué
     */
    @Transactional
    public DistributeurResponseDTO creer(DistributeurRequestDTO dto, UUID utilisateurId) {

        Utilisateur utilisateur = utilisateurRepository.findById(utilisateurId)
                .orElseThrow(() -> new ResourceNotFoundException("Utilisateur introuvable."));

        if (utilisateur.getRole() != Role.DISTRIBUTEUR) {
            throw new BusinessException(
                    "Seuls les utilisateurs avec le rôle DISTRIBUTEUR peuvent créer un profil distributeur."
            );
        }

        if (distributeurRepository.findByUtilisateurId(utilisateurId).isPresent()) {
            throw new BusinessException(
                    "Vous avez déjà un profil distributeur enregistré."
            );
        }

        if (distributeurRepository.existsByCodeAgence(dto.codeAgence())) {
            throw new BusinessException(
                    "Ce code agence est déjà utilisé par un autre distributeur."
            );
        }

        Distributeur distributeur = Distributeur.builder()
                .utilisateur(utilisateur)
                .codeAgence(dto.codeAgence())
                .zoneCuverte(dto.zoneCouverte())
                .build();

        distributeur = distributeurRepository.save(distributeur);
        log.info("Profil distributeur créé pour {} (code agence: {})",
                utilisateur.getEmail(), dto.codeAgence());

        return mapperVersDTO(distributeur);
    }

    /**
     * Récupère le profil d'un distributeur par son ID.
     *
     * @param id ID du distributeur
     * @return Profil complet avec utilisateur imbriqué
     * @throws ResourceNotFoundException si le distributeur n'existe pas
     */
    @Transactional(readOnly = true)
    public DistributeurResponseDTO trouverParId(UUID id) {
        Distributeur distributeur = distributeurRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Distributeur introuvable avec l'ID : " + id
                ));
        return mapperVersDTO(distributeur);
    }

    /**
     * Récupère le profil distributeur de l'utilisateur connecté.
     *
     * @param utilisateurId UUID issu du token JWT
     */
    @Transactional(readOnly = true)
    public DistributeurResponseDTO trouverParUtilisateurId(UUID utilisateurId) {
        Distributeur distributeur = distributeurRepository
                .findByUtilisateurId(utilisateurId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Aucun profil distributeur trouvé pour cet utilisateur."
                ));
        return mapperVersDTO(distributeur);
    }

    /**
     * Liste les distributeurs, filtrés optionnellement par zone géographique.
     *
     * @param zone     Terme de recherche sur la zone couverte (null = tous)
     * @param pageable Pagination
     */
    @Transactional(readOnly = true)
    public Page<DistributeurResponseDTO> lister(String zone, Pageable pageable) {
        if (zone != null && !zone.isBlank()) {
            return distributeurRepository.rechercherParZone(zone.trim(), pageable).map(this::mapperVersDTO);
        }
        return distributeurRepository.findAll(pageable).map(this::mapperVersDTO);
    }

    // -------------------------------------------------------------------------
    // Mapper Entity → DTO (méthode interne)
    // -------------------------------------------------------------------------

    private DistributeurResponseDTO mapperVersDTO(Distributeur d) {
        Utilisateur u = d.getUtilisateur();
        UtilisateurResponseDTO utilisateurDTO = new UtilisateurResponseDTO(
                u.getId(), u.getNom(), u.getPrenom(), u.getEmail(),
                u.getTelephone(), u.getRole(), u.getRegion(),
                u.isActif(), u.getCreatedAt()
        );
        return new DistributeurResponseDTO(
                d.getId(), utilisateurDTO, d.getCodeAgence(), d.getZoneCuverte()
        );
    }
}
