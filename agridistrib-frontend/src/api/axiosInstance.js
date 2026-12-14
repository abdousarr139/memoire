/**
 * axiosInstance.js — Instance Axios centrale avec gestion JWT automatique.
 *
 * Ce fichier est le SEUL point de communication avec l'API Spring Boot.
 * Tous les fichiers api/*.js importent cette instance.
 *
 * FONCTIONNALITÉS :
 *
 * 1. BASE URL : lit VITE_API_URL depuis .env (pas de duplication d'URL)
 *
 * 2. AUTHENTIFICATION PAR COOKIES httpOnly : le token JWT n'est jamais lu
 *    ni écrit en JavaScript. `withCredentials: true` fait en sorte que le
 *    navigateur attache automatiquement les cookies accessToken/refreshToken
 *    (posés par le backend) à chaque requête — aucun code ici ne les
 *    manipule, ce qui les protège d'un vol par XSS.
 *
 * 3. RESPONSE INTERCEPTOR : gère silencieusement le refresh du token
 *    quand le serveur retourne 401 (token expiré).
 *    L'utilisateur n'est pas déconnecté — un nouveau cookie accessToken
 *    est posé automatiquement et la requête originale est rejouée.
 *
 * 4. QUEUE DE REQUÊTES : si plusieurs requêtes arrivent en même temps
 *    pendant un refresh, elles attendent toutes la fin du même refresh
 *    (évite plusieurs refreshs simultanés = race condition).
 */

import axios from 'axios';
import { STORAGE_KEYS } from '@/utils/constants';

// ============================================================
// CRÉATION DE L'INSTANCE
// ============================================================

const axiosInstance = axios.create({
  // IMPORTANT : chemin relatif (/api) pour que le proxy Vite fonctionne.
  // En dev, Vite intercepte /api/* et redirige vers localhost:8080.
  // NE PAS mettre http://localhost:8080 ici → ça contourne le proxy → CORS.
  // En production, Nginx fait la même redirection côté serveur.
  baseURL: '/api',

  // Timeout de 15 secondes (zones rurales avec connexion lente)
  timeout: 15000,

  // Indispensable pour que le navigateur envoie/accepte les cookies
  // httpOnly accessToken/refreshToken sur des requêtes cross-origin
  // (utile en dev si le frontend n'est pas servi via le proxy Vite).
  withCredentials: true,

  headers: {
    'Content-Type': 'application/json',
    'Accept': 'application/json',
  },
});

// ============================================================
// GESTION DU REFRESH TOKEN
// ============================================================

/**
 * Flag qui indique si un refresh est en cours.
 * Évite les appels de refresh simultanés (race condition).
 */
let isRefreshing = false;

/**
 * File d'attente des requêtes en attente de la fin du refresh en cours.
 * Chaque entrée contient resolve et reject de la Promise originale.
 */
let failedRequestsQueue = [];

/**
 * Résout toutes les requêtes en attente (le nouveau cookie est déjà posé
 * par le navigateur, il n'y a pas de token à transmettre en JS).
 * Appelé après un refresh réussi.
 */
function processQueue() {
  failedRequestsQueue.forEach(({ resolve }) => resolve());
  failedRequestsQueue = [];
}

/**
 * Rejette toutes les requêtes en attente.
 * Appelé si le refresh échoue (token expiré ou invalide).
 *
 * @param {Error} error - Erreur à propager
 */
function rejectQueue(error) {
  failedRequestsQueue.forEach(({ reject }) => reject(error));
  failedRequestsQueue = [];
}

// ============================================================
// INTERCEPTEUR DE REQUÊTE — logging dev uniquement
// ============================================================

axiosInstance.interceptors.request.use(
  (config) => {
    // Log en développement pour déboguer les requêtes
    if (import.meta.env.VITE_DEBUG === 'true') {
      console.log(`[API] ${config.method?.toUpperCase()} ${config.url}`);
    }

    return config;
  },
  (error) => {
    // Erreur avant l'envoi de la requête (réseau, timeout config...)
    return Promise.reject(error);
  }
);

