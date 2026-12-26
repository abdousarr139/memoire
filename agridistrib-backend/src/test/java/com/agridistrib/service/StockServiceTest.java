package com.agridistrib.service;

import com.agridistrib.entity.Approvisionnement;
import com.agridistrib.entity.Distributeur;
import com.agridistrib.entity.Intrant;
import com.agridistrib.entity.Stock;
import com.agridistrib.entity.Utilisateur;
import com.agridistrib.entity.enums.Role;
import com.agridistrib.exception.BusinessException;
import com.agridistrib.mapper.StockMapper;
import com.agridistrib.repository.ApprovisionnementRepository;
import com.agridistrib.repository.DistributeurRepository;
import com.agridistrib.repository.IntrantRepository;
import com.agridistrib.repository.StockRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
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
 * Tests unitaires de l'approvisionnement : mise à jour du stock et
 * enregistrement de chaque approvisionnement dans l'historique.
 */
@ExtendWith(MockitoExtension.class)
class StockServiceTest {

    @Mock private StockRepository stockRepository;
    @Mock private ApprovisionnementRepository approvisionnementRepository;
    @Mock private DistributeurRepository distributeurRepository;
    @Mock private IntrantRepository intrantRepository;
    @Mock private StockMapper stockMapper;

    @InjectMocks private StockService stockService;

    private Utilisateur admin;
    private Distributeur distributeur;
    private Intrant intrant;

    @BeforeEach
    void setUp() {
        admin = Utilisateur.builder().id(UUID.randomUUID()).role(Role.ADMIN).build();
        distributeur = Distributeur.builder().id(UUID.randomUUID()).build();
        intrant = Intrant.builder().id(UUID.randomUUID()).nom("Urée 46 %").build();
    }

    @Test
    void approvisionnerUnStockExistantAjouteLaQuantiteEtGardeLaTrace() {
        Stock stock = Stock.builder().id(UUID.randomUUID()).distributeur(distributeur).intrant(intrant)
                .quantiteDisponible(new BigDecimal("40")).quantiteInitiale(new BigDecimal("100")).build();
        when(distributeurRepository.findById(distributeur.getId())).thenReturn(Optional.of(distributeur));
        when(intrantRepository.findById(intrant.getId())).thenReturn(Optional.of(intrant));
        when(stockRepository.findByDistributeurIdAndIntrantId(distributeur.getId(), intrant.getId()))
                .thenReturn(Optional.of(stock));
        when(stockRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

        stockService.approvisionner(distributeur.getId(), intrant.getId(), new BigDecimal("60"), admin);

        assertThat(stock.getQuantiteDisponible()).isEqualByComparingTo("100");
        ArgumentCaptor<Approvisionnement> trace = ArgumentCaptor.forClass(Approvisionnement.class);
        verify(approvisionnementRepository).save(trace.capture());
        assertThat(trace.getValue().getStock()).isSameAs(stock);
        assertThat(trace.getValue().getQuantite()).isEqualByComparingTo("60");
        assertThat(trace.getValue().getAdministrateur()).isSameAs(admin);
    }

    @Test
    void approvisionnerRefuseUneQuantiteNulleSansRienEnregistrer() {
        assertThatThrownBy(() -> stockService.approvisionner(distributeur.getId(), intrant.getId(), BigDecimal.ZERO, admin))
                .isInstanceOf(BusinessException.class);
        verify(stockRepository, never()).save(any());
        verify(approvisionnementRepository, never()).save(any());
    }
}
