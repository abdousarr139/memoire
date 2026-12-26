/**
 * CataloguePage.jsx — Marketplace publique des produits agricoles.
 *
 * PAGE PUBLIQUE : accessible sans connexion.
 * Inclut une navbar en haut avec accès au profil et déconnexion.
 */

import { useState } from 'react';
import { useQuery } from '@tanstack/react-query';
import { useNavigate, Link } from 'react-router-dom';
import { Search, ShoppingCart, MapPin, Leaf, LogOut, User, LayoutDashboard } from 'lucide-react';

import Spinner from '@/components/ui/Spinner';
import Badge from '@/components/ui/Badge';
import Button from '@/components/ui/Button';
import { EmptyState, Pagination } from '@/components/ui/StatCard';
import { usePagination, useDebounce } from '@/hooks/useDebounce';
import useAuth from '@/hooks/useAuth';
import useLogout from '@/hooks/useLogout';
import { produitApi } from '@/api/index';
import { formatMonnaie, formatQuantite, truncate, getInitiales } from '@/utils/formatters';
import { CATEGORIES_PRODUITS, BADGE_VARIANT_PRODUIT } from '@/utils/constants';
import { photoProduit, iconeCategorie } from '@/utils/imagesProduits';

/**
 * Barre de navigation supérieure de la marketplace.
 * Affiche : logo | liens | boutons connexion/déconnexion selon l'état auth.
 */
function MarketplaceNavbar() {
  const { isAuthenticated, user, getDashboardRoute } = useAuth();
  const navigate = useNavigate();
  const [menuOuvert, setMenuOuvert] = useState(false);
  // redirectTo: null → on reste sur la marketplace (page publique) après déconnexion
  const handleLogout = useLogout({ redirectTo: null });

  return (
    <nav className="bg-white border-b border-gray-200 px-4 py-3 flex items-center justify-between sticky top-0 z-10">

      {/* Logo */}
      <Link to="/marketplace" className="flex items-center gap-2 no-underline">
        <div className="w-8 h-8 rounded-lg bg-primary-600 flex items-center justify-center">
          <Leaf size={16} className="text-white" />
        </div>
        <span className="font-semibold text-gray-900 text-sm">AgriDistribution</span>
      </Link>

      {/* Actions droite */}
      <div className="flex items-center gap-2">

        {isAuthenticated ? (
          <>
            {/* Bouton dashboard */}
            <Button
              variant="secondary"
              size="sm"
              icon={<LayoutDashboard size={14} />}
              onClick={() => navigate(getDashboardRoute())}
            >
              <span className="hidden sm:inline">Tableau de bord</span>
            </Button>

            {/* Menu profil */}
            <div className="relative">
              <button
                onClick={() => setMenuOuvert(!menuOuvert)}
                className="flex items-center gap-2 px-2 py-1.5 rounded-lg hover:bg-gray-100 transition-colors"
              >
                <div className="w-7 h-7 rounded-full bg-primary-100 flex items-center justify-center">
                  <span className="text-xs font-semibold text-primary-700">
                    {getInitiales(user?.nom, user?.prenom)}
                  </span>
                </div>
                <span className="hidden sm:block text-sm font-medium text-gray-700 max-w-[100px] truncate">
                  {user?.prenom}
                </span>
              </button>

              {/* Dropdown */}
              {menuOuvert && (
                <>
                  <div
                    className="fixed inset-0 z-10"
                    onClick={() => setMenuOuvert(false)}
                  />
                  <div className="absolute right-0 top-full mt-1 w-48 bg-white rounded-xl border border-gray-200 shadow-modal z-20 py-1 animate-fade-in">
                    {/* Infos utilisateur */}
                    <div className="px-4 py-3 border-b border-gray-100">
                      <p className="text-sm font-medium text-gray-900 truncate">
                        {user?.prenom} {user?.nom}
                      </p>
                      <p className="text-xs text-gray-400 mt-0.5">{user?.role}</p>
                    </div>
                    {/* Déconnexion */}
                    <button
                      onClick={() => { setMenuOuvert(false); handleLogout(); }}
                      className="w-full flex items-center gap-2 px-4 py-2.5 text-sm text-red-600 hover:bg-red-50 transition-colors"
                    >
                      <LogOut size={15} />
                      Se déconnecter
                    </button>
                  </div>
                </>
              )}
            </div>
          </>
        ) : (
          <>
            <Button
              variant="secondary"
              size="sm"
              onClick={() => navigate('/login')}
            >
              Se connecter
            </Button>
            <Button
              size="sm"
              onClick={() => navigate('/register')}
            >
              S'inscrire
            </Button>
          </>
        )}
      </div>
    </nav>
  );
}

