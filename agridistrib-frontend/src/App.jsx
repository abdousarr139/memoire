/**
 * App.jsx — Routeur principal de l'application AgriDistrib.
 *
 * Définit toutes les routes et leur protection par rôle.
 *
 * STRUCTURE DES ROUTES :
 *
 *   /login                → LoginPage (public)
 *   /register             → RegisterPage (public)
 *   /marketplace          → CataloguePage (public)
 *
 *   / (AppLayout)         → Routes protégées avec sidebar
 *     /admin/dashboard    → AdminDashboard (ADMIN)
 *     /agriculteur/...    → Pages AGRICULTEUR
 *     /distributeur/...   → Pages DISTRIBUTEUR
 *     /commandes/...      → Pages ACHETEUR
 *     /rapports/...       → Pages ADMIN
 *
 * LAZY LOADING :
 *   Chaque page est chargée en lazy (React.lazy) pour que le
 *   bundle initial soit léger. Les pages se chargent à la demande.
 *   Le composant Suspense affiche un spinner pendant le chargement.
 */

import React, { Suspense, lazy, useEffect } from 'react';
import { Routes, Route, Navigate } from 'react-router-dom';

import ProtectedRoute from '@/components/layout/ProtectedRoute';
import AppLayout from '@/components/layout/AppLayout';
import Spinner from '@/components/ui/Spinner';
import useAuth from '@/hooks/useAuth';
import * as authApi from '@/api/authApi';
import { ROLES } from '@/utils/constants';

// ---- Pages publiques (chargées immédiatement) ----
// Ces pages sont chargées directement car très fréquemment visitées
import LoginPage    from '@/pages/auth/LoginPage';
import RegisterPage from '@/pages/auth/RegisterPage';

// ---- Pages protégées (lazy loading) ----
// Chargées uniquement quand l'utilisateur navigue vers elles

// Dashboards
const AdminDashboard        = lazy(() => import('@/pages/dashboard/AdminDashboard'));
const AgriculteurDashboard  = lazy(() => import('@/pages/dashboard/AgriculteurDashboard'));
const DistributeurDashboard = lazy(() => import('@/pages/dashboard/DistributeurDashboard'));

// Agriculteurs
const AgriculteurListPage   = lazy(() => import('@/pages/agriculteurs/AgriculteurListPage'));
const AgriculteurDetailPage = lazy(() => import('@/pages/agriculteurs/AgriculteurDetailPage'));
const MonProfilPage         = lazy(() => import('@/pages/agriculteurs/MonProfilPage'));

// Stocks & Quotas
const StockListPage         = lazy(() => import('@/pages/stocks/StockListPage'));
const QuotaListPage         = lazy(() => import('@/pages/quotas/QuotaListPage'));
const QuotaFormPage         = lazy(() => import('@/pages/quotas/QuotaFormPage'));

// Distributions
const DistributionFormPage      = lazy(() => import('@/pages/distributions/DistributionFormPage'));
const DistributionHistoriquePage = lazy(() => import('@/pages/distributions/DistributionHistoriquePage'));

// Marketplace
const CataloguePage    = lazy(() => import('@/pages/marketplace/CataloguePage'));
const ProduitDetailPage = lazy(() => import('@/pages/marketplace/ProduitDetailPage'));
const PublierProduitPage = lazy(() => import('@/pages/marketplace/PublierProduitPage'));

// Commandes
const MesCommandesPage   = lazy(() => import('@/pages/commandes/MesCommandesPage'));
const CommandeDetailPage = lazy(() => import('@/pages/commandes/CommandeDetailPage'));

// Rapports
const RapportDashboard = lazy(() => import('@/pages/rapports/RapportDashboard'));

/**
 * Composant fallback affiché pendant le chargement des pages lazy.
 * Centré sur toute la hauteur de l'écran.
 */
function PageLoader() {
  return (
    <div className="flex items-center justify-center min-h-screen">
      <Spinner size="lg" />
    </div>
  );
}

/**
 * Composant principal avec toutes les routes de l'application.
 *
 * Au montage, on vérifie s'il existe une session valide (cookie httpOnly)
 * via GET /api/auth/me — le JS ne peut pas lire ce cookie directement,
 * c'est le seul moyen de savoir si l'utilisateur est encore connecté
 * après un rechargement de page. Tant que cette vérification n'a pas
 * répondu, on affiche un loader plutôt que de flasher /login puis
 * rediriger vers le dashboard (ou l'inverse).
 */
