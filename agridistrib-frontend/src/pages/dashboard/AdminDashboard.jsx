/**
 * AdminDashboard.jsx — Tableau de bord de l'administrateur.
 *
 * CONTENU :
 *   - 4 KPI cards : agriculteurs vérifiés, dossiers en attente,
 *                   stocks critiques, CA marketplace du mois
 *   - Tableau des dossiers agriculteurs en attente de vérification
 *   - Liste des stocks critiques
 *   - Graphique distributions par saison
 *
 * Toutes les données viennent de GET /api/rapports/dashboard
 * et de quelques appels complémentaires.
 */

import { useQuery } from '@tanstack/react-query';
import { useNavigate } from 'react-router-dom';
import { Users, Boxes, AlertTriangle, TrendingUp, CheckCircle, Clock } from 'lucide-react';

import { StatCard } from '@/components/ui/StatCard';
import { EmptyState } from '@/components/ui/StatCard';
import Badge from '@/components/ui/Badge';
import Spinner from '@/components/ui/Spinner';
import Button from '@/components/ui/Button';
import { rapportApi } from '@/api/index';
import { agriculteurApi } from '@/api/agriculteurApi';
import { stockApi } from '@/api/index';
import {
  formatMonnaie, formatNomComplet, formatDate,
} from '@/utils/formatters';
import {
  STATUT_VERIFICATION, BADGE_VARIANT_VERIFICATION, LABELS_STATUT_VERIFICATION,
} from '@/utils/constants';

