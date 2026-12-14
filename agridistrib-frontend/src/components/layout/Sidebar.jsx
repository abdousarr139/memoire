/**
 * Sidebar.jsx — Barre de navigation latérale.
 *
 * COMPORTEMENT PAR RÔLE :
 *   Chaque rôle voit uniquement les liens qui le concernent.
 *   Un agriculteur ne voit pas les menus admin, et inversement.
 *
 *   ADMIN        → Dashboard, Agriculteurs, Quotas, Stocks, Rapports
 *   AGRICULTEUR  → Mon profil, Mes quotas, Marketplace, Mes ventes, Mes commandes
 *   DISTRIBUTEUR → Mes stocks, Distributions, Agriculteurs
 *   ACHETEUR     → Marketplace, Mes commandes
 *
 * STRUCTURE :
 *   ┌─────────────────────┐
 *   │ Logo + nom app      │  ← En-tête fixe
 *   ├─────────────────────┤
 *   │ Navigation (scroll) │  ← Liens par groupe
 *   ├─────────────────────┤
 *   │ Profil utilisateur  │  ← Pied fixe
 *   └─────────────────────┘
 */

import { NavLink } from 'react-router-dom';
import {
  LayoutDashboard, Users, Package, Boxes, FileBarChart,
  ShoppingBag, ShoppingCart, Truck, ClipboardList,
  Leaf, UserCircle, LogOut, Sprout, BarChart3, Receipt,
} from 'lucide-react';
import useAuth from '@/hooks/useAuth';
import useLogout from '@/hooks/useLogout';
import useUiStore from '@/store/uiStore';
import { ROLES } from '@/utils/constants';
import { getInitiales } from '@/utils/formatters';

/**
 * Configuration de la navigation par rôle.
 * Chaque groupe a un titre de section et une liste de liens.
 *
 * Structure d'un lien :
 *   { to, label, icon: <Composant Lucide /> }
 */
const NAV_CONFIG = {

  [ROLES.ADMIN]: [
    {
      section: 'Tableau de bord',
      liens: [
        { to: '/admin/dashboard', label: 'Dashboard',      icon: <LayoutDashboard size={18} /> },
        { to: '/admin/rapports',  label: 'Rapports',       icon: <BarChart3 size={18} /> },
      ],
    },
    {
      section: 'Gestion intrants',
      liens: [
        { to: '/admin/agriculteurs', label: 'Agriculteurs', icon: <Users size={18} /> },
        { to: '/admin/quotas',       label: 'Quotas',       icon: <ClipboardList size={18} /> },
        { to: '/distributeur/stocks',label: 'Stocks',       icon: <Boxes size={18} /> },
      ],
    },
    {
      section: 'Marketplace',
      liens: [
        { to: '/marketplace',  label: 'Catalogue', icon: <ShoppingBag size={18} /> },
        { to: '/commandes',    label: 'Commandes', icon: <ShoppingCart size={18} /> },
      ],
    },
  ],

  [ROLES.AGRICULTEUR]: [
    {
      section: 'Mon espace',
      liens: [
        { to: '/agriculteur/dashboard', label: 'Tableau de bord', icon: <LayoutDashboard size={18} /> },
        { to: '/agriculteur/profil',    label: 'Mon profil',      icon: <UserCircle size={18} /> },
      ],
    },
    {
      section: 'Vente',
      liens: [
        { to: '/marketplace',                  label: 'Catalogue',          icon: <ShoppingBag size={18} /> },
        { to: '/agriculteur/produits/publier', label: 'Publier une annonce', icon: <Sprout size={18} /> },
        { to: '/agriculteur/ventes',           label: 'Mes ventes',          icon: <Receipt size={18} /> },
        { to: '/commandes',                    label: 'Mes commandes',       icon: <ShoppingCart size={18} /> },
      ],
    },
  ],

  [ROLES.DISTRIBUTEUR]: [
    {
      section: 'Mon espace',
      liens: [
        { to: '/distributeur/dashboard', label: 'Tableau de bord', icon: <LayoutDashboard size={18} /> },
      ],
    },
    {
      section: 'Distribution',
      liens: [
        { to: '/distributeur/stocks',               label: 'Mes stocks',     icon: <Boxes size={18} /> },
        { to: '/distributeur/distributions/nouvelle', label: 'Livraison',    icon: <Truck size={18} /> },
        { to: '/distributeur/distributions',          label: 'Historique',   icon: <FileBarChart size={18} /> },
      ],
    },
    {
      section: 'Agriculteurs',
      liens: [
        { to: '/admin/agriculteurs', label: 'Liste agriculteurs', icon: <Users size={18} /> },
      ],
    },
  ],

  [ROLES.ACHETEUR]: [
    {
      section: 'Marketplace',
      liens: [
        { to: '/marketplace', label: 'Catalogue',     icon: <ShoppingBag size={18} /> },
        { to: '/commandes',   label: 'Mes commandes', icon: <ShoppingCart size={18} /> },
      ],
    },
  ],
};

