/**
 * AppLayout.jsx — Structure principale de l'application après connexion.
 *
 * DISPOSITION :
 *
 *  ┌─────────────────────────────────────────────┐
 *  │  SIDEBAR (fixe, gauche)  │  TOPBAR (haut)   │
 *  │                          ├──────────────────│
 *  │  - Logo AgriDistrib      │  CONTENU PAGE    │
 *  │  - Navigation par rôle   │  (Outlet)        │
 *  │  - Déconnexion           │                  │
 *  └─────────────────────────────────────────────┘
 *
 * RESPONSIVE :
 *   - Desktop : sidebar fixe visible en permanence
 *   - Mobile  : sidebar masquée, accessible via bouton hamburger
 *               → overlay sombre derrière la sidebar ouverte
 *
 * Outlet (React Router) : affiche la page active selon la route.
 * Chaque page enfant s'affiche ici sans recharger la sidebar/topbar.
 */

import { Outlet } from 'react-router-dom';
import Sidebar from './Sidebar';
import Topbar from './Topbar';
import useUiStore from '@/store/uiStore';

function AppLayout() {
  const { sidebarOuverte, fermerSidebar } = useUiStore();

  return (
    <div className="flex h-screen bg-gray-50 overflow-hidden">

      {/* ====================================================
          OVERLAY MOBILE — fond sombre derrière la sidebar
          Visible uniquement sur mobile quand sidebar ouverte
          Cliquer dessus ferme la sidebar
          ==================================================== */}
      {sidebarOuverte && (
        <div
          className="fixed inset-0 bg-black/40 z-20 lg:hidden"
          onClick={fermerSidebar}
          aria-hidden="true"
        />
      )}

      {/* ====================================================
          SIDEBAR — navigation latérale fixe
          - Desktop : toujours visible (translate-x-0)
          - Mobile  : masquée par défaut (-translate-x-full)
                      visible quand sidebarOuverte = true
          ==================================================== */}
      <aside
        className={`
          fixed top-0 left-0 h-full z-30
          w-64 flex-shrink-0
          transition-transform duration-200 ease-in-out
          lg:relative lg:translate-x-0 lg:z-auto
          ${sidebarOuverte ? 'translate-x-0' : '-translate-x-full'}
        `}
      >
        <Sidebar />
      </aside>

      {/* ====================================================
          ZONE PRINCIPALE — topbar + contenu de la page
          flex-1 prend toute la largeur restante après la sidebar
          ==================================================== */}
      <div className="flex flex-col flex-1 min-w-0 overflow-hidden">

        {/* Topbar fixe en haut */}
        <Topbar />

        {/* Zone de contenu scrollable */}
        <main
          className="flex-1 overflow-y-auto p-6 scrollbar-thin"
          id="main-content"
        >
          {/* Outlet : React Router injecte ici la page active */}
          <Outlet />
        </main>

      </div>
    </div>
  );
}

export default AppLayout;
