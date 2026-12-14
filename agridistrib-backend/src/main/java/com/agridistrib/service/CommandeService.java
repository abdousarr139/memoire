package com.agridistrib.service;

import com.agridistrib.dto.request.CommandeRequestDTO;
import com.agridistrib.dto.response.CommandeResponseDTO;
import com.agridistrib.entity.Commande;
import com.agridistrib.entity.LigneCommande;
import com.agridistrib.entity.ProduitAgricole;
import com.agridistrib.entity.Utilisateur;
import com.agridistrib.entity.enums.Role;
import com.agridistrib.entity.enums.StatutCommande;
import com.agridistrib.entity.enums.StatutProduit;
import com.agridistrib.exception.BusinessException;
import com.agridistrib.exception.ResourceNotFoundException;
import com.agridistrib.mapper.CommandeMapper;
import com.agridistrib.repository.CommandeRepository;
import com.agridistrib.repository.ProduitAgricoleRepository;
import com.agridistrib.repository.UtilisateurRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * Service gérant les commandes de la marketplace agricole.
 *
 * Orchestration d'une commande :
 *   1. Valider chaque produit (existe, disponible, stock suffisant)
 *   2. Calculer le montant total côté serveur (jamais côté client)
 *   3. Décrémenter le stock de chaque produit commandé
 *   4. Créer la commande et ses lignes en une transaction atomique
 *   5. Marquer automatiquement les produits épuisés
 *
 * Règles métier :
 *   - Le calcul du prix est TOUJOURS fait côté serveur
 *   - Seuls l'acheteur, un vendeur concerné ou l'ADMIN peuvent annuler
 *   - Les statuts suivent une machine à états (voir TRANSITIONS)
 *   - L'annulation remet les quantités en stock
 *   - Une commande LIVREE ou ANNULEE ne peut plus être modifiée
 *   - Le stock est décrémenté dès la création (pas après paiement)
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class CommandeService {

    private final CommandeRepository commandeRepository;
    private final ProduitAgricoleRepository produitRepository;
    private final UtilisateurRepository utilisateurRepository;
    private final CommandeMapper commandeMapper;

    /**
     * Crée une nouvelle commande pour un acheteur.
     *
     * Transaction atomique : si le stock d'un produit est insuffisant
     * en cours de traitement, toute la commande est annulée.
     *
     * @param dto        Données de la commande (adresse + lignes)
     * @param acheteurId UUID de l'acheteur connecté (extrait du JWT)
     * @return Commande créée avec montant total calculé
     */
    @Transactional
    public CommandeResponseDTO creer(CommandeRequestDTO dto, UUID acheteurId) {

        Utilisateur acheteur = utilisateurRepository.findById(acheteurId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Utilisateur introuvable : " + acheteurId
                ));

        // Préparer les lignes et calculer le total
        List<LigneCommande> lignes = new ArrayList<>();
        BigDecimal montantTotal = BigDecimal.ZERO;

        for (CommandeRequestDTO.LigneCommandeRequestDTO ligneDTO : dto.lignes()) {

            // Vérifier que le produit existe et est disponible
            ProduitAgricole produit = produitRepository.findById(ligneDTO.produitId())
                    .orElseThrow(() -> new ResourceNotFoundException(
                            "Produit introuvable : " + ligneDTO.produitId()
                    ));

            if (produit.getStatut() != StatutProduit.DISPONIBLE) {
                throw new BusinessException(
                        "Le produit '" + produit.getNom() + "' n'est plus disponible."
                );
            }

            // Vérifier le stock suffisant
            if (produit.getQuantiteDisponible().compareTo(ligneDTO.quantite()) < 0) {
                throw new BusinessException(String.format(
                        "Stock insuffisant pour '%s'. Disponible : %.2f %s — Demandé : %.2f %s",
                        produit.getNom(),
                        produit.getQuantiteDisponible(), produit.getUnite(),
                        ligneDTO.quantite(), produit.getUnite()
                ));
            }

            // Décrémenter le stock du produit (atomique avec vérification)
            int miseAJour = produitRepository.decrementerStock(
                    produit.getId(),
                    ligneDTO.quantite()
            );

            if (miseAJour == 0) {
                throw new BusinessException(
                        "Stock insuffisant pour '" + produit.getNom() +
                                "' (modifié par une commande concurrente). Veuillez réessayer."
                );
            }

            // Calculer le sous-total (prix snapshot au moment de la commande)
            BigDecimal sousTotal = produit.getPrixUnitaire().multiply(ligneDTO.quantite());
            montantTotal = montantTotal.add(sousTotal);

            // Créer la ligne de commande
            LigneCommande ligne = LigneCommande.builder()
                    .produit(produit)
                    .quantite(ligneDTO.quantite())
                    .prixUnitaire(produit.getPrixUnitaire()) // Snapshot du prix actuel
                    .sousTotal(sousTotal)
                    .build();

            lignes.add(ligne);
        }

        // Créer la commande principale
        Commande commande = Commande.builder()
                .acheteur(acheteur)
                .montantTotal(montantTotal)
                .statut(StatutCommande.EN_ATTENTE)
                .adresseLivraison(dto.adresseLivraison())
                .build();

        // Associer les lignes à la commande
        for (LigneCommande ligne : lignes) {
            ligne.setCommande(commande);
        }
        commande.getLignes().addAll(lignes);

        commande = commandeRepository.save(commande);

        // Marquer automatiquement les produits maintenant épuisés
        produitRepository.marquerProduitsEpuises();

        log.info("Commande créée : id={}, acheteur={}, total={} FCFA, {} produits",
                commande.getId(), acheteurId, montantTotal, lignes.size());

        return commandeMapper.toResponse(commande);
    }

    /**
     * Récupère les commandes d'un acheteur (son historique).
     *
     * @param acheteurId UUID de l'acheteur
     * @param pageable   Pagination
     */
    @Transactional(readOnly = true)
    public Page<CommandeResponseDTO> listerMesCommandes(UUID acheteurId, Pageable pageable) {
        return commandeRepository.findByAcheteurId(acheteurId, pageable).map(commandeMapper::toResponse);
    }

    /**
     * Liste toutes les commandes de la plateforme (ADMIN).
     *
     * @param pageable Pagination
     */
    @Transactional(readOnly = true)
    public Page<CommandeResponseDTO> listerToutes(Pageable pageable) {
        return commandeRepository.findAll(pageable).map(commandeMapper::toResponse);
    }

    /**
     * Liste les commandes contenant au moins un produit de l'agriculteur
     * connecté (ses ventes), pour qu'il puisse les traiter.
     *
     * @param vendeurId UUID de l'utilisateur AGRICULTEUR connecté
     * @param pageable  Pagination
     */
    @Transactional(readOnly = true)
    public Page<CommandeResponseDTO> listerMesVentes(UUID vendeurId, Pageable pageable) {
        return commandeRepository.findByVendeurId(vendeurId, pageable).map(commandeMapper::toResponse);
    }

    /**
     * Récupère le détail d'une commande.
     *
     * Accès autorisé à : l'ADMIN, l'acheteur de la commande, et tout
     * agriculteur dont au moins un produit figure dans la commande.
     *
     * @param commandeId ID de la commande
     * @param userId     UUID de l'utilisateur connecté (contrôle d'accès)
     * @param isAdmin    true si l'appelant est ADMIN (accès total)
     */
    @Transactional(readOnly = true)
    public CommandeResponseDTO trouverParId(UUID commandeId, UUID userId, boolean isAdmin) {

        Commande commande = chargerCommande(commandeId);

        if (!isAdmin && !estAcheteur(commande, userId) && !estVendeur(commande, userId)) {
            throw new BusinessException(
                    "Accès refusé : cette commande ne vous concerne pas."
            );
        }

        return commandeMapper.toResponse(commande);
    }

    /**
     * Fait avancer une commande dans son cycle de vie.
     *
     * Cycle de vie (seules ces transitions sont acceptées, pour tous) :
     *   EN_ATTENTE   → CONFIRMEE | ANNULEE
     *   CONFIRMEE    → EN_LIVRAISON | ANNULEE
     *   EN_LIVRAISON → LIVREE
     *   LIVREE, ANNULEE : états finaux
     *
     * Droits :
     *   ADMIN       : toutes les commandes
     *   AGRICULTEUR : uniquement les commandes contenant ses produits
     *
     * @param commandeId ID de la commande
     * @param statut     Nouveau statut
     * @param auteur     Utilisateur connecté qui demande le changement
     */
    @Transactional
    public CommandeResponseDTO changerStatut(UUID commandeId, StatutCommande statut, Utilisateur auteur) {

        Commande commande = chargerCommande(commandeId);

        boolean isAdmin = auteur.getRole() == Role.ADMIN;
        if (!isAdmin && !estVendeur(commande, auteur.getId())) {
            throw new BusinessException(
                    "Accès refusé : cette commande ne contient aucun de vos produits."
            );
        }

        return appliquerTransition(commande, statut);
    }

    /**
     * Annule une commande et remet les quantités en stock.
     *
     * Peut annuler : l'acheteur, un vendeur concerné, ou l'ADMIN —
     * uniquement tant que la commande n'est pas partie en livraison.
     *
     * @param commandeId ID de la commande
     * @param auteur     Utilisateur connecté qui demande l'annulation
     */
    @Transactional
    public CommandeResponseDTO annuler(UUID commandeId, Utilisateur auteur) {

        Commande commande = chargerCommande(commandeId);

        boolean isAdmin = auteur.getRole() == Role.ADMIN;
        if (!isAdmin && !estAcheteur(commande, auteur.getId()) && !estVendeur(commande, auteur.getId())) {
            throw new BusinessException(
                    "Accès refusé : cette commande ne vous concerne pas."
            );
        }

        return appliquerTransition(commande, StatutCommande.ANNULEE);
    }

    // -------------------------------------------------------------------------
    // Règles internes
    // -------------------------------------------------------------------------

    /** Transitions autorisées depuis chaque statut (machine à états). */
    private static final Map<StatutCommande, Set<StatutCommande>> TRANSITIONS = Map.of(
            StatutCommande.EN_ATTENTE,   EnumSet.of(StatutCommande.CONFIRMEE, StatutCommande.ANNULEE),
            StatutCommande.CONFIRMEE,    EnumSet.of(StatutCommande.EN_LIVRAISON, StatutCommande.ANNULEE),
            StatutCommande.EN_LIVRAISON, EnumSet.of(StatutCommande.LIVREE),
            StatutCommande.LIVREE,       EnumSet.noneOf(StatutCommande.class),
            StatutCommande.ANNULEE,      EnumSet.noneOf(StatutCommande.class)
    );

    /**
     * Vérifie que la transition est permise, l'applique, et remet le stock
     * si la commande est annulée.
     */
    private CommandeResponseDTO appliquerTransition(Commande commande, StatutCommande nouveau) {

        StatutCommande actuel = commande.getStatut();
        if (!TRANSITIONS.get(actuel).contains(nouveau)) {
            throw new BusinessException(String.format(
                    "Transition impossible : %s → %s.", actuel, nouveau
            ));
        }

        if (nouveau == StatutCommande.ANNULEE) {
            remettreEnStock(commande);
        }

        commande.setStatut(nouveau);
        log.info("Statut commande {} : {} → {}", commande.getId(), actuel, nouveau);
        return commandeMapper.toResponse(commandeRepository.save(commande));
    }

    /**
     * Rend au stock les quantités de chaque ligne (pendant de creer()),
     * puis remet en vente les produits qui étaient épuisés.
     */
    private void remettreEnStock(Commande commande) {
        for (LigneCommande ligne : commande.getLignes()) {
            produitRepository.incrementerStock(ligne.getProduit().getId(), ligne.getQuantite());
        }
        produitRepository.remettreEnVenteProduitsReapprovisionnes();
    }

    private Commande chargerCommande(UUID commandeId) {
        return commandeRepository.findById(commandeId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Commande introuvable : " + commandeId
                ));
    }

    private boolean estAcheteur(Commande commande, UUID userId) {
        return commande.getAcheteur().getId().equals(userId);
    }

    /** true si au moins une ligne porte sur un produit de cet utilisateur. */
    private boolean estVendeur(Commande commande, UUID userId) {
        return commande.getLignes().stream()
                .anyMatch(l -> l.getProduit().getAgriculteur().getUtilisateur().getId().equals(userId));
    }
}