// ============================================================
// INTERCEPTEUR DE RÉPONSE — Gestion 401 + refresh automatique
// ============================================================

axiosInstance.interceptors.response.use(
  // Requête réussie : laisser passer sans modification
  (response) => response,

  async (error) => {
    const originalRequest = error.config;

    // ---- Cas 1 : Token expiré (401) ----
    // On tente un refresh SAUF si :
    //   - On est déjà sur l'endpoint de refresh (évite la boucle infinie)
    //   - La requête a déjà été rejouée une fois (_retry flag)
    //   - La requête est /auth/me : cet endpoint sert justement à VÉRIFIER
    //     si une session existe (appelé par App.jsx au démarrage). Un 401
    //     ici signifie simplement "pas connecté" — ce n'est pas un token
    //     expiré à rafraîchir. Sans cette exclusion, un visiteur non connecté
    //     déclenche un refresh (qui échoue, faute de cookie refresh) →
    //     deconnecter() → reload de /login → App.jsx remonte → /auth/me
    //     à nouveau → boucle infinie de rechargement (page qui "clignote").
    if (
      error.response?.status === 401 &&
      !originalRequest._retry &&
      !originalRequest.url.includes('/auth/refresh-token') &&
      !originalRequest.url.includes('/auth/me')
    ) {
      originalRequest._retry = true; // Marque la requête comme rejouée

      if (isRefreshing) {
        // Un refresh est déjà en cours → mettre la requête en file d'attente
        return new Promise((resolve, reject) => {
          failedRequestsQueue.push({ resolve, reject });
        }).then(() => {
          // Le nouveau cookie accessToken est déjà posé par le navigateur
          return axiosInstance(originalRequest);
        });
      }

      // Démarrer le refresh
      isRefreshing = true;

      try {
        // Appel direct axios (pas axiosInstance pour éviter la récursion).
        // Pas de body : le refresh token voyage dans le cookie httpOnly
        // scoped à /api/auth, envoyé automatiquement par le navigateur.
        await axios.post(
          '/api/auth/refresh-token',
          null,
          { withCredentials: true }
        );

        // Débloquer les requêtes en attente (le cookie accessToken est à jour)
        processQueue();

        // Rejouer la requête originale — le nouveau cookie est déjà attaché
        return axiosInstance(originalRequest);

      } catch (refreshError) {
        // Refresh échoué (refresh token expiré/absent) → déconnecter l'utilisateur
        rejectQueue(refreshError);
        deconnecter();
        return Promise.reject(refreshError);
      } finally {
        isRefreshing = false;
      }
    }

    // ---- Cas 2 : Erreur 403 (accès refusé par rôle) ----
    if (error.response?.status === 403) {
      console.warn('[API] Accès refusé — rôle insuffisant');
      // On laisse le composant gérer l'affichage de l'erreur
    }

    // ---- Cas 3 : Erreur réseau (pas de réponse) ----
    if (!error.response) {
      console.error('[API] Erreur réseau — serveur inaccessible');
    }

    return Promise.reject(error);
  }
);

// ============================================================
// UTILITAIRE — Déconnexion forcée
// ============================================================

/**
 * Nettoie le profil mis en cache et redirige vers la page de login.
 * Appelé quand le refresh token est expiré ou invalide.
 *
 * Les cookies eux-mêmes sont effacés par le backend (Set-Cookie Max-Age=0)
 * lors du prochain /api/auth/logout ; ici on nettoie juste l'état client.
 */
function deconnecter() {
  localStorage.removeItem(STORAGE_KEYS.USER);

  // Évite un reload en boucle si on est déjà sur /login (window.location.href
  // déclenche une navigation même en se pointant vers l'URL courante).
  if (window.location.pathname !== '/login') {
    // Redirection vers login sans React Router
    // (on est dans un intercepteur, hors du contexte React)
    window.location.href = '/login';
  }
}

export default axiosInstance;