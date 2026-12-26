/**
 * stockApi.js — Stocks d'intrants.
 */
import axiosInstance from './axiosInstance';

export const stockApi = {
  getByDistributeur: (distributeurId, params) =>
    axiosInstance.get(`/stocks/${distributeurId}`, { params }).then(r => r.data),

  getMesStocks: (params) =>
    axiosInstance.get('/stocks/mes-stocks', { params }).then(r => r.data),

  getAlertes: (params) =>
    axiosInstance.get('/stocks/alertes', { params }).then(r => r.data),

  approvisionner: (distributeurId, intrantId, quantite) =>
    axiosInstance.post('/stocks/approvisionner', null, {
      params: { distributeurId, intrantId, quantite }
    }).then(r => r.data),

  /** Historique des approvisionnements (ADMIN), filtrable par distributeur. */
  getApprovisionnements: (params) =>
    axiosInstance.get('/stocks/approvisionnements', { params }).then(r => r.data),

  /** Historique des approvisionnements reçus par le distributeur connecté. */
  getMesApprovisionnements: (params) =>
    axiosInstance.get('/stocks/mes-approvisionnements', { params }).then(r => r.data),
};

/**
 * distributeurApi.js — Profils distributeurs.
 */
export const distributeurApi = {
  getAll: (params) =>
    axiosInstance.get('/distributeurs', { params }).then(r => r.data),

  getById: (id) =>
    axiosInstance.get(`/distributeurs/${id}`).then(r => r.data),
};

/**
 * intrantApi.js — Référentiel des intrants agricoles.
 */
export const intrantApi = {
  getAll: () =>
    axiosInstance.get('/intrants').then(r => r.data),

  getById: (id) =>
    axiosInstance.get(`/intrants/${id}`).then(r => r.data),

  create: (data) =>
    axiosInstance.post('/intrants', data).then(r => r.data),

  update: (id, data) =>
    axiosInstance.put(`/intrants/${id}`, data).then(r => r.data),
};

/**
 * quotaApi.js — Quotas d'intrants par saison.
 */
export const quotaApi = {
  attribuer: (data) =>
    axiosInstance.post('/quotas', data).then(r => r.data),

  getBySaison: (saison, params) =>
    axiosInstance.get(`/quotas/saison/${saison}`, { params }).then(r => r.data),

  getByAgriculteur: (agriculteurId, params) =>
    axiosInstance.get(`/quotas/agriculteur/${agriculteurId}`, { params }).then(r => r.data),

  changerStatut: (id, statut) =>
    axiosInstance.patch(`/quotas/${id}/statut`, null, { params: { statut } }).then(r => r.data),
};

/**
 * distributionApi.js — Traçabilité des livraisons.
 */
export const distributionApi = {
  enregistrer: (data) =>
    axiosInstance.post('/distributions', data).then(r => r.data),

  getByQuota: (quotaId, params) =>
    axiosInstance.get(`/distributions/quota/${quotaId}`, { params }).then(r => r.data),

  getMesDistributions: (params) =>
    axiosInstance.get('/distributions/mes-distributions', { params }).then(r => r.data),

  getByDistributeur: (distributeurId, params) =>
    axiosInstance.get(`/distributions/distributeur/${distributeurId}`, { params }).then(r => r.data),
};

/**
 * produitApi.js — Marketplace produits agricoles.
 */
export const produitApi = {
  catalogue: (params) =>
    axiosInstance.get('/produits', { params }).then(r => r.data),

  getById: (id) =>
    axiosInstance.get(`/produits/${id}`).then(r => r.data),

  rechercher: (q, params) =>
    axiosInstance.get('/produits/recherche', { params: { q, ...params } }).then(r => r.data),

  parCategorie: (categorie, params) =>
    axiosInstance.get(`/produits/categorie/${categorie}`, { params }).then(r => r.data),

  parAgriculteur: (agriculteurId, params) =>
    axiosInstance.get(`/produits/agriculteur/${agriculteurId}`, { params }).then(r => r.data),

  publier: (data) =>
    axiosInstance.post('/produits', data).then(r => r.data),

  modifier: (id, data) =>
    axiosInstance.put(`/produits/${id}`, data).then(r => r.data),

  archiver: (id) =>
    axiosInstance.delete(`/produits/${id}`).then(r => r.data),
};

/**
 * commandeApi.js — Commandes marketplace.
 */
export const commandeApi = {
  creer: (data) =>
    axiosInstance.post('/commandes', data).then(r => r.data),

  getMesCommandes: (params) =>
    axiosInstance.get('/commandes/mes-commandes', { params }).then(r => r.data),

  /** Commandes contenant les produits de l'agriculteur connecté */
  getMesVentes: (params) =>
    axiosInstance.get('/commandes/mes-ventes', { params }).then(r => r.data),

  /** Toutes les commandes de la marketplace (ADMIN) */
  getToutes: (params) =>
    axiosInstance.get('/commandes', { params }).then(r => r.data),

  getById: (id) =>
    axiosInstance.get(`/commandes/${id}`).then(r => r.data),

  changerStatut: (id, statut) =>
    axiosInstance.patch(`/commandes/${id}/statut`, null, { params: { statut } }).then(r => r.data),

  annuler: (id) =>
    axiosInstance.patch(`/commandes/${id}/annuler`).then(r => r.data),
};

/**
 * paiementApi.js — Paiements Wave / Orange Money.
 */
export const paiementApi = {
  initier: (commandeId, methode) =>
    axiosInstance.post('/paiements', null, { params: { commandeId, methode } }).then(r => r.data),

  confirmer: (id, reference) =>
    axiosInstance.patch(`/paiements/${id}/confirmer`, null, { params: { reference } }).then(r => r.data),

  getByCommande: (commandeId) =>
    axiosInstance.get(`/paiements/commande/${commandeId}`).then(r => r.data),
};

/**
 * rapportApi.js — Tableaux de bord et statistiques (ADMIN).
 */
export const rapportApi = {
  dashboard: () =>
    axiosInstance.get('/rapports/dashboard').then(r => r.data),

  distributions: (saison) =>
    axiosInstance.get('/rapports/distributions', { params: { saison } }).then(r => r.data),

  ventes: (debut, fin) =>
    axiosInstance.get('/rapports/ventes', { params: { debut, fin } }).then(r => r.data),

  stocks: () =>
    axiosInstance.get('/rapports/stocks').then(r => r.data),
};
