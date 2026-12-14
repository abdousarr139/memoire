/**
 * QuotaListPage.jsx — Liste des quotas par saison.
 */

import { useState } from 'react';
import { useQuery } from '@tanstack/react-query';
import { Package } from 'lucide-react';
import { useNavigate } from 'react-router-dom';

import Badge from '@/components/ui/Badge';
import Button from '@/components/ui/Button';
import Spinner from '@/components/ui/Spinner';
import { EmptyState, Pagination } from '@/components/ui/StatCard';
import { usePagination } from '@/hooks/useDebounce';
import { quotaApi } from '@/api/index';
import { formatQuantite, formatDate, formatNomComplet } from '@/utils/formatters';
import {
  SAISONS_DISPONIBLES, BADGE_VARIANT_QUOTA, LABELS_STATUT_QUOTA,
} from '@/utils/constants';
import useAuth from '@/hooks/useAuth';

function QuotaListPage() {
  const navigate      = useNavigate();
  const { isAdmin }   = useAuth();
  const [saison, setSaison] = useState(SAISONS_DISPONIBLES[0]);
  const { page, setPage, paginationParams } = usePagination({ defaultSize: 25, defaultSort: 'id,desc' });

  const { data, isLoading } = useQuery({
    queryKey: ['quotas', saison, paginationParams],
    queryFn:  () => quotaApi.getBySaison(saison, paginationParams),
  });

  return (
    <div className="space-y-5">

      {/* ---- Sélecteur de saison + bouton nouveau quota ---- */}
      <div className="flex items-center justify-between gap-3">
        <select
          value={saison}
          onChange={(e) => { setSaison(e.target.value); setPage(0); }}
          className="form-input w-auto min-w-[200px]"
        >
          {SAISONS_DISPONIBLES.map(s => (
            <option key={s} value={s}>{s}</option>
          ))}
        </select>

        {isAdmin && (
          <Button
            icon={<Package size={15} />}
            onClick={() => navigate('/admin/quotas/nouveau')}
          >
            Attribuer un quota
          </Button>
        )}
      </div>

      {/* ---- Tableau ---- */}
      <div className="card">
        {isLoading ? (
          <div className="flex items-center justify-center h-48"><Spinner size="lg" /></div>
        ) : !data?.content?.length ? (
          <EmptyState
            icon={<Package size={28} />}
            titre="Aucun quota pour cette saison"
            description="Attribuez des quotas aux agriculteurs vérifiés."
          />
        ) : (
          <>
            <div className="table-container">
              <table className="table">
                <thead>
                  <tr>
                    <th>Agriculteur</th>
                    <th>Région</th>
                    <th>Intrant</th>
                    <th>Alloué</th>
                    <th>Reçu</th>
                    <th>Reste</th>
                    <th>Statut</th>
                    <th>Date</th>
                  </tr>
                </thead>
                <tbody>
                  {data.content.map((quota) => {
                    // Pourcentage de progression
                    const pct = quota.quantiteAllouee > 0
                      ? Math.round((quota.quantiteRecue / quota.quantiteAllouee) * 100)
                      : 0;
                    const restant = quota.quantiteAllouee - quota.quantiteRecue;

                    return (
                      <tr key={quota.id}>
                        <td className="font-medium">{quota.agriculteurNom}</td>
                        <td className="text-gray-500">{quota.region || '—'}</td>
                        <td>{quota.intrant?.nom}</td>
                        <td>{formatQuantite(quota.quantiteAllouee, quota.intrant?.unite)}</td>
                        <td>
                          {/* Barre de progression inline */}
                          <div className="flex items-center gap-2">
                            <div className="w-16 bg-gray-100 rounded-full h-1.5">
                              <div
                                className="h-1.5 rounded-full bg-primary-500"
                                style={{ width: `${Math.min(pct, 100)}%` }}
                              />
                            </div>
                            <span className="text-xs">
                              {formatQuantite(quota.quantiteRecue, quota.intrant?.unite)}
                            </span>
                          </div>
                        </td>
                        <td className={restant <= 0 ? 'text-gray-400' : 'text-primary-700 font-medium'}>
                          {formatQuantite(restant, quota.intrant?.unite)}
                        </td>
                        <td>
                          <Badge variant={BADGE_VARIANT_QUOTA[quota.statut]}>
                            {LABELS_STATUT_QUOTA[quota.statut]}
                          </Badge>
                        </td>
                        <td className="text-gray-500">{formatDate(quota.dateAttribution)}</td>
                      </tr>
                    );
                  })}
                </tbody>
              </table>
            </div>
            <div className="px-5 pb-4">
              <Pagination page={data} onPageChange={setPage} />
            </div>
          </>
        )}
      </div>
    </div>
  );
}

export default QuotaListPage;