function CataloguePage() {
  const navigate            = useNavigate();
  const { isAuthenticated, isAcheteur } = useAuth();

  // Filtres
  const [search, setSearch]       = useState('');
  const [categorie, setCategorie] = useState('');
  const debouncedSearch = useDebounce(search, 300);

  // Pagination
  const { page, setPage, paginationParams } = usePagination({
    defaultSize: 12,
    defaultSort: 'datePublication,desc',
  });

  // Fetch produits selon le mode (recherche, catégorie, ou tout)
  const { data, isLoading } = useQuery({
    queryKey: ['catalogue', debouncedSearch, categorie, paginationParams],
    queryFn: () => {
      if (debouncedSearch) {
        return produitApi.rechercher(debouncedSearch, paginationParams);
      }
      if (categorie) {
        return produitApi.parCategorie(categorie, paginationParams);
      }
      return produitApi.catalogue(paginationParams);
    },
  });

  function handleSearchChange(e) {
    setSearch(e.target.value);
    setPage(0);
    if (e.target.value) setCategorie('');
  }

  function handleCategorieChange(e) {
    setCategorie(e.target.value);
    setPage(0);
    if (e.target.value) setSearch('');
  }

  return (
    <div className="min-h-screen bg-gray-50">

      {/* ---- Navbar sticky ---- */}
      <MarketplaceNavbar />

      <div className="max-w-6xl mx-auto px-4 py-6 space-y-6">

        {/* ---- En-tête marketplace ---- */}
        <div className="text-center py-4">
          <h1 className="text-2xl font-semibold text-gray-900">Marketplace AgriDistribution</h1>
          <p className="text-gray-500 mt-1 text-sm">
            Achetez directement auprès des agriculteurs du Sénégal
          </p>
        </div>

        {/* ---- Barre de recherche + filtre ---- */}
        <div className="flex flex-col sm:flex-row gap-3">
          <div className="relative flex-1">
            <Search size={16} className="absolute left-3 top-1/2 -translate-y-1/2 text-gray-400" />
            <input
              type="search"
              placeholder="Rechercher un produit... (arachide, maïs, tomates...)"
              value={search}
              onChange={handleSearchChange}
              className="form-input pl-9 w-full"
            />
          </div>
          <select
            value={categorie}
            onChange={handleCategorieChange}
            className="form-input w-full sm:w-48"
          >
            <option value="">Toutes catégories</option>
            {CATEGORIES_PRODUITS.map(c => (
              <option key={c} value={c}>{c}</option>
            ))}
          </select>
        </div>

        {/* ---- Résultats ---- */}
        {isLoading ? (
          <div className="flex items-center justify-center h-64">
            <Spinner size="lg" />
          </div>
        ) : !data?.content?.length ? (
          <EmptyState
            icon={<ShoppingCart size={32} />}
            titre="Aucun produit disponible"
            description={search ? `Aucun résultat pour "${search}"` : 'Aucun produit disponible pour le moment.'}
            action={search ? {
              label: 'Voir tout le catalogue',
              onClick: () => { setSearch(''); setCategorie(''); },
            } : undefined}
          />
        ) : (
          <>
            <p className="text-sm text-gray-500">
              {data.totalElements} produit{data.totalElements > 1 ? 's' : ''} disponible{data.totalElements > 1 ? 's' : ''}
              {search && ` pour "${search}"`}
              {categorie && ` dans "${categorie}"`}
            </p>

            <div className="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-3 xl:grid-cols-4 gap-4">
              {data.content.map((produit) => (
                <ProduitCard
                  key={produit.id}
                  produit={produit}
                  isAcheteur={isAcheteur}
                  onDetail={() => navigate(`/marketplace/${produit.id}`)}
                />
              ))}
            </div>

            <Pagination page={data} onPageChange={setPage} />
          </>
        )}
      </div>
    </div>
  );
}

/**
 * Carte d'un produit dans la grille du catalogue.
 */
function ProduitCard({ produit, isAcheteur, onDetail }) {
  return (
    <div
      className="card overflow-hidden cursor-pointer hover:shadow-md transition-shadow group"
      onClick={onDetail}
    >
      {photoProduit(produit) ? (
        <img
          src={photoProduit(produit)}
          alt={produit.nom}
          loading="lazy"
          className="h-40 w-full object-cover group-hover:scale-105 transition-transform duration-300"
        />
      ) : (
        <div className="h-40 bg-gradient-to-br from-primary-50 to-green-100 flex items-center justify-center">
          <span className="text-4xl">{iconeCategorie(produit.categorie)}</span>
        </div>
      )}

      <div className="p-4">
        <Badge variant={BADGE_VARIANT_PRODUIT[produit.statut]} className="mb-2">
          {produit.categorie}
        </Badge>

        <h3 className="font-semibold text-gray-900 text-sm group-hover:text-primary-700 transition-colors">
          {produit.nom}
        </h3>

        {produit.description && (
          <p className="text-xs text-gray-500 mt-1 line-clamp-2">
            {truncate(produit.description, 80)}
          </p>
        )}

        {produit.region && (
          <div className="flex items-center gap-1 mt-2">
            <MapPin size={11} className="text-gray-400" />
            <span className="text-xs text-gray-400">{produit.region}</span>
          </div>
        )}

        <div className="mt-3 flex items-end justify-between">
          <div>
            <p className="text-base font-bold text-gray-900">
              {formatMonnaie(produit.prixUnitaire)}
            </p>
            <p className="text-xs text-gray-500">par {produit.unite}</p>
          </div>
          <span className="text-xs text-primary-600 font-medium">
            {formatQuantite(produit.quantiteDisponible, produit.unite)} dispo
          </span>
        </div>

        <Button
          variant={isAcheteur ? 'primary' : 'secondary'}
          size="sm"
          className="w-full mt-3"
          icon={<ShoppingCart size={13} />}
          onClick={(e) => { e.stopPropagation(); onDetail(); }}
        >
          {isAcheteur ? 'Commander' : 'Voir le détail'}
        </Button>
      </div>
    </div>
  );
}

export default CataloguePage;