function App() {
  const { login, logout, setBootstrapped, isBootstrapping } = useAuth();

  useEffect(() => {
    let annule = false;

    authApi.fetchCurrentUser()
      .then((utilisateur) => {
        if (!annule) login(utilisateur);
      })
      .catch(() => {
        // Pas de session valide (401) — état déconnecté, silencieux
        if (!annule) logout();
      })
      .finally(() => {
        if (!annule) setBootstrapped();
      });

    return () => { annule = true; };
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, []);

  if (isBootstrapping) {
    return <PageLoader />;
  }

  return (
    <Suspense fallback={<PageLoader />}>
      <Routes>

        {/* Racine publique → marketplace (page d'accueil pour les acheteurs) */}
        <Route path="/" element={<Navigate to="/marketplace" replace />} />

        {/* ================================================
            ROUTES PUBLIQUES — accessibles sans connexion
            ================================================ */}
        <Route path="/login"    element={<LoginPage />} />
        <Route path="/register" element={<RegisterPage />} />

        {/* Catalogue public — les acheteurs peuvent voir sans compte */}
        <Route path="/marketplace"        element={<CataloguePage />} />
        <Route path="/marketplace/:id"    element={<ProduitDetailPage />} />

        {/* ================================================
            ROUTES PROTÉGÉES — nécessitent une connexion
            Enveloppées dans AppLayout (sidebar + topbar)
            ================================================ */}
        <Route
          element={
            <ProtectedRoute>
              <AppLayout />
            </ProtectedRoute>
          }
        >
          {/* ---- ADMIN ---- */}
          <Route
            path="/admin/dashboard"
            element={
              <ProtectedRoute roles={[ROLES.ADMIN]}>
                <AdminDashboard />
              </ProtectedRoute>
            }
          />
          <Route
            path="/admin/agriculteurs"
            element={
              <ProtectedRoute roles={[ROLES.ADMIN, ROLES.DISTRIBUTEUR]}>
                <AgriculteurListPage />
              </ProtectedRoute>
            }
          />
          <Route
            path="/admin/agriculteurs/:id"
            element={
              <ProtectedRoute roles={[ROLES.ADMIN, ROLES.DISTRIBUTEUR]}>
                <AgriculteurDetailPage />
              </ProtectedRoute>
            }
          />
          <Route
            path="/admin/quotas"
            element={
              <ProtectedRoute roles={[ROLES.ADMIN]}>
                <QuotaListPage />
              </ProtectedRoute>
            }
          />
          <Route
            path="/admin/quotas/nouveau"
            element={
              <ProtectedRoute roles={[ROLES.ADMIN]}>
                <QuotaFormPage />
              </ProtectedRoute>
            }
          />
          <Route
            path="/admin/rapports"
            element={
              <ProtectedRoute roles={[ROLES.ADMIN]}>
                <RapportDashboard />
              </ProtectedRoute>
            }
          />

          {/* ---- AGRICULTEUR ---- */}
          <Route
            path="/agriculteur/dashboard"
            element={
              <ProtectedRoute roles={[ROLES.AGRICULTEUR]}>
                <AgriculteurDashboard />
              </ProtectedRoute>
            }
          />
          <Route
            path="/agriculteur/profil"
            element={
              <ProtectedRoute roles={[ROLES.AGRICULTEUR]}>
                <MonProfilPage />
              </ProtectedRoute>
            }
          />
          <Route
            path="/agriculteur/ventes"
            element={
              <ProtectedRoute roles={[ROLES.AGRICULTEUR]}>
                <MesCommandesPage ventes />
              </ProtectedRoute>
            }
          />
          <Route
            path="/agriculteur/produits/publier"
            element={
              <ProtectedRoute roles={[ROLES.AGRICULTEUR]}>
                <PublierProduitPage />
              </ProtectedRoute>
            }
          />

          {/* ---- DISTRIBUTEUR ---- */}
          <Route
            path="/distributeur/dashboard"
            element={
              <ProtectedRoute roles={[ROLES.DISTRIBUTEUR]}>
                <DistributeurDashboard />
              </ProtectedRoute>
            }
          />
          <Route
            path="/distributeur/stocks"
            element={
              <ProtectedRoute roles={[ROLES.DISTRIBUTEUR, ROLES.ADMIN]}>
                <StockListPage />
              </ProtectedRoute>
            }
          />
          <Route
            path="/distributeur/distributions/nouvelle"
            element={
              <ProtectedRoute roles={[ROLES.DISTRIBUTEUR]}>
                <DistributionFormPage />
              </ProtectedRoute>
            }
          />
          <Route
            path="/distributeur/distributions"
            element={
              <ProtectedRoute roles={[ROLES.DISTRIBUTEUR, ROLES.ADMIN]}>
                <DistributionHistoriquePage />
              </ProtectedRoute>
            }
          />

          {/* ---- COMMANDES (tous rôles connectés) ---- */}
          <Route path="/commandes"     element={<MesCommandesPage />} />
          <Route path="/commandes/:id" element={<CommandeDetailPage />} />

          {/* ---- REDIRECTION ---- */}
          {/* Route par défaut dans le layout protégé */}
          <Route path="/dashboard" element={<DashboardRedirect />} />

          {/* Page 404 dans le layout */}
          <Route path="*" element={<Navigate to="/dashboard" replace />} />
        </Route>

        {/* Route 404 globale — redirige vers le catalogue public */}
        <Route path="*" element={<Navigate to="/marketplace" replace />} />

      </Routes>
    </Suspense>
  );
}

/**
 * Composant de redirection intelligent vers le bon dashboard.
 * Redirige selon le rôle de l'utilisateur connecté.
 *
 * useAuth() est appelé directement ici (import en haut du fichier).
 * On ne peut PAS utiliser require() dans les modules ES (Vite).
 */
function DashboardRedirect() {
  const { getDashboardRoute } = useAuth();
  return <Navigate to={getDashboardRoute()} replace />;
}

export default App;
