/**
 * useAuth.js — Hook personnalisé pour accéder à l'authentification.
 *
 * Ce hook est un raccourci pratique qui expose les données et actions
 * du authStore de façon simple et lisible dans les composants.
 *
 * POURQUOI CE HOOK plutôt qu'utiliser useAuthStore directement ?
 *   1. Centralise la logique de vérification des droits
 *   2. Ajoute des fonctions utilitaires (canAccess, getDashboardRoute)
 *   3. Si on change de librairie de state management, on change
 *      uniquement ce hook — les composants restent inchangés
 *
 * UTILISATION :
 *   const { user, isAdmin, canAccess } = useAuth();
 *   const { logout } = useAuth();
 */

import useAuthStore from '@/store/authStore';
import { ROLES } from '@/utils/constants';

/**
 * Hook principal d'authentification.
 *
 * @returns {object} Toutes les données et actions d'auth
 */
export function useAuth() {
  const store = useAuthStore();

  /**
   * Vérifie si l'utilisateur peut accéder à une route.
   * Accepte un rôle unique ou un tableau de rôles autorisés.
   *
   * Exemples :
   *   canAccess('ADMIN')                        → true si ADMIN
   *   canAccess(['ADMIN', 'DISTRIBUTEUR'])       → true si l'un des deux
   *   canAccess(null)                            → true si connecté
   *
   * @param {string|string[]|null} rolesAutorises
   * @returns {boolean}
   */
  const canAccess = (rolesAutorises) => {
    // Pas de restriction de rôle → juste être connecté
    if (!rolesAutorises) return store.isAuthenticated;

    return store.hasRole(rolesAutorises);
  };

  /**
   * Retourne la route du dashboard selon le rôle de l'utilisateur.
   * Utilisé pour la redirection après le login.
   *
   * @returns {string} Chemin React Router
   */
  const getDashboardRoute = () => {
    // getState() : état à jour même juste après login() (inscription)
    switch (useAuthStore.getState().user?.role) {
      case ROLES.ADMIN:        return '/admin/dashboard';
      case ROLES.AGRICULTEUR:  return '/agriculteur/dashboard';
      case ROLES.DISTRIBUTEUR: return '/distributeur/dashboard';
      case ROLES.ACHETEUR:     return '/marketplace';
      default:                 return '/';
    }
  };

  /**
   * Retourne un libellé lisible pour le rôle de l'utilisateur.
   *
   * @returns {string}
   */
  const getRoleLabel = () => {
    switch (store.user?.role) {
      case ROLES.ADMIN:        return 'Administrateur';
      case ROLES.AGRICULTEUR:  return 'Agriculteur';
      case ROLES.DISTRIBUTEUR: return 'Distributeur';
      case ROLES.ACHETEUR:     return 'Acheteur';
      default:                 return 'Utilisateur';
    }
  };

  return {
    // --- Données ---
    user:             store.user,
    isAuthenticated:  store.isAuthenticated,
    isLoading:        store.isLoading,
    isBootstrapping:  store.isBootstrapping,

    // --- Rôles booléens ---
    isAdmin:        store.isAdmin(),
    isAgriculteur:  store.isAgriculteur(),
    isDistributeur: store.isDistributeur(),
    isAcheteur:     store.isAcheteur(),

    // --- Actions ---
    login:           store.login,
    logout:          store.logout,
    updateUser:      store.updateUser,
    setBootstrapped: store.setBootstrapped,
    setLoading:      store.setLoading,

    // --- Fonctions utilitaires ---
    canAccess,
    getDashboardRoute,
    getRoleLabel,
  };
}

export default useAuth;