/**
 * authStore.js — Store d'authentification avec Zustand.
 *
 * Zustand est un gestionnaire d'état ultra-léger.
 * Comparé à Redux : 5 lignes au lieu de 50 pour le même résultat.
 *
 * CE STORE CONTIENT :
 *   - L'utilisateur connecté (nom, rôle, id...)
 *   - Le statut d'authentification
 *   - Les actions : login, logout, updateUser
 *
 * PAS DE TOKENS ICI :
 *   Les tokens JWT vivent uniquement dans des cookies httpOnly posés par
 *   le backend (voir axiosInstance.js) — le JavaScript n'y a jamais accès,
 *   ce qui les protège d'un vol par XSS. Ce store ne connaît donc que le
 *   profil utilisateur, mis en cache dans localStorage pour un affichage
 *   instantané au rechargement, en attendant la confirmation de la session
 *   par GET /api/auth/me (voir App.jsx).
 *
 * UTILISATION dans un composant :
 *   const { user, isAuthenticated, login } = useAuthStore();
 */

import { create } from 'zustand';
import { STORAGE_KEYS, ROLES } from '@/utils/constants';

// ============================================================
// HELPERS — Lecture initiale depuis localStorage
// Au démarrage de l'app, on recharge l'état depuis le stockage
// ============================================================

/**
 * Recharge l'utilisateur mis en cache depuis le dernier login.
 * Ce cache est optimiste : il permet un premier rendu instantané mais
 * doit être confirmé par GET /api/auth/me (le cookie a pu expirer entre-temps).
 */
function lireUtilisateurInitial() {
  try {
    const json = localStorage.getItem(STORAGE_KEYS.USER);
    return json ? JSON.parse(json) : null;
  } catch {
    // JSON corrompu → on repart de zéro
    localStorage.removeItem(STORAGE_KEYS.USER);
    return null;
  }
}

// ============================================================
// CRÉATION DU STORE ZUSTAND
// ============================================================

const useAuthStore = create((set, get) => ({

  // ---- État initial ----

  /** Utilisateur connecté (null = non connecté) */
  user: lireUtilisateurInitial(),

  /**
   * true si l'utilisateur est connecté avec une session confirmée.
   * Reste optimiste (basé sur le cache local) tant que le bootstrap
   * (GET /api/auth/me dans App.jsx) n'a pas encore répondu.
   */
  isAuthenticated: !!lireUtilisateurInitial(),

  /**
   * true tant que la vérification de session au démarrage
   * (GET /api/auth/me) n'a pas répondu. Permet d'afficher un loader
   * plutôt que de flasher un écran de login avant confirmation.
   */
  isBootstrapping: true,

  /** true pendant un appel API de login (afficher le spinner) */
  isLoading: false,

  // ---- Actions ----

  /**
   * Connecte l'utilisateur (après login/register/restauration de session).
   *
   * @param {object} utilisateur - Profil utilisateur (UtilisateurResponseDTO)
   */
  login: (utilisateur) => {
    localStorage.setItem(STORAGE_KEYS.USER, JSON.stringify(utilisateur));
    set({
      user:            utilisateur,
      isAuthenticated: true,
      isLoading:       false,
    });
  },

  /**
   * Déconnecte l'utilisateur et nettoie le cache local.
   *
   * Appelé par le bouton "Déconnexion", ou automatiquement par
   * axiosInstance si le refresh de session échoue.
   */
  logout: () => {
    localStorage.removeItem(STORAGE_KEYS.USER);
    set({
      user:            null,
      isAuthenticated: false,
      isLoading:       false,
    });
  },

  /**
   * Met à jour les informations de l'utilisateur connecté.
   *
   * Appelé après une modification de profil (PUT /api/utilisateurs/me).
   *
   * @param {object} updatedUser - Nouvelles données utilisateur
   */
  updateUser: (updatedUser) => {
    const merged = { ...get().user, ...updatedUser };
    localStorage.setItem(STORAGE_KEYS.USER, JSON.stringify(merged));
    set({ user: merged });
  },

  /**
   * Marque la vérification de session (GET /api/auth/me) comme terminée.
   * Appelé une seule fois, au démarrage de l'application (App.jsx).
   */
  setBootstrapped: () => set({ isBootstrapping: false }),

  setLoading: (isLoading) => set({ isLoading }),

  // ---- Sélecteurs (getters calculés) ----

  /**
   * Retourne true si l'utilisateur a le rôle ADMIN.
   * Raccourci pour éviter d'écrire user?.role === 'ADMIN' partout.
   */
  isAdmin: () => get().user?.role === ROLES.ADMIN,

  /**
   * Retourne true si l'utilisateur est un AGRICULTEUR.
   */
  isAgriculteur: () => get().user?.role === ROLES.AGRICULTEUR,

  /**
   * Retourne true si l'utilisateur est un DISTRIBUTEUR.
   */
  isDistributeur: () => get().user?.role === ROLES.DISTRIBUTEUR,

  /**
   * Retourne true si l'utilisateur est un ACHETEUR.
   */
  isAcheteur: () => get().user?.role === ROLES.ACHETEUR,

  /**
   * Vérifie si l'utilisateur a un rôle spécifique.
   *
   * @param {string|string[]} roles - Un rôle ou un tableau de rôles
   * @returns {boolean}
   */
  hasRole: (roles) => {
    const userRole = get().user?.role;
    if (!userRole) return false;
    const rolesArray = Array.isArray(roles) ? roles : [roles];
    return rolesArray.includes(userRole);
  },
}));

export default useAuthStore;
