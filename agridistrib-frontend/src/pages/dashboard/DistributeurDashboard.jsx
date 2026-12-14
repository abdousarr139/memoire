/**
 * DistributeurDashboard.jsx — Tableau de bord du distributeur.
 *
 * Montre :
 *   - Ses stocks avec indicateurs de niveau
 *   - Ses dernières distributions effectuées
 *   - Bouton rapide pour enregistrer une nouvelle livraison
 */

import { useQuery } from '@tanstack/react-query';
import { useNavigate } from 'react-router-dom';
import { Boxes, Truck, AlertTriangle, Plus } from 'lucide-react';

import { StatCard, EmptyState } from '@/components/ui/StatCard';
import Spinner from '@/components/ui/Spinner';
import Button from '@/components/ui/Button';
import { stockApi, distributionApi } from '@/api/index';
import { formatQuantite, formatDateTime } from '@/utils/formatters';

function DistributeurDashboard() {
  const navigate = useNavigate();

  // Mes stocks
  const { data: stocks, isLoading } = useQuery({
    queryKey: ['mes-stocks'],
    queryFn:  () => stockApi.getMesStocks({ size: 20 }),
  });

  // Mes dernières distributions
  const { data: distributions } = useQuery({
    queryKey: ['mes-distributions-recentes'],
    queryFn:  () => distributionApi.getMesDistributions({
      size: 5,
      sort: 'dateDistribution,desc',
    }),
  });

  if (isLoading) {
    return (
      <div className="flex items-center justify-center h-64">
        <Spinner size="lg" />
      </div>
    );
  }

  // Compter les stocks critiques localement
  const stocksCritiques = stocks?.content?.filter(s =>
    s.quantiteDisponible <= s.quantiteInitiale * 0.1
  ).length ?? 0;

  return (
    <div className="space-y-6">

      {/* ---- KPIs ---- */}
      <div className="grid grid-cols-1 sm:grid-cols-3 gap-4">
        <StatCard
          label="Types d'intrants en stock"
          value={stocks?.totalElements ?? '—'}
          icon={<Boxes size={20} />}
          color="green"
        />
        <StatCard
          label="Stocks critiques"
          value={stocksCritiques}
          icon={<AlertTriangle size={20} />}
          color={stocksCritiques > 0 ? 'red' : 'green'}
          trend={stocksCritiques > 0 ? 'Réapprovisionnement requis' : 'Tout est OK'}
        />
        <StatCard
          label="Livraisons ce mois"
          value={distributions?.totalElements ?? '—'}
          icon={<Truck size={20} />}
          color="blue"
        />
      </div>

      {/* ---- Action rapide ---- */}
      <div className="p-5 rounded-xl bg-primary-50 border border-primary-100 flex items-center justify-between">
        <div>
          <p className="font-medium text-primary-900">Enregistrer une livraison</p>
          <p className="text-sm text-primary-700 mt-0.5">
            Tracez chaque distribution d'intrant aux agriculteurs
          </p>
        </div>
        <Button
          icon={<Plus size={16} />}
          onClick={() => navigate('/distributeur/distributions/nouvelle')}
        >
          Nouvelle livraison
        </Button>
      </div>

      {/* ---- Stocks ---- */}
      <div className="card">
        <div className="card-header flex items-center justify-between">
          <h2 className="text-sm font-semibold text-gray-800">Mes stocks d'intrants</h2>
          <Button variant="ghost" size="sm" onClick={() => navigate('/distributeur/stocks')}>
            Gérer
          </Button>
        </div>
        <div className="divide-y divide-gray-50">
          {!stocks?.content?.length ? (
            <div className="p-6">
              <EmptyState
                icon={<Boxes size={24} />}
                titre="Aucun stock"
                description="Vos stocks apparaîtront ici après approvisionnement par l'admin."
              />
            </div>
          ) : (
            stocks.content.map((stock) => {
              const pct = stock.quantiteInitiale > 0
                ? Math.round((stock.quantiteDisponible / stock.quantiteInitiale) * 100)
                : 0;
              const critique = pct <= 10;

              return (
                <div key={stock.id} className="px-5 py-4">
                  <div className="flex items-center justify-between mb-2">
                    <div>
                      <p className="text-sm font-medium text-gray-900">{stock.intrant?.nom}</p>
                      <p className="text-xs text-gray-500">{stock.intrant?.type}</p>
                    </div>
                    <span className={`text-sm font-semibold ${critique ? 'text-red-600' : 'text-primary-600'}`}>
                      {formatQuantite(stock.quantiteDisponible, stock.intrant?.unite)}
                    </span>
                  </div>
                  <div className="w-full bg-gray-100 rounded-full h-1.5">
                    <div
                      className={`h-1.5 rounded-full ${critique ? 'bg-red-500' : 'bg-primary-500'}`}
                      style={{ width: `${Math.min(pct, 100)}%` }}
                    />
                  </div>
                  {critique && (
                    <p className="text-xs text-red-500 mt-1 flex items-center gap-1">
                      <AlertTriangle size={11} /> Stock critique — réapprovisionnement requis
                    </p>
                  )}
                </div>
              );
            })
          )}
        </div>
      </div>

      {/* ---- Dernières distributions ---- */}
      <div className="card">
        <div className="card-header flex items-center justify-between">
          <h2 className="text-sm font-semibold text-gray-800">Dernières livraisons</h2>
          <Button variant="ghost" size="sm" onClick={() => navigate('/distributeur/distributions')}>
            Historique complet
          </Button>
        </div>
        <div className="divide-y divide-gray-50">
          {!distributions?.content?.length ? (
            <div className="p-6">
              <EmptyState icon={<Truck size={24} />} titre="Aucune livraison enregistrée" />
            </div>
          ) : (
            distributions.content.map((dist) => (
              <div key={dist.id} className="flex items-center justify-between px-5 py-3">
                <div>
                  <p className="text-sm font-medium text-gray-900">{dist.agriculteurNom}</p>
                  <p className="text-xs text-gray-500">
                    {dist.intrantNom} · {formatQuantite(dist.quantiteDistribuee, '')}
                  </p>
                </div>
                <div className="text-right">
                  <p className="text-xs text-gray-400">{formatDateTime(dist.dateDistribution)}</p>
                  {dist.reference && (
                    <p className="text-xs text-gray-500 font-mono">{dist.reference}</p>
                  )}
                </div>
              </div>
            ))
          )}
        </div>
      </div>

    </div>
  );
}

export default DistributeurDashboard;
