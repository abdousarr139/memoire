/**
 * constants.js — Constantes métier AgriDistrib
 *
 * Centraliser ici toutes les valeurs fixes permet de :
 *   - Synchroniser facilement avec les ENUMs Spring Boot
 *   - Modifier un libellé en un seul endroit
 *   - Avoir l'autocomplétion dans tout le projet
 */

// ============================================================
// RÔLES UTILISATEURS
// Doit correspondre exactement à l'enum Role.java Spring Boot
// ============================================================
export const ROLES = {
  ADMIN:        'ADMIN',
  AGRICULTEUR:  'AGRICULTEUR',
  DISTRIBUTEUR: 'DISTRIBUTEUR',
  ACHETEUR:     'ACHETEUR',
};

// ============================================================
// STATUTS — correspondance avec les ENUMs Spring Boot
// ============================================================

export const STATUT_VERIFICATION = {
  EN_ATTENTE: 'EN_ATTENTE',
  VERIFIE:    'VERIFIE',
  REJETE:     'REJETE',
};

export const STATUT_QUOTA = {
  ATTRIBUE: 'ATTRIBUE',
  EN_COURS: 'EN_COURS',
  COMPLETE: 'COMPLETE',
  EXPIRE:   'EXPIRE',
};

export const STATUT_PRODUIT = {
  DISPONIBLE: 'DISPONIBLE',
  EPUISE:     'EPUISE',
  SUSPENDU:   'SUSPENDU',
  ARCHIVE:    'ARCHIVE',
};

export const STATUT_COMMANDE = {
  EN_ATTENTE:   'EN_ATTENTE',
  CONFIRMEE:    'CONFIRMEE',
  EN_LIVRAISON: 'EN_LIVRAISON',
  LIVREE:       'LIVREE',
  ANNULEE:      'ANNULEE',
};

export const STATUT_PAIEMENT = {
  EN_ATTENTE: 'EN_ATTENTE',
  REUSSI:     'REUSSI',
  ECHOUE:     'ECHOUE',
  REMBOURSE:  'REMBOURSE',
};

export const METHODE_PAIEMENT = {
  WAVE:          'WAVE',
  ORANGE_MONEY:  'ORANGE_MONEY',
  FREE_MONEY:    'FREE_MONEY',
  CARTE_BANCAIRE:'CARTE_BANCAIRE',
  ESPECES:       'ESPECES',
};

export const TYPE_INTRANT = {
  ENGRAIS:   'ENGRAIS',
  SEMENCE:   'SEMENCE',
  PESTICIDE: 'PESTICIDE',
  MATERIEL:  'MATERIEL',
};

// ============================================================
// LIBELLÉS AFFICHÉS — correspondance ENUM → texte français
// Utilisés dans les badges, selects, filtres
// ============================================================

export const LABELS_STATUT_VERIFICATION = {
  EN_ATTENTE: 'En attente',
  VERIFIE:    'Vérifié',
  REJETE:     'Rejeté',
};

export const LABELS_STATUT_QUOTA = {
  ATTRIBUE: 'Attribué',
  EN_COURS: 'En cours',
  COMPLETE: 'Complet',
  EXPIRE:   'Expiré',
};

export const LABELS_STATUT_COMMANDE = {
  EN_ATTENTE:   'En attente',
  CONFIRMEE:    'Confirmée',
  EN_LIVRAISON: 'En livraison',
  LIVREE:       'Livrée',
  ANNULEE:      'Annulée',
};

export const LABELS_STATUT_PAIEMENT = {
  EN_ATTENTE: 'En attente',
  REUSSI:     'Réussi',
  ECHOUE:     'Échoué',
  REMBOURSE:  'Remboursé',
};

export const LABELS_METHODE_PAIEMENT = {
  WAVE:           'Wave',
  ORANGE_MONEY:   'Orange Money',
  FREE_MONEY:     'Free Money',
  CARTE_BANCAIRE: 'Carte bancaire',
  ESPECES:        'Espèces',
};

export const LABELS_TYPE_INTRANT = {
  ENGRAIS:   'Engrais',
  SEMENCE:   'Semence',
  PESTICIDE: 'Pesticide',
  MATERIEL:  'Matériel',
};

// ============================================================
// VARIANT DE BADGE par statut
// Utilisé par le composant Badge.jsx pour choisir la couleur
// ============================================================

export const BADGE_VARIANT_VERIFICATION = {
  EN_ATTENTE: 'warning',
  VERIFIE:    'success',
  REJETE:     'danger',
};

export const BADGE_VARIANT_QUOTA = {
  ATTRIBUE: 'info',
  EN_COURS: 'warning',
  COMPLETE: 'success',
  EXPIRE:   'neutral',
};

export const BADGE_VARIANT_COMMANDE = {
  EN_ATTENTE:   'warning',
  CONFIRMEE:    'info',
  EN_LIVRAISON: 'info',
  LIVREE:       'success',
  ANNULEE:      'danger',
};

export const BADGE_VARIANT_PAIEMENT = {
  EN_ATTENTE: 'warning',
  REUSSI:     'success',
  ECHOUE:     'danger',
  REMBOURSE:  'neutral',
};

export const BADGE_VARIANT_PRODUIT = {
  DISPONIBLE: 'success',
  EPUISE:     'danger',
  SUSPENDU:   'warning',
  ARCHIVE:    'neutral',
};

// Libellés affichés pour les statuts de produit
export const LABELS_STATUT_PRODUIT = {
  DISPONIBLE: 'Disponible',
  EPUISE:     'Épuisé',
  SUSPENDU:   'Suspendu',
  ARCHIVE:    'Archivé',
};

// ============================================================
// RÉGIONS DU SÉNÉGAL
// Liste officielle des 14 régions administratives
// ============================================================
export const REGIONS_SENEGAL = [
  'Dakar',
  'Thiès',
  'Diourbel',
  'Fatick',
  'Kaolack',
  'Kaffrine',
  'Kédougou',
  'Kolda',
  'Louga',
  'Matam',
  'Saint-Louis',
  'Sédhiou',
  'Tambacounda',
  'Ziguinchor',
];

// ============================================================
// SAISONS AGRICOLES
// Format correspondant au pattern validé côté Spring Boot
// ============================================================
export const SAISONS_DISPONIBLES = [
  '2025-HIVERNAGE',
  '2025-CONTRE_SAISON',
  '2024-HIVERNAGE',
  '2024-CONTRE_SAISON',
];

// ============================================================
// CATÉGORIES DE PRODUITS MARKETPLACE
// ============================================================
export const CATEGORIES_PRODUITS = [
  'Céréales',
  'Légumineuses',
  'Oléagineux',
  'Légumes',
  'Fruits',
  'Tubercules',
  'Épices',
  'Autre',
];

// ============================================================
// PAGINATION — valeurs par défaut
// ============================================================
export const PAGINATION = {
  DEFAULT_PAGE: 0,       // Spring Boot commence à 0
  DEFAULT_SIZE: 20,
  SIZE_OPTIONS: [10, 20, 50],
};

// ============================================================
// CLÉS DE STOCKAGE LOCAL
// Centralise les clés localStorage pour éviter les typos
//
// Les tokens JWT ne sont PAS ici : ils vivent dans des cookies httpOnly
// posés par le backend, jamais accessibles en JavaScript (protection XSS).
// ============================================================
export const STORAGE_KEYS = {
  USER:  'agridistrib_user',
  THEME: 'agridistrib_theme',
};