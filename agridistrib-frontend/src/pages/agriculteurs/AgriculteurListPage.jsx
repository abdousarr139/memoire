/**
 * AgriculteurListPage.jsx — Liste paginée des agriculteurs (ADMIN / DISTRIBUTEUR).
 *
 * FONCTIONNALITÉS :
 *   - Filtrage par région et statut de vérification
 *   - Pagination Spring Boot
 *   - Bouton de vérification rapide (ADMIN)
 *   - Clic sur une ligne → détail de l'agriculteur
 */

import { useState } from 'react';
import { useQuery, useMutation, useQueryClient } from '@tanstack/react-query';
import { useNavigate } from 'react-router-dom';
import { UserCheck, UserX, Eye } from 'lucide-react';
import toast from 'react-hot-toast';

import Badge from '@/components/ui/Badge';
import Button from '@/components/ui/Button';
import Spinner from '@/components/ui/Spinner';
import { EmptyState, Pagination } from '@/components/ui/StatCard';
import useAuth from '@/hooks/useAuth';
import { usePagination } from '@/hooks/useDebounce';
import { agriculteurApi } from '@/api/agriculteurApi';
import { formatNomComplet, formatDate } from '@/utils/formatters';
import {
  STATUT_VERIFICATION, REGIONS_SENEGAL,
  BADGE_VARIANT_VERIFICATION, LABELS_STATUT_VERIFICATION,
} from '@/utils/constants';

function AgriculteurListPage() {
  const navigate     = useNavigate();
  const { isAdmin }  = useAuth();
  const queryClient  = useQueryClient();

  // Filtres
  const [region, setRegion] = useState('');
  const [statut, setStatut] = useState('');

  // Pagination
  const { page, setPage, paginationParams } = usePagination();

  // Fetch agriculteurs
  const { data, isLoading } = useQuery({
    queryKey: ['agriculteurs', region, statut, paginationParams],
    queryFn:  () => agriculteurApi.getAll({
      ...paginationParams,
      ...(region && { region }),
      ...(statut && { statut }),
    }),
  });

  // Mutation : vérifier un dossier
  const verifierMutation = useMutation({
    mutationFn: ({ id, nouveauStatut }) =>
      agriculteurApi.verifier(id, nouveauStatut),
    onSuccess: (_, { nouveauStatut }) => {
      queryClient.invalidateQueries({ queryKey: ['agriculteurs'] });
      queryClient.invalidateQueries({ queryKey: ['rapport-dashboard'] });
      toast.success(
        nouveauStatut === STATUT_VERIFICATION.VERIFIE
          ? 'Dossier vérifié avec succès'
          : 'Dossier rejeté'
      );
    },
    onError: () => toast.error('Impossible de modifier le statut'),
  });

  return (
    <div className="space-y-5">

      {/* ---- Filtres ---- */}
      <div className="card p-4 flex flex-wrap gap-3">
        <select
          value={region}
          onChange={(e) => { setRegion(e.target.value); setPage(0); }}
          className="form-input w-auto min-w-[160px]"
        >
          <option value="">Toutes les régions</option>
          {REGIONS_SENEGAL.map(r => (
            <option key={r} value={r}>{r}</option>
          ))}
        </select>

        <select
          value={statut}
          onChange={(e) => { setStatut(e.target.value); setPage(0); }}
          className="form-input w-auto min-w-[160px]"
        >
          <option value="">Tous les statuts</option>
          {Object.entries(LABELS_STATUT_VERIFICATION).map(([val, label]) => (
            <option key={val} value={val}>{label}</option>
          ))}
        </select>

        {(region || statut) && (
          <Button variant="secondary" size="sm"
            onClick={() => { setRegion(''); setStatut(''); setPage(0); }}>
            Réinitialiser
          </Button>
        )}
      </div>

      {/* ---- Tableau ---- */}
      <div className="card">
        {isLoading ? (
          <div className="flex items-center justify-center h-48">
            <Spinner size="lg" />
          </div>
        ) : !data?.content?.length ? (
          <EmptyState titre="Aucun agriculteur trouvé" description="Modifiez les filtres." />
        ) : (
          <>
            <div className="table-container">
              <table className="table">
                <thead>
                  <tr>
                    <th>Nom</th>
                    <th>Région</th>
                    <th>NIN</th>
                    <th>Superficie (ha)</th>
                    <th>Inscription</th>
                    <th>Statut</th>
                    {isAdmin && <th>Actions</th>}
                  </tr>
                </thead>
                <tbody>
                  {data.content.map((agri) => (
                    <tr key={agri.id}>
                      <td>
                        <div className="flex items-center gap-2">
                          <div className="w-7 h-7 rounded-full bg-primary-100 flex items-center justify-center text-xs font-semibold text-primary-700 flex-shrink-0">
                            {agri.utilisateur?.prenom?.charAt(0)}{agri.utilisateur?.nom?.charAt(0)}
                          </div>
                          <div>
                            <p className="font-medium text-gray-900">
                              {formatNomComplet(agri.utilisateur?.nom, agri.utilisateur?.prenom)}
                            </p>
                            <p className="text-xs text-gray-500">{agri.utilisateur?.telephone}</p>
                          </div>
                        </div>
                      </td>
                      <td>{agri.utilisateur?.region}</td>
                      <td className="font-mono text-xs">{agri.nin}</td>
                      <td>{agri.superficieHa} ha</td>
                      <td>{formatDate(agri.createdAt)}</td>
                      <td>
                        <Badge variant={BADGE_VARIANT_VERIFICATION[agri.statutVerification]}>
                          {LABELS_STATUT_VERIFICATION[agri.statutVerification]}
                        </Badge>
                      </td>
                      {isAdmin && (
                        <td>
                          <div className="flex items-center gap-1">
                            <Button variant="ghost" size="sm"
                              icon={<Eye size={14} />}
                              onClick={() => navigate(`/admin/agriculteurs/${agri.id}`)}>
                              Voir
                            </Button>
                            {agri.statutVerification === STATUT_VERIFICATION.EN_ATTENTE && (
                              <>
                                <Button
                                  variant="ghost" size="sm"
                                  icon={<UserCheck size={14} />}
                                  className="text-green-600 hover:bg-green-50"
                                  loading={verifierMutation.isPending}
                                  onClick={() => verifierMutation.mutate({
                                    id: agri.id,
                                    nouveauStatut: STATUT_VERIFICATION.VERIFIE,
                                  })}>
                                  Vérifier
                                </Button>
                                <Button
                                  variant="ghost" size="sm"
                                  icon={<UserX size={14} />}
                                  className="text-red-600 hover:bg-red-50"
                                  loading={verifierMutation.isPending}
                                  onClick={() => verifierMutation.mutate({
                                    id: agri.id,
                                    nouveauStatut: STATUT_VERIFICATION.REJETE,
                                  })}>
                                  Rejeter
                                </Button>
                              </>
                            )}
                          </div>
                        </td>
                      )}
                    </tr>
                  ))}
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

export default AgriculteurListPage;
