package com.agridistrib.repository;

import com.agridistrib.entity.Intrant;
import com.agridistrib.entity.enums.TypeIntrant;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.UUID;

/**
 * Repository pour la gestion du référentiel d'intrants agricoles.
 *
 * Les intrants (engrais, semences...) sont des données de référence
 * créées par l'ADMIN. Elles changent rarement, ce qui les rend
 * bonnes candidates pour le cache Redis.
 */
@Repository
public interface IntrantRepository extends JpaRepository<Intrant, UUID> {

    /**
     * Liste tous les intrants d'un type donné.
     *
     * Utilisé pour afficher uniquement les engrais, ou uniquement
     * les semences dans les formulaires de quota.
     *
     * @param type Type d'intrant (ENGRAIS, SEMENCE, PESTICIDE, MATERIEL)
     */
    List<Intrant> findByType(TypeIntrant type);

    /**
     * Vérifie si un intrant avec ce nom existe déjà.
     * Utilisé pour éviter les doublons lors de la création (ADMIN).
     *
     * Insensible à la casse pour éviter "Urée 46%" et "urée 46%".
     *
     * @param nom Nom de l'intrant
     */
    boolean existsByNomIgnoreCase(String nom);
}