package com.agridistrib.service;

import com.agridistrib.entity.Agriculteur;
import com.agridistrib.entity.Commande;
import com.agridistrib.entity.LigneCommande;
import com.agridistrib.entity.Paiement;
import com.agridistrib.entity.ProduitAgricole;
import com.agridistrib.entity.Utilisateur;
import com.agridistrib.entity.enums.MethodePaiement;
import com.agridistrib.entity.enums.Role;
import com.agridistrib.entity.enums.StatutCommande;
import com.agridistrib.entity.enums.StatutPaiement;
import com.agridistrib.exception.BusinessException;
import com.agridistrib.repository.CommandeRepository;
import com.agridistrib.repository.PaiementRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

/**
 * Tests unitaires des règles de paiement : propriété de la commande,
 * paiement unique par commande et respect du cycle de vie.
 */
@ExtendWith(MockitoExtension.class)
class PaiementServiceTest {

    @Mock private PaiementRepository paiementRepository;
    @Mock private CommandeRepository commandeRepository;

    @InjectMocks private PaiementService paiementService;

    private Utilisateur acheteur;
    private Utilisateur vendeur;
    private Utilisateur autreAcheteur;

    @BeforeEach
    void setUp() {
        acheteur      = utilisateur(Role.ACHETEUR);
        vendeur       = utilisateur(Role.AGRICULTEUR);
        autreAcheteur = utilisateur(Role.ACHETEUR);
    }

