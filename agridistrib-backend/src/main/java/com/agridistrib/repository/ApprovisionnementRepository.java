package com.agridistrib.repository;

import com.agridistrib.entity.Approvisionnement;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.UUID;

/** Accès à l'historique des approvisionnements, du plus récent au plus ancien. */
@Repository
public interface ApprovisionnementRepository extends JpaRepository<Approvisionnement, UUID> {

    Page<Approvisionnement> findAllByOrderByDateApprovisionnementDesc(Pageable pageable);

    Page<Approvisionnement> findByStockDistributeurIdOrderByDateApprovisionnementDesc(UUID distributeurId, Pageable pageable);
}