function AdminDashboard() {
  const navigate = useNavigate();

  // ---- Données du dashboard global ----
  const { data: dashboard, isLoading: loadingDash } = useQuery({
    queryKey: ['rapport-dashboard'],
    queryFn:  rapportApi.dashboard,
    staleTime: 2 * 60 * 1000, // 2 minutes (données du dashboard plus dynamiques)
  });

  // ---- Dossiers en attente de vérification ----
  const { data: dossiers } = useQuery({
    queryKey: ['agriculteurs-en-attente'],
    queryFn:  () => agriculteurApi.getAll({
      statut: STATUT_VERIFICATION.EN_ATTENTE,
      size: 5,
      sort: 'createdAt,desc',
    }),
  });

  // ---- Stocks critiques ----
  const { data: stocksCritiques } = useQuery({
    queryKey: ['stocks-critiques'],
    queryFn:  () => stockApi.getAlertes({ size: 5 }),
  });

  if (loadingDash) {
    return (
      <div className="flex items-center justify-center h-64">
        <Spinner size="lg" />
      </div>
    );
  }

  return (
    <div className="space-y-6">

      {/* ================================================
          KPI CARDS — métriques clés
          ================================================ */}
      <div className="grid grid-cols-1 sm:grid-cols-2 xl:grid-cols-4 gap-4">

        <StatCard
          label="Agriculteurs vérifiés"
          value={dashboard?.agriculteurs_verifies ?? '—'}
          icon={<CheckCircle size={20} />}
          color="green"
          trend={`${dashboard?.agriculteurs_en_attente ?? 0} en attente`}
        />

        <StatCard
          label="Dossiers en attente"
          value={dashboard?.agriculteurs_en_attente ?? '—'}
          icon={<Clock size={20} />}
          color="amber"
          trend="À traiter"
        />

        <StatCard
          label="Stocks critiques"
          value={dashboard?.stocks_critiques ?? '—'}
          icon={<AlertTriangle size={20} />}
          color="red"
          trend="Sous 10% initial"
        />

        <StatCard
          label="CA ce mois (FCFA)"
          value={formatMonnaie(dashboard?.ca_mois_courant_fcfa)}
          icon={<TrendingUp size={20} />}
          color="blue"
          trend="Marketplace"
        />
      </div>

      {/* ================================================
          LIGNE BASSE — 2 tableaux côte à côte
          ================================================ */}
      <div className="grid grid-cols-1 lg:grid-cols-2 gap-6">

        {/* ---- Dossiers en attente ---- */}
        <div className="card">
          <div className="card-header flex items-center justify-between">
            <h2 className="text-sm font-semibold text-gray-800 flex items-center gap-2">
              <Users size={16} className="text-amber-500" />
              Dossiers à vérifier
            </h2>
            <Button
              variant="ghost"
              size="sm"
              onClick={() => navigate('/admin/agriculteurs?statut=EN_ATTENTE')}
            >
              Voir tout
            </Button>
          </div>

          <div className="divide-y divide-gray-50">
            {dossiers?.content?.length === 0 ? (
              <div className="p-6">
                <EmptyState
                  icon={<CheckCircle size={24} />}
                  titre="Aucun dossier en attente"
                  description="Tous les dossiers ont été traités."
                />
              </div>
            ) : (
              dossiers?.content?.map((agri) => (
                <div
                  key={agri.id}
                  className="flex items-center justify-between px-5 py-3 hover:bg-gray-50 cursor-pointer transition-colors"
                  onClick={() => navigate(`/admin/agriculteurs/${agri.id}`)}
                >
                  {/* Avatar + nom */}
                  <div className="flex items-center gap-3">
                    <div className="w-8 h-8 rounded-full bg-amber-100 flex items-center justify-center">
                      <span className="text-xs font-semibold text-amber-700">
                        {agri.utilisateur?.prenom?.charAt(0)}{agri.utilisateur?.nom?.charAt(0)}
                      </span>
                    </div>
                    <div>
                      <p className="text-sm font-medium text-gray-900">
                        {formatNomComplet(agri.utilisateur?.nom, agri.utilisateur?.prenom)}
                      </p>
                      <p className="text-xs text-gray-500">
                        {agri.utilisateur?.region} · {agri.superficieHa} ha
                      </p>
                    </div>
                  </div>
                  <div className="flex items-center gap-2">
                    <span className="text-xs text-gray-400">{formatDate(agri.createdAt)}</span>
                    <Badge variant={BADGE_VARIANT_VERIFICATION[agri.statutVerification]}>
                      {LABELS_STATUT_VERIFICATION[agri.statutVerification]}
                    </Badge>
                  </div>
                </div>
              ))
            )}
          </div>
        </div>

        {/* ---- Stocks critiques ---- */}
        <div className="card">
          <div className="card-header flex items-center justify-between">
            <h2 className="text-sm font-semibold text-gray-800 flex items-center gap-2">
              <Boxes size={16} className="text-red-500" />
              Stocks critiques
            </h2>
            <Button variant="ghost" size="sm" onClick={() => navigate('/distributeur/stocks')}>
              Voir tout
            </Button>
          </div>

          <div className="divide-y divide-gray-50">
            {!stocksCritiques?.content?.length ? (
              <div className="p-6">
                <EmptyState
                  icon={<Boxes size={24} />}
                  titre="Aucun stock critique"
                  description="Tous les stocks sont au-dessus du seuil d'alerte."
                />
              </div>
            ) : (
              stocksCritiques.content.map((stock) => {
                // Calcul du pourcentage restant
                const pct = stock.quantiteInitiale > 0
                  ? Math.round((stock.quantiteDisponible / stock.quantiteInitiale) * 100)
                  : 0;

                return (
                  <div key={stock.id} className="px-5 py-3">
                    <div className="flex items-center justify-between mb-1.5">
                      <div>
                        <p className="text-sm font-medium text-gray-900">
                          {stock.intrant?.nom}
                        </p>
                        <p className="text-xs text-gray-500">
                          {stock.distributeur?.codeAgence}
                        </p>
                      </div>
                      <span className={`text-sm font-semibold ${pct <= 5 ? 'text-red-600' : 'text-amber-600'}`}>
                        {pct}%
                      </span>
                    </div>
                    {/* Barre de progression */}
                    <div className="w-full bg-gray-100 rounded-full h-1.5">
                      <div
                        className={`h-1.5 rounded-full transition-all ${
                          pct <= 5 ? 'bg-red-500' : 'bg-amber-400'
                        }`}
                        style={{ width: `${pct}%` }}
                      />
                    </div>
                    <p className="text-xs text-gray-400 mt-1">
                      {stock.quantiteDisponible} / {stock.quantiteInitiale} {stock.intrant?.unite}
                    </p>
                  </div>
                );
              })
            )}
          </div>
        </div>

      </div>
    </div>
  );
}

export default AdminDashboard;
