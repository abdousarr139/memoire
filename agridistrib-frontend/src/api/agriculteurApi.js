/**
 * agriculteurApi.js — Service API pour les agriculteurs.
 */
import axiosInstance from './axiosInstance';

export const agriculteurApi = {

  /** Liste paginée avec filtres optionnels */
  getAll: (params) =>
    axiosInstance.get('/agriculteurs', { params }).then(r => r.data),

  /** Profil d'un agriculteur par son ID */
  getById: (id) =>
    axiosInstance.get(`/agriculteurs/${id}`).then(r => r.data),

  /** Profil de l'agriculteur connecté */
  getMonProfil: () =>
    axiosInstance.get('/agriculteurs/mon-profil').then(r => r.data),

  /** Créer le profil agriculteur de l'utilisateur connecté */
  create: (data) =>
    axiosInstance.post('/agriculteurs', data).then(r => r.data),

  /** Modifier un profil */
  update: (id, data) =>
    axiosInstance.put(`/agriculteurs/${id}`, data).then(r => r.data),

  /** Changer le statut de vérification (ADMIN) */
  verifier: (id, statut) =>
    axiosInstance.patch(`/agriculteurs/${id}/verifier`, null, { params: { statut } }).then(r => r.data),
};
