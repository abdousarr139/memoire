package com.agridistrib.service;

import com.agridistrib.dto.response.PaiementResponseDTO;
import com.agridistrib.entity.Commande;
import com.agridistrib.entity.Paiement;
import com.agridistrib.entity.Utilisateur;
import com.agridistrib.entity.enums.MethodePaiement;
import com.agridistrib.entity.enums.Role;
import com.agridistrib.entity.enums.StatutCommande;
import com.agridistrib.entity.enums.StatutPaiement;
import com.agridistrib.exception.BusinessException;
import com.agridistrib.exception.ResourceNotFoundException;
import com.agridistrib.repository.CommandeRepository;
import com.agridistrib.repository.PaiementRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.UUID;

/**
 * Service gérant les transactions de paiement.
 *
 * Flux de paiement AgriDistrib :
 *   1. L'acheteur passe une commande (statut EN_ATTENTE)
 *   2. Il initie un paiement (Wave, Orange Money, etc.)
 *      → Paiement créé en base (statut EN_ATTENTE)
 *   3. Paiement électronique : l'acheteur saisit la référence de l'opérateur
 *      (ou, plus tard, un webhook de l'opérateur)
 *      Paiement en espèces : le vendeur confirme la réception de l'argent,
 *      à la livraison, sans référence
 *      → PATCH /api/paiements/{id}/confirmer
 *      → Paiement passe en REUSSI
 *      → Commande en attente passe automatiquement en CONFIRMEE
 *
 * Idempotence :
 *   La referenceTransaction est unique en base. Si l'opérateur envoie
 *   deux fois la confirmation, le second appel est ignoré gracieusement.
 *
 * Note : L'intégration réelle avec Wave/Orange Money nécessite
 * leurs SDKs respectifs. Ce service gère la logique côté AgriDistrib.
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class PaiementService {

    private final PaiementRepository paiementRepository;
    private final CommandeRepository commandeRepository;

    /**
     * Initie un paiement pour une commande.
     *
     * Crée un enregistrement de paiement en statut EN_ATTENTE.
     * Une commande ne peut avoir qu'un seul paiement actif.
     *
     * @param commandeId ID de la commande à payer
     * @param methode    Méthode de paiement choisie (WAVE, ORANGE_MONEY...)
     * @param acheteurId UUID de l'acheteur connecté (contrôle d'accès)
     * @return Paiement créé en attente de confirmation
     */
    @Transactional
    public PaiementResponseDTO initier(UUID commandeId, MethodePaiement methode, UUID acheteurId) {

        Commande commande = commandeRepository.findById(commandeId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Commande introuvable : " + commandeId
                ));

        // Contrôle d'accès : seul l'acheteur de la commande peut la payer
        if (!commande.getAcheteur().getId().equals(acheteurId)) {
            throw new BusinessException(
                    "Accès refusé : vous ne pouvez payer que vos propres commandes."
            );
        }

        // Vérifier que la commande est payable
        if (commande.getStatut() == StatutCommande.ANNULEE) {
            throw new BusinessException("Une commande annulée ne peut pas être payée.");
        }

        if (commande.getStatut() != StatutCommande.EN_ATTENTE) {
            throw new BusinessException(
                    "Seule une commande en attente peut être payée (statut actuel : " +
                            commande.getStatut() + ")."
            );
        }

        // Une commande n'a qu'un paiement (contrainte uk_paiement_commande) :
        // un paiement déjà initié mais non confirmé est réutilisé, avec la
        // nouvelle méthode, au lieu d'en créer un second.
        Paiement paiement = paiementRepository.findByCommandeId(commandeId).orElse(null);

        if (paiement != null && paiement.getStatut() == StatutPaiement.REUSSI) {
            throw new BusinessException(
                    "Cette commande a déjà été payée avec succès (ref: " +
                            paiement.getReferenceTransaction() + ")."
            );
        }

        if (paiement == null) {
            paiement = Paiement.builder()
                    .commande(commande)
                    .build();
        }
        paiement.setMontant(commande.getMontantTotal());
        paiement.setMethode(methode);
        paiement.setStatut(StatutPaiement.EN_ATTENTE);

        paiement = paiementRepository.save(paiement);

        log.info("Paiement initié : commande={}, methode={}, montant={} FCFA",
                commandeId, methode, commande.getMontantTotal());

        return toResponse(paiement);
    }

    /**
     * Confirme un paiement après validation de l'opérateur mobile.
     *
     * Peut être appelé :
     *   - Manuellement par l'acheteur avec sa référence de transaction
     *   - Automatiquement par un webhook de l'opérateur mobile
     *
     * Idempotent : si la référence existe déjà (double appel), on retourne
     * le paiement existant sans créer de doublon.
     *
     * @param paiementId          ID du paiement à confirmer
     * @param referenceTransaction Référence unique retournée par l'opérateur
     * @return Paiement mis à jour en REUSSI
     */
    @Transactional
    public PaiementResponseDTO confirmer(UUID paiementId, String referenceTransaction, Utilisateur auteur) {

        Paiement paiement = paiementRepository.findById(paiementId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Paiement introuvable : " + paiementId
                ));

        boolean especes = paiement.getMethode() == MethodePaiement.ESPECES;
        boolean admin = auteur.getRole() == Role.ADMIN;

        if (especes) {
            // Espèces : il n'y a pas de référence d'opérateur. C'est le vendeur
            // (ou l'ADMIN) qui confirme avoir reçu l'argent, pas l'acheteur.
            boolean vendeur = paiement.getCommande().getLignes().stream().anyMatch(l ->
                    l.getProduit().getAgriculteur().getUtilisateur().getId().equals(auteur.getId()));
            if (!admin && !vendeur) {
                throw new BusinessException(
                        "Un paiement en espèces est confirmé par le vendeur, à la réception de l'argent."
                );
            }
            referenceTransaction = null;
        } else {
            // Paiement électronique : seul l'acheteur de la commande (ou l'ADMIN) confirme
            if (!admin && !paiement.getCommande().getAcheteur().getId().equals(auteur.getId())) {
                throw new BusinessException(
                        "Accès refusé : vous ne pouvez confirmer que le paiement de vos propres commandes."
                );
            }
            if (referenceTransaction == null || referenceTransaction.isBlank()) {
                throw new BusinessException("La référence de la transaction est obligatoire.");
            }
            referenceTransaction = referenceTransaction.trim();
        }

        // Idempotence : si déjà confirmé avec la même référence, on retourne l'existant
        if (paiement.getStatut() == StatutPaiement.REUSSI) {
            log.info("Paiement {} déjà confirmé (idempotence)", paiementId);
            return toResponse(paiement);
        }

        if (paiement.getStatut() == StatutPaiement.REMBOURSE) {
            throw new BusinessException("Ce paiement a déjà été remboursé.");
        }

        // Une commande annulée (stock déjà remis en vente) ne doit pas être
        // réactivée en CONFIRMEE par une confirmation tardive.
        if (paiement.getCommande().getStatut() == StatutCommande.ANNULEE) {
            throw new BusinessException("La commande associée a été annulée.");
        }

        // Vérifier l'unicité de la référence transaction (anti-doublon)
        if (referenceTransaction != null &&
                paiementRepository.existsByReferenceTransaction(referenceTransaction)) {

            Paiement existant = paiementRepository
                    .findByReferenceTransaction(referenceTransaction)
                    .orElse(null);

            // Si c'est un autre paiement avec la même référence → fraude potentielle
            if (existant != null && !existant.getId().equals(paiementId)) {
                throw new BusinessException(
                        "La référence de transaction '" + referenceTransaction +
                                "' est déjà utilisée par un autre paiement."
                );
            }
        }

        // Confirmer le paiement
        paiement.setStatut(StatutPaiement.REUSSI);
        paiement.setReferenceTransaction(referenceTransaction);
        paiement.setDatePaiement(LocalDateTime.now());
        paiementRepository.save(paiement);

        // Une commande en attente passe en CONFIRMEE. Si le vendeur l'a déjà fait
        // avancer entre-temps, on ne la fait pas reculer dans son cycle de vie.
        Commande commande = paiement.getCommande();
        if (commande.getStatut() == StatutCommande.EN_ATTENTE) {
            commande.setStatut(StatutCommande.CONFIRMEE);
            commandeRepository.save(commande);
        }

        log.info("Paiement confirmé : paiement={}, ref={}, commande={}",
                paiementId, referenceTransaction, commande.getId());

        return toResponse(paiement);
    }

    /**
     * Récupère le paiement associé à une commande.
     *
     * @param commandeId ID de la commande
     * @return Paiement associé
     * @throws ResourceNotFoundException si pas de paiement initié
     */
    @Transactional(readOnly = true)
    public PaiementResponseDTO trouverParCommande(UUID commandeId, Utilisateur auteur) {
        Paiement paiement = paiementRepository.findByCommandeId(commandeId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Aucun paiement trouvé pour la commande : " + commandeId
                ));

        // Mêmes droits que pour la commande : ADMIN, acheteur ou vendeur concerné
        Commande commande = paiement.getCommande();
        UUID userId = auteur.getId();
        boolean autorise = auteur.getRole() == Role.ADMIN
                || commande.getAcheteur().getId().equals(userId)
                || commande.getLignes().stream().anyMatch(l ->
                        l.getProduit().getAgriculteur().getUtilisateur().getId().equals(userId));
        if (!autorise) {
            throw new BusinessException("Accès refusé : cette commande ne vous concerne pas.");
        }
        return toResponse(paiement);
    }

    private PaiementResponseDTO toResponse(Paiement paiement) {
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