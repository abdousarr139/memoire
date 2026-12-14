/**
 * useLogout.js — Logique de déconnexion centralisée.
 *
 * Utilisé par Sidebar.jsx et la navbar de la marketplace (CataloguePage.jsx),
 * qui avaient chacun leur propre copie du même enchaînement
 * (appel API → nettoyage du store → toast → redirection optionnelle).
 */

import { useNavigate } from 'react-router-dom';
import toast from 'react-hot-toast';
import useAuth from '@/hooks/useAuth';
import * as authApi from '@/api/authApi';

/**
 * @param {object} [options]
 * @param {string|null} [options.redirectTo] - Route de redirection après
 *   déconnexion. `null` = rester sur la page courante (ex: marketplace publique).
 * @returns {() => Promise<void>} Handler à brancher sur le bouton déconnexion
 */
export function useLogout({ redirectTo = '/login' } = {}) {
  const { logout } = useAuth();
  const navigate = useNavigate();

  return async function handleLogout() {
    try {
      await authApi.logout();
    } catch {
      // Déconnexion locale même si l'appel API échoue (cookies déjà invalides, réseau...)
    } finally {
      logout();
      toast.success('Vous êtes déconnecté');
      if (redirectTo) navigate(redirectTo);
    }
  };
}

export default useLogout;
