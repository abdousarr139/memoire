package com.agridistrib.service;

import com.agridistrib.dto.request.CommandeRequestDTO;
import com.agridistrib.dto.request.CommandeRequestDTO.LigneCommandeRequestDTO;
import com.agridistrib.entity.Agriculteur;
import com.agridistrib.entity.Commande;
import com.agridistrib.entity.LigneCommande;
import com.agridistrib.entity.ProduitAgricole;
import com.agridistrib.entity.Utilisateur;
import com.agridistrib.entity.enums.Role;
import com.agridistrib.entity.enums.StatutCommande;
import com.agridistrib.entity.enums.StatutProduit;
import com.agridistrib.exception.BusinessException;
import com.agridistrib.mapper.CommandeMapper;
import com.agridistrib.repository.CommandeRepository;
import com.agridistrib.repository.ProduitAgricoleRepository;
import com.agridistrib.repository.UtilisateurRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

/**
 * Tests unitaires des règles métier de CommandeService.
 *
 * Les repositories sont simulés (Mockito) : on vérifie la logique du
 * service seule, sans base de données.
 */
@ExtendWith(MockitoExtension.class)
class CommandeServiceTest {

    @Mock private CommandeRepository commandeRepository;
    @Mock private ProduitAgricoleRepository produitRepository;
    @Mock private UtilisateurRepository utilisateurRepository;
    @Mock private CommandeMapper commandeMapper;

    @InjectMocks private CommandeService commandeService;

    private Utilisateur acheteur;
    private Utilisateur vendeur;
    private Utilisateur autreAgriculteur;
    private Utilisateur admin;
    private ProduitAgricole produit;

    @BeforeEach
    void setUp() {
        acheteur         = utilisateur(Role.ACHETEUR);
        vendeur          = utilisateur(Role.AGRICULTEUR);
        autreAgriculteur = utilisateur(Role.AGRICULTEUR);
        admin            = utilisateur(Role.ADMIN);

        produit = ProduitAgricole.builder()
                .id(UUID.randomUUID())
                .agriculteur(Agriculteur.builder().id(UUID.randomUUID()).utilisateur(vendeur).build())
                .nom("Oignons")
                .unite("kg")
                .prixUnitaire(new BigDecimal("500"))
                .quantiteDisponible(new BigDecimal("100"))
                .statut(StatutProduit.DISPONIBLE)
                .build();
    }

    // -------------------------------------------------------------------------
    // Création
    // -------------------------------------------------------------------------

    @Nested
    class Creation {

        @Test
        void calculeLeMontantCoteServeurEtDecrementeLeStock() {
            when(utilisateurRepository.findById(acheteur.getId())).thenReturn(Optional.of(acheteur));
            when(produitRepository.findById(produit.getId())).thenReturn(Optional.of(produit));
            when(produitRepository.decrementerStock(produit.getId(), new BigDecimal("4"))).thenReturn(1);
            when(commandeRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

            commandeService.creer(requete(new BigDecimal("4")), acheteur.getId());

            ArgumentCaptor<Commande> captor = ArgumentCaptor.forClass(Commande.class);
            verify(commandeRepository).save(captor.capture());
            Commande creee = captor.getValue();

            assertThat(creee.getMontantTotal()).isEqualByComparingTo("2000"); // 4 × 500
            assertThat(creee.getStatut()).isEqualTo(StatutCommande.EN_ATTENTE);
            assertThat(creee.getLignes()).hasSize(1);
            verify(produitRepository).marquerProduitsEpuises();
        }

        @Test
        void refuseSiStockInsuffisant() {
            when(utilisateurRepository.findById(acheteur.getId())).thenReturn(Optional.of(acheteur));
            when(produitRepository.findById(produit.getId())).thenReturn(Optional.of(produit));

            assertThatThrownBy(() -> commandeService.creer(requete(new BigDecimal("150")), acheteur.getId()))
                    .isInstanceOf(BusinessException.class)
                    .hasMessageContaining("Stock insuffisant");

            verify(produitRepository, never()).decrementerStock(any(), any());
            verify(commandeRepository, never()).save(any());
        }

        @Test
        void refuseSiCommandeConcurrenteAVideLeStock() {
            when(utilisateurRepository.findById(acheteur.getId())).thenReturn(Optional.of(acheteur));
            when(produitRepository.findById(produit.getId())).thenReturn(Optional.of(produit));
            // L'UPDATE conditionnel ne touche aucune ligne : stock pris entre-temps
            when(produitRepository.decrementerStock(any(), any())).thenReturn(0);

            assertThatThrownBy(() -> commandeService.creer(requete(new BigDecimal("4")), acheteur.getId()))
                    .isInstanceOf(BusinessException.class)
                    .hasMessageContaining("concurrente");

            verify(commandeRepository, never()).save(any());
        }

        @Test
        void refuseUnProduitNonDisponible() {
            produit.setStatut(StatutProduit.SUSPENDU);
            when(utilisateurRepository.findById(acheteur.getId())).thenReturn(Optional.of(acheteur));
            when(produitRepository.findById(produit.getId())).thenReturn(Optional.of(produit));

            assertThatThrownBy(() -> commandeService.creer(requete(BigDecimal.ONE), acheteur.getId()))
                    .isInstanceOf(BusinessException.class)
                    .hasMessageContaining("plus disponible");
        }
    }

    // -------------------------------------------------------------------------
    // Changement de statut
    // -------------------------------------------------------------------------

    @Nested
    class ChangementStatut {

