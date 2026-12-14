/**
 * DistributionHistoriquePage.jsx — Historique complet des livraisons.
 *
 * Accessible par le DISTRIBUTEUR (ses livraisons) et l'ADMIN (toutes).
 */

import { useQuery } from '@tanstack/react-query';
import { Truck } from 'lucide-react';

import Badge from '@/components/ui/Badge';
import Spinner from '@/components/ui/Spinner';
import { EmptyState, Pagination } from '@/components/ui/StatCard';
import { usePagination } from '@/hooks/useDebounce';
import { distributionApi } from '@/api/index';
import { formatQuantite, formatDateTime } from '@/utils/formatters';

function DistributionHistoriquePage() {
  const { page, setPage, paginationParams } = usePagination({
    defaultSize: 20,
    defaultSort: 'dateDistribution,desc',
  });

  const { data, isLoading } = useQuery({
    queryKey: ['mes-distributions', paginationParams],
    queryFn:  () => distributionApi.getMesDistributions(paginationParams),
  });

  return (
    <div className="space-y-4">

      {isLoading ? (
        <div className="flex items-center justify-center h-48">
          <Spinner size="lg" />
        </div>
      ) : !data?.content?.length ? (
        <EmptyState
          icon={<Truck size={32} />}
          titre="Aucune livraison enregistrée"
          description="Les livraisons que vous enregistrez apparaîtront ici."
        />
      ) : (
        <div className="card">
          <div className="table-container">
            <table className="table">
              <thead>
                <tr>
                  <th>Date</th>
                  <th>Agriculteur</th>
                  <th>Intrant</th>
                  <th>Quantité</th>
                  <th>Référence</th>
                  <th>Observations</th>
                </tr>
              </thead>
              <tbody>
                {data.content.map((dist) => (
                  <tr key={dist.id}>
                    <td className="text-gray-500 whitespace-nowrap">
                      {formatDateTime(dist.dateDistribution)}
                    </td>
                    <td className="font-medium">{dist.agriculteurNom}</td>
                    <td>{dist.intrantNom}</td>
                    <td className="font-semibold text-primary-700">
                      {formatQuantite(dist.quantiteDistribuee, '')}
                    </td>
                    <td>
                      {dist.reference
                        ? <span className="font-mono text-xs bg-gray-100 px-2 py-0.5 rounded">{dist.reference}</span>
                        : <span className="text-gray-400">—</span>
                      }
                    </td>
                    <td className="text-gray-500 text-xs max-w-[200px] truncate">
                      {dist.observations || '—'}
                    </td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
          <div className="px-5 pb-4">
            <Pagination page={data} onPageChange={setPage} />
          </div>
        </div>
      )}
    </div>
  );
}

export default DistributionHistoriquePage;
