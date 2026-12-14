/**
 * RapportDashboard.jsx — Rapports et statistiques (ADMIN uniquement).
 *
 * CONTENU :
 *   - Sélecteur de saison pour les rapports de distribution
 *   - Stats globales : CA, commandes, taux de distribution
 *   - Graphique en barres : quotas alloués vs distribués par intrant
 */

import { useState } from 'react';
import { useQuery } from '@tanstack/react-query';
import {
  BarChart, Bar, XAxis, YAxis, CartesianGrid, Tooltip,
  Legend, ResponsiveContainer,
} from 'recharts';
import { BarChart3 } from 'lucide-react';

import Spinner from '@/components/ui/Spinner';
import { StatCard } from '@/components/ui/StatCard';
import { rapportApi } from '@/api/index';
import { formatMonnaie } from '@/utils/formatters';
import { SAISONS_DISPONIBLES } from '@/utils/constants';

function RapportDashboard() {
  const [saison, setSaison] = useState(SAISONS_DISPONIBLES[0]);

  // Dashboard global
  const { data: dashboard } = useQuery({
    queryKey: ['rapport-dashboard'],
    queryFn:  rapportApi.dashboard,
  });

  // Rapport distributions par saison
  const { data: rapportDist, isLoading: loadingDist } = useQuery({
    queryKey: ['rapport-distributions', saison],
    queryFn:  () => rapportApi.distributions(saison),
  });

  // Préparer les données pour Recharts
  const chartData = rapportDist?.statistiques_quotas?.map(([totalAlloue, totalDistribue]) => ({
    name: saison,
    'Alloué (kg)':    Math.round(totalAlloue || 0),
    'Distribué (kg)': Math.round(totalDistribue || 0),
  })) || [];

  return (
    <div className="space-y-6">

      {/* ---- KPIs globaux ---- */}
      <div className="grid grid-cols-1 sm:grid-cols-2 xl:grid-cols-4 gap-4">
        <StatCard
          label="CA ce mois (FCFA)"
          value={formatMonnaie(dashboard?.ca_mois_courant_fcfa)}
          color="green"
        />
        <StatCard
          label="Agriculteurs vérifiés"
          value={dashboard?.agriculteurs_verifies ?? '—'}
          color="blue"
        />
        <StatCard
          label="Superficie totale (ha)"
          value={dashboard?.superficie_totale_ha
            ? `${Math.round(dashboard.superficie_totale_ha)} ha`
            : '—'}
          color="amber"
        />
        <StatCard
          label="Stocks critiques"
          value={dashboard?.stocks_critiques ?? '—'}
          color={dashboard?.stocks_critiques > 0 ? 'red' : 'green'}
        />
      </div>

      {/* ---- Rapport distributions ---- */}
      <div className="card p-6">
        <div className="flex items-center justify-between mb-5">
          <h2 className="text-sm font-semibold text-gray-800 flex items-center gap-2">
            <BarChart3 size={16} className="text-primary-600" />
            Distribution des intrants
          </h2>
          <select
            value={saison}
            onChange={(e) => setSaison(e.target.value)}
            className="form-input w-auto"
          >
            {SAISONS_DISPONIBLES.map(s => (
              <option key={s} value={s}>{s}</option>
            ))}
          </select>
        </div>

        {/* Stats textuelles */}
        <div className="grid grid-cols-2 sm:grid-cols-3 gap-4 mb-6">
          <div className="p-3 rounded-xl bg-gray-50">
            <p className="text-xs text-gray-400 mb-1">Quotas non retirés</p>
            <p className="text-xl font-semibold text-gray-900">
              {rapportDist?.quotas_non_retires ?? '—'}
            </p>
          </div>
        </div>

        {/* Graphique barres */}
        {loadingDist ? (
          <div className="flex items-center justify-center h-48">
            <Spinner size="lg" />
          </div>
        ) : chartData.length === 0 ? (
          <div className="flex items-center justify-center h-48 text-gray-400 text-sm">
            Aucune donnée pour cette saison
          </div>
        ) : (
          <ResponsiveContainer width="100%" height={280}>
            <BarChart data={chartData} margin={{ top: 5, right: 20, left: 0, bottom: 5 }}>
              <CartesianGrid strokeDasharray="3 3" stroke="#f0f0f0" />
              <XAxis dataKey="name" tick={{ fontSize: 12 }} />
              <YAxis tick={{ fontSize: 12 }} />
              <Tooltip
                formatter={(value, name) => [`${value.toLocaleString('fr-FR')} kg`, name]}
                contentStyle={{ borderRadius: 8, fontSize: 13 }}
              />
              <Legend />
              <Bar dataKey="Alloué (kg)"    fill="#bbf7d0" radius={[4,4,0,0]} />
              <Bar dataKey="Distribué (kg)" fill="#16a34a" radius={[4,4,0,0]} />
            </BarChart>
          </ResponsiveContainer>
        )}
      </div>

    </div>
  );
}

export default RapportDashboard;