        @Test
        void leVendeurFaitAvancerSaCommande() {
            Commande commande = commande(StatutCommande.EN_ATTENTE);

            commandeService.changerStatut(commande.getId(), StatutCommande.CONFIRMEE, vendeur);

            assertThat(commande.getStatut()).isEqualTo(StatutCommande.CONFIRMEE);
        }

        @Test
        void unAgriculteurNePeutPasModifierLaCommandeDUnAutre() {
            Commande commande = commande(StatutCommande.EN_ATTENTE);

            assertThatThrownBy(() ->
                    commandeService.changerStatut(commande.getId(), StatutCommande.CONFIRMEE, autreAgriculteur))
                    .isInstanceOf(BusinessException.class)
                    .hasMessageContaining("Accès refusé");

            assertThat(commande.getStatut()).isEqualTo(StatutCommande.EN_ATTENTE);
        }

        @Test
        void onNePeutPasSauterDesEtapes() {
            Commande commande = commande(StatutCommande.EN_ATTENTE);

            assertThatThrownBy(() ->
                    commandeService.changerStatut(commande.getId(), StatutCommande.LIVREE, vendeur))
                    .isInstanceOf(BusinessException.class)
                    .hasMessageContaining("Transition impossible");
        }

        @Test
        void memeLAdminRespecteLeCycleDeVie() {
            Commande commande = commande(StatutCommande.LIVREE);

            assertThatThrownBy(() ->
                    commandeService.changerStatut(commande.getId(), StatutCommande.EN_ATTENTE, admin))
                    .isInstanceOf(BusinessException.class)
                    .hasMessageContaining("Transition impossible");
        }

        @Test
        void lAdminPeutModifierNimporteQuelleCommande() {
            Commande commande = commande(StatutCommande.CONFIRMEE);

            commandeService.changerStatut(commande.getId(), StatutCommande.EN_LIVRAISON, admin);

            assertThat(commande.getStatut()).isEqualTo(StatutCommande.EN_LIVRAISON);
        }
    }

    // -------------------------------------------------------------------------
    // Annulation
    // -------------------------------------------------------------------------

    @Nested
    class Annulation {

        @Test
        void lAcheteurAnnuleEtLeStockEstRestitue() {
            Commande commande = commande(StatutCommande.EN_ATTENTE);

            commandeService.annuler(commande.getId(), acheteur);

            assertThat(commande.getStatut()).isEqualTo(StatutCommande.ANNULEE);
            verify(produitRepository).incrementerStock(produit.getId(), new BigDecimal("4"));
            verify(produitRepository).remettreEnVenteProduitsReapprovisionnes();
        }

        @Test
        void unInconnuNePeutPasAnnuler() {
            Commande commande = commande(StatutCommande.EN_ATTENTE);
            Utilisateur inconnu = utilisateur(Role.ACHETEUR);

            assertThatThrownBy(() -> commandeService.annuler(commande.getId(), inconnu))
                    .isInstanceOf(BusinessException.class)
                    .hasMessageContaining("Accès refusé");

            verify(produitRepository, never()).incrementerStock(any(), any());
        }

        @Test
        void impossibleDAnnulerUneCommandeEnLivraison() {
            Commande commande = commande(StatutCommande.EN_LIVRAISON);

            assertThatThrownBy(() -> commandeService.annuler(commande.getId(), acheteur))
                    .isInstanceOf(BusinessException.class)
                    .hasMessageContaining("Transition impossible");

            verify(produitRepository, never()).incrementerStock(any(), any());
        }

        @Test
        void uneDoubleAnnulationNeRestituePasDeuxFoisLeStock() {
            Commande commande = commande(StatutCommande.ANNULEE);

            assertThatThrownBy(() -> commandeService.annuler(commande.getId(), acheteur))
                    .isInstanceOf(BusinessException.class);

            verify(produitRepository, never()).incrementerStock(any(), any());
        }
    }

    // -------------------------------------------------------------------------
    // Consultation
    // -------------------------------------------------------------------------

    @Nested
    class Consultation {

        @Test
        void leVendeurVoitLeDetailDeSaVente() {
            Commande commande = commande(StatutCommande.EN_ATTENTE);

            commandeService.trouverParId(commande.getId(), vendeur.getId(), false);

            verify(commandeMapper).toResponse(commande);
        }

        @Test
        void unTiersNeVoitPasLaCommande() {
            Commande commande = commande(StatutCommande.EN_ATTENTE);

            assertThatThrownBy(() ->
                    commandeService.trouverParId(commande.getId(), autreAgriculteur.getId(), false))
                    .isInstanceOf(BusinessException.class)
                    .hasMessageContaining("Accès refusé");
        }
    }

    // -------------------------------------------------------------------------
    // Helpers
    // -------------------------------------------------------------------------

    private Utilisateur utilisateur(Role role) {
        return Utilisateur.builder()
                .id(UUID.randomUUID())
                .email(UUID.randomUUID() + "@test.sn")
                .role(role)
                .build();
    }

    private CommandeRequestDTO requete(BigDecimal quantite) {
        return new CommandeRequestDTO(
                "Thiès, quartier Escale",
                List.of(new LigneCommandeRequestDTO(produit.getId(), quantite))
        );
    }

    /** Commande existante de 4 kg du produit du vendeur, passée par l'acheteur. */
    private Commande commande(StatutCommande statut) {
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

        lenient().when(commandeRepository.findById(commande.getId())).thenReturn(Optional.of(commande));
        lenient().when(commandeRepository.save(commande)).thenReturn(commande);
        return commande;
    }
}
