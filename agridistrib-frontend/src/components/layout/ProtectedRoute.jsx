/**
 * ProtectedRoute.jsx — Composant de protection des routes.
 *
 * Deux niveaux de protection :
 *
 * 1. AUTHENTIFICATION : l'utilisateur est-il connecté ?
 *    → Non connecté → redirection vers /login
 *    → L'URL actuelle est sauvegardée pour y revenir après login
 *
 * 2. AUTORISATION : l'utilisateur a-t-il le bon rôle ?
 *    → Rôle insuffisant → redirection vers son dashboard
 *    → Affiche un message d'accès refusé
 *
 * UTILISATION dans App.jsx :
 *   <ProtectedRoute>                        → juste connecté
 *   <ProtectedRoute roles={['ADMIN']}>      → ADMIN uniquement
 *   <ProtectedRoute roles={['ADMIN','DISTRIBUTEUR']}> → multi-rôles
 */

import { Navigate, useLocation } from 'react-router-dom';
import useAuth from '@/hooks/useAuth';

/**
 * @param {object} props
 * @param {React.ReactNode} props.children - Composant à protéger
 * @param {string[]} [props.roles] - Rôles autorisés (optionnel)
 */
function ProtectedRoute({ children, roles }) {
  const { isAuthenticated, user, getDashboardRoute } = useAuth();
  const location = useLocation();

  // ---- Vérification 1 : Utilisateur connecté ? ----
  if (!isAuthenticated || !user) {
    // Sauvegarder l'URL cible pour y rediriger après login
    // Ex: l'utilisateur veut aller sur /admin/quotas →
    //     après login, il est redirigé là directement
    return (
      <Navigate
        to="/login"
        state={{ from: location.pathname }}
        replace
      />
    );
  }

  // ---- Vérification 2 : Rôle autorisé ? ----
  if (roles && roles.length > 0) {
    const aLeDroit = roles.includes(user.role);

    if (!aLeDroit) {
      // L'utilisateur est connecté mais n'a pas le bon rôle
      // On le redirige vers son propre dashboard au lieu d'une page blanche
      console.warn(
        `[ProtectedRoute] Accès refusé : rôle ${user.role} sur route réservée à ${roles.join(', ')}`
      );
      return <Navigate to={getDashboardRoute()} replace />;
    }
  }

  // ---- Accès autorisé : afficher le composant enfant ----
  return children;
}

export default ProtectedRoute;