function Sidebar() {
  const { user, isAdmin } = useAuth();
  const { fermerSidebar } = useUiStore();
  const handleLogout = useLogout({ redirectTo: '/login' });

  // Récupérer la config de navigation selon le rôle de l'utilisateur
  const navGroups = NAV_CONFIG[user?.role] || [];

  /**
   * Ferme la sidebar sur mobile après navigation.
   * Sur desktop, fermerSidebar() n'a pas d'effet visible.
   */
  function handleNavClick() {
    fermerSidebar();
  }

  return (
    <div className="flex flex-col h-full bg-white border-r border-gray-200">

      {/* ================================================
          EN-TÊTE — Logo et nom de l'application
          ================================================ */}
      <div className="flex items-center gap-3 px-5 py-5 border-b border-gray-100">
        {/* Icône feuille verte → couleur primaire */}
        <div className="w-9 h-9 rounded-xl bg-primary-600 flex items-center justify-center flex-shrink-0">
          <Leaf size={20} className="text-white" />
        </div>
        <div>
          <p className="font-semibold text-gray-900 text-base leading-tight">AgriDistrib</p>
          <p className="text-xs text-gray-400">Sénégal — 2025</p>
        </div>
      </div>

      {/* ================================================
          NAVIGATION — Liens par groupe (scrollable)
          flex-1 prend tout l'espace entre header et footer
          ================================================ */}
      <nav
        className="flex-1 overflow-y-auto px-3 py-4 space-y-6 scrollbar-thin"
        aria-label="Navigation principale"
      >
        {navGroups.map((groupe) => (
          <div key={groupe.section}>

            {/* Titre de la section */}
            <p className="px-3 mb-2 text-xs font-medium text-gray-400 uppercase tracking-wider">
              {groupe.section}
            </p>

            {/* Liste de liens */}
            <ul className="space-y-0.5">
              {groupe.liens.map((lien) => (
                <li key={lien.to}>
                  <NavLink
                    to={lien.to}
                    onClick={handleNavClick}
                    className={({ isActive }) =>
                      isActive ? 'sidebar-link-active' : 'sidebar-link'
                    }
                  >
                    {/* Icône Lucide */}
                    <span aria-hidden="true" className="flex-shrink-0">
                      {lien.icon}
                    </span>
                    {/* Label du lien */}
                    <span>{lien.label}</span>
                  </NavLink>
                </li>
              ))}
            </ul>
          </div>
        ))}
      </nav>

      {/* ================================================
          PIED — Profil utilisateur + bouton déconnexion
          ================================================ */}
      <div className="border-t border-gray-100 p-3">

        {/* Profil utilisateur */}
        <div className="flex items-center gap-3 px-2 py-2 mb-1 rounded-lg">

          {/* Avatar avec initiales */}
          <div className="w-8 h-8 rounded-full bg-primary-100 flex items-center justify-center flex-shrink-0">
            <span className="text-xs font-semibold text-primary-700">
              {getInitiales(user?.nom, user?.prenom)}
            </span>
          </div>

          {/* Nom + rôle */}
          <div className="flex-1 min-w-0">
            <p className="text-sm font-medium text-gray-900 truncate">
              {user?.prenom} {user?.nom}
            </p>
            <p className="text-xs text-gray-400 truncate">
              {user?.role?.toLowerCase()}
            </p>
          </div>
        </div>

        {/* Bouton déconnexion */}
        <button
          onClick={handleLogout}
          className="w-full sidebar-link text-red-500 hover:bg-red-50 hover:text-red-600"
          aria-label="Se déconnecter"
        >
          <LogOut size={18} aria-hidden="true" />
          <span>Déconnexion</span>
        </button>

      </div>
    </div>
  );
}

export default Sidebar;
