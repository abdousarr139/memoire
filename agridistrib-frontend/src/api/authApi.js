/**
 * authApi.js — Service API pour l'authentification.
 *
 * Les tokens JWT ne transitent jamais par ce fichier : ils vivent dans des
 * cookies httpOnly posés par le backend (voir axiosInstance.js). Les
 * fonctions ci-dessous ne manipulent que le profil utilisateur.
 *
 * CONVENTION DANS TOUT LE PROJET :
 *   - Les fonctions API retournent directement les données utiles
 *   - Les erreurs sont propagées (pas de try/catch ici)
 *   - La gestion des erreurs est dans les composants ou les hooks
 */

import axiosInstance from './axiosInstance';

/**
 * Connecte un utilisateur avec email + mot de passe.
 * Le backend pose les cookies httpOnly access/refresh en réponse.
 *
 * @param {string} email
 * @param {string} motDePasse
 * @returns {Promise<object>} Profil utilisateur (UtilisateurResponseDTO)
 */
export async function login(email, motDePasse) {
  const { data } = await axiosInstance.post('/auth/login', {
    email,
    motDePasse,
  });
  return data;
}

/**
 * Inscrit un nouvel utilisateur sur la plateforme.
 * Le backend pose les cookies httpOnly access/refresh en réponse.
 *
 * @param {object} donnees - { nom, prenom, email, telephone, motDePasse, role, region }
 * @returns {Promise<object>} Profil utilisateur (UtilisateurResponseDTO)
 */
export async function register(donnees) {
  const { data } = await axiosInstance.post('/auth/register', donnees);
  return data;
}

/**
 * Récupère le profil de l'utilisateur actuellement authentifié.
 *
 * Appelé au démarrage de l'application pour restaurer la session à partir
 * du cookie httpOnly (après un rechargement de page, le JS ne sait pas
 * autrement si l'utilisateur est encore connecté).
 *
 * @returns {Promise<object>} Profil utilisateur
 * @throws Erreur 401 si aucune session valide
 */
export async function fetchCurrentUser() {
  const { data } = await axiosInstance.get('/auth/me');
  return data;
}

/**
 * Déconnecte l'utilisateur côté serveur.
 * Efface les cookies accessToken/refreshToken (Set-Cookie Max-Age=0).
 *
 * @returns {Promise<void>}
 */
export async function logout() {
  await axiosInstance.post('/auth/logout');
}