    @Test
    void initierReutiliseLePaiementEnAttenteAuLieuDeLeDupliquer() {
        Commande commande = commande(StatutCommande.EN_ATTENTE);
        Paiement existant = paiement(commande, StatutPaiement.EN_ATTENTE);
        existant.setMethode(MethodePaiement.WAVE);
        when(commandeRepository.findById(commande.getId())).thenReturn(Optional.of(commande));
        when(paiementRepository.findByCommandeId(commande.getId())).thenReturn(Optional.of(existant));
        when(paiementRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

        paiementService.initier(commande.getId(), MethodePaiement.ORANGE_MONEY, acheteur.getId());

        verify(paiementRepository).save(existant);
        assertThat(existant.getMethode()).isEqualTo(MethodePaiement.ORANGE_MONEY);
    }

    @Test
    void initierRefuseUneCommandeQuiNEstPlusEnAttente() {
        Commande commande = commande(StatutCommande.EN_LIVRAISON);
        when(commandeRepository.findById(commande.getId())).thenReturn(Optional.of(commande));

        assertThatThrownBy(() -> paiementService.initier(commande.getId(), MethodePaiement.WAVE, acheteur.getId()))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("en attente");
        verify(paiementRepository, never()).save(any());
    }

    @Test
    void confirmerRefuseUnUtilisateurQuiNEstPasLAcheteur() {
        Paiement paiement = paiement(commande(StatutCommande.EN_ATTENTE), StatutPaiement.EN_ATTENTE);
        when(paiementRepository.findById(paiement.getId())).thenReturn(Optional.of(paiement));

        assertThatThrownBy(() -> paiementService.confirmer(paiement.getId(), "WAVE-TXN-1", autreAcheteur))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("Accès refusé");
        assertThat(paiement.getStatut()).isEqualTo(StatutPaiement.EN_ATTENTE);
    }

    @Test
    void confirmerPasseLaCommandeEnAttenteEnConfirmee() {
        Commande commande = commande(StatutCommande.EN_ATTENTE);
        Paiement paiement = paiement(commande, StatutPaiement.EN_ATTENTE);
        when(paiementRepository.findById(paiement.getId())).thenReturn(Optional.of(paiement));

        paiementService.confirmer(paiement.getId(), "WAVE-TXN-2", acheteur);

        assertThat(paiement.getStatut()).isEqualTo(StatutPaiement.REUSSI);
        assertThat(commande.getStatut()).isEqualTo(StatutCommande.CONFIRMEE);
    }

    @Test
    void confirmerNeFaitPasReculerUneCommandeDejaAvancee() {
        Commande commande = commande(StatutCommande.EN_LIVRAISON);
        Paiement paiement = paiement(commande, StatutPaiement.EN_ATTENTE);
        when(paiementRepository.findById(paiement.getId())).thenReturn(Optional.of(paiement));

        paiementService.confirmer(paiement.getId(), "WAVE-TXN-3", acheteur);

        assertThat(paiement.getStatut()).isEqualTo(StatutPaiement.REUSSI);
        assertThat(commande.getStatut()).isEqualTo(StatutCommande.EN_LIVRAISON);
    }

    @Test
    void especesConfirmeesParLeVendeurSansReference() {
        Commande commande = commande(StatutCommande.EN_ATTENTE);
        Paiement paiement = paiement(commande, StatutPaiement.EN_ATTENTE);
        paiement.setMethode(MethodePaiement.ESPECES);
        when(paiementRepository.findById(paiement.getId())).thenReturn(Optional.of(paiement));

        paiementService.confirmer(paiement.getId(), null, vendeur);

        assertThat(paiement.getStatut()).isEqualTo(StatutPaiement.REUSSI);
        assertThat(paiement.getReferenceTransaction()).isNull();
        assertThat(commande.getStatut()).isEqualTo(StatutCommande.CONFIRMEE);
    }

    @Test
    void especesNePeuventPasEtreConfirmeesParLAcheteur() {
        Commande commande = commande(StatutCommande.EN_ATTENTE);
        Paiement paiement = paiement(commande, StatutPaiement.EN_ATTENTE);
        paiement.setMethode(MethodePaiement.ESPECES);
        when(paiementRepository.findById(paiement.getId())).thenReturn(Optional.of(paiement));

        assertThatThrownBy(() -> paiementService.confirmer(paiement.getId(), "REF", acheteur))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("vendeur");
        assertThat(paiement.getStatut()).isEqualTo(StatutPaiement.EN_ATTENTE);
    }

    @Test
    void paiementElectroniqueExigeUneReference() {
        Commande commande = commande(StatutCommande.EN_ATTENTE);
        Paiement paiement = paiement(commande, StatutPaiement.EN_ATTENTE);
        when(paiementRepository.findById(paiement.getId())).thenReturn(Optional.of(paiement));

        assertThatThrownBy(() -> paiementService.confirmer(paiement.getId(), "  ", acheteur))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("référence");
    }

    @Test
    void consultationReserveeAuxPersonnesConcernees() {
        Commande commande = commande(StatutCommande.CONFIRMEE);
        Paiement paiement = paiement(commande, StatutPaiement.REUSSI);
        when(paiementRepository.findByCommandeId(commande.getId())).thenReturn(Optional.of(paiement));

        assertThat(paiementService.trouverParCommande(commande.getId(), acheteur)).isNotNull();
        assertThat(paiementService.trouverParCommande(commande.getId(), vendeur)).isNotNull();
        assertThatThrownBy(() -> paiementService.trouverParCommande(commande.getId(), autreAcheteur))
                .isInstanceOf(BusinessException.class);
    }

    // -------------------------------------------------------------------------

    private Utilisateur utilisateur(Role role) {
        return Utilisateur.builder()
                .id(UUID.randomUUID())
                .email(UUID.randomUUID() + "@test.sn")
                .role(role)
                .build();
    }

    private Commande commande(StatutCommande statut) {
        ProduitAgricole produit = ProduitAgricole.builder()
                .id(UUID.randomUUID())
                .agriculteur(Agriculteur.builder().id(UUID.randomUUID()).utilisateur(vendeur).build())
                .nom("Oignons")
                .build();
        Commande commande = Commande.builder()
                .id(UUID.randomUUID())
                .acheteur(acheteur)
                .statut(statut)
                .montantTotal(new BigDecimal("2000"))
                .build();
        commande.getLignes().add(LigneCommande.builder()
                .commande(commande)
                .produit(produit)
                .quantite(new BigDecimal("4"))
                .prixUnitaire(new BigDecimal("500"))
                .sousTotal(new BigDecimal("2000"))
                .build());
        return commande;
    }

    private Paiement paiement(Commande commande, StatutPaiement statut) {
        return Paiement.builder()
                .id(UUID.randomUUID())
                .commande(commande)
                .montant(commande.getMontantTotal())
                .methode(MethodePaiement.WAVE)
                .statut(statut)
                .build();
    }
}
