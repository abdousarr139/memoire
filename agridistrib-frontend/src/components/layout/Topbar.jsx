/**
 * Topbar.jsx — Barre de navigation supérieure.
 *
 * CONTENU :
 *   ┌──────────────────────────────────────────────────────┐
 *   │ ☰ [Titre page]           [Région] [Notif] [Avatar]  │
 *   └──────────────────────────────────────────────────────┘
 *
 *   Gauche  : bouton hamburger (mobile) + titre de la page courante
 *   Droite  : région de l'utilisateur + cloche notifications + avatar
 *
 * TITRE DYNAMIQUE :
 *   Déduit automatiquement de l'URL courante grâce à un mapping.
 *   Pas besoin de passer le titre en prop depuis chaque page.
 */

import { useLocation } from 'react-router-dom';
import { Menu, Bell, MapPin, ChevronDown } from 'lucide-react';
import { useState } from 'react';
import useAuth from '@/hooks/useAuth';
import useUiStore from '@/store/uiStore';
import { getInitiales } from '@/utils/formatters';

/**
 * Mapping URL → titre affiché dans la topbar.
 * La correspondance se fait par préfixe (startsWith).
 */
const TITRES_PAGES = {
  '/admin/dashboard':                 'Tableau de bord',
  '/admin/agriculteurs':              'Gestion des agriculteurs',
  '/admin/quotas':                    'Gestion des quotas',
  '/admin/rapports':                  'Rapports et statistiques',
  '/agriculteur/dashboard':           'Mon tableau de bord',
  '/agriculteur/profil':              'Mon profil agriculteur',
  '/agriculteur/produits/publier':    'Publier une annonce',
  '/agriculteur/ventes':              'Mes ventes',
  '/distributeur/dashboard':          'Tableau de bord distributeur',
  '/distributeur/stocks':             'Mes stocks d\'intrants',
  '/distributeur/distributions':      'Historique des livraisons',
  '/distributeur/distributions/nouvelle': 'Enregistrer une livraison',
  '/marketplace':                     'Marketplace agricole',
  '/commandes':                       'Mes commandes',
};

/**
 * Retourne le titre de la page selon l'URL courante.
 *
 * @param {string} pathname URL courante (ex: '/admin/quotas')
 * @returns {string} Titre à afficher
 */
function getTitrePage(pathname) {
  // Cherche une correspondance exacte d'abord, puis par préfixe
  for (const [path, titre] of Object.entries(TITRES_PAGES)) {
    if (pathname === path || pathname.startsWith(path + '/')) {
      return titre;
    }
  }
  return 'AgriDistribution';
}

function Topbar() {
  const { user } = useAuth();
  const { toggleSidebar } = useUiStore();
  const location = useLocation();

  // Menu déroulant du profil (ouvert/fermé)
  const [menuProfilOuvert, setMenuProfilOuvert] = useState(false);

  const titre = location.pathname.startsWith('/commandes/')
    ? 'Détail de la commande'
    : location.pathname === '/commandes' && user?.role === 'ADMIN'
      ? 'Commandes de la marketplace'
      : getTitrePage(location.pathname);

  return (
    <header className="bg-white border-b border-gray-200 px-4 py-3 flex items-center justify-between flex-shrink-0">

      {/* ================================================
          CÔTÉ GAUCHE — Hamburger + titre de la page
          ================================================ */}
      <div className="flex items-center gap-3">

        {/* Bouton hamburger — visible uniquement sur mobile */}
        <button
          onClick={toggleSidebar}
          className="lg:hidden p-2 rounded-lg text-gray-500 hover:bg-gray-100 transition-colors"
          aria-label="Ouvrir/fermer le menu"
        >
          <Menu size={20} />
        </button>

        {/* Titre dynamique de la page courante */}
        <h1 className="text-base font-semibold text-gray-900 truncate">
          {titre}
        </h1>
      </div>

      {/* ================================================
          CÔTÉ DROIT — Région, notifications, profil
          ================================================ */}
      <div className="flex items-center gap-2">

        {/* Région de l'utilisateur — petit badge informatif */}
        {user?.region && (
          <div className="hidden sm:flex items-center gap-1 px-2.5 py-1.5 rounded-lg bg-gray-50 border border-gray-200">
            <MapPin size={13} className="text-gray-400" />
            <span className="text-xs text-gray-600">{user.region}</span>
          </div>
        )}

        {/* Bouton notifications */}
        <button
          className="relative p-2 rounded-lg text-gray-500 hover:bg-gray-100 transition-colors"
          aria-label="Notifications"
        >
          <Bell size={18} />
          {/* Point rouge — indique des notifications non lues */}
          <span
            className="absolute top-1.5 right-1.5 w-2 h-2 bg-red-500 rounded-full"
            aria-hidden="true"
          />
        </button>

        {/* ---- Menu profil ---- */}
        <div className="relative">
          <button
            onClick={() => setMenuProfilOuvert(!menuProfilOuvert)}
            className="flex items-center gap-2 px-2 py-1.5 rounded-lg hover:bg-gray-100 transition-colors"
            aria-expanded={menuProfilOuvert}
            aria-haspopup="true"
            aria-label="Menu profil"
          >
            {/* Avatar initiales */}
            <div className="w-7 h-7 rounded-full bg-primary-100 flex items-center justify-center">
              <span className="text-xs font-semibold text-primary-700">
                {getInitiales(user?.nom, user?.prenom)}
              </span>
            </div>

            {/* Nom tronqué — masqué sur très petits écrans */}
            <span className="hidden md:block text-sm font-medium text-gray-700 max-w-[120px] truncate">
              {user?.prenom}
            </span>

            <ChevronDown
              size={14}
              className={`text-gray-400 transition-transform duration-150 ${
                menuProfilOuvert ? 'rotate-180' : ''
              }`}
            />
          </button>

          {/* Menu déroulant profil */}
          {menuProfilOuvert && (
            <>
              {/* Overlay invisible pour fermer le menu en cliquant ailleurs */}
              <div
                className="fixed inset-0 z-10"
                onClick={() => setMenuProfilOuvert(false)}
                aria-hidden="true"
              />

              {/* Contenu du menu */}
              <div className="absolute right-0 top-full mt-1 w-56 bg-white rounded-xl border border-gray-200 shadow-modal z-20 py-1 animate-fade-in">

                {/* Infos utilisateur */}
                <div className="px-4 py-3 border-b border-gray-100">
                  <p className="text-sm font-medium text-gray-900">
                    {user?.prenom} {user?.nom}
                  </p>
                  <p className="text-xs text-gray-500 truncate mt-0.5">
                    {user?.email}
                  </p>
                  <span className="inline-block mt-1.5 px-2 py-0.5 rounded-full bg-primary-50 text-primary-700 text-xs font-medium">
                    {user?.role}
                  </span>
                </div>

              </div>
            </>
          )}
        </div>

      </div>
    </header>
  );
}

export default Topbar;
