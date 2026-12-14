/**
 * MesCommandesPage.jsx — Historique des commandes de l'utilisateur connecté.
 *
 * Avec la prop `ventes` (route /agriculteur/ventes), affiche à la place les
 * commandes passées sur les produits de l'agriculteur connecté.
 * Pour l'administrateur (menu Commandes), affiche toutes les commandes.
 */

import { useQuery } from '@tanstack/react-query';
import { useNavigate } from 'react-router-dom';
import { ShoppingCart, Eye } from 'lucide-react';

import Badge from '@/components/ui/Badge';
import Button from '@/components/ui/Button';
import Spinner from '@/components/ui/Spinner';
import { EmptyState, Pagination } from '@/components/ui/StatCard';
import { usePagination } from '@/hooks/useDebounce';
import { commandeApi } from '@/api/index';
import { useAuth } from '@/hooks/useAuth';
import { formatMonnaie, formatDateTime } from '@/utils/formatters';
import { BADGE_VARIANT_COMMANDE, LABELS_STATUT_COMMANDE } from '@/utils/constants';

function MesCommandesPage({ ventes = false }) {
  const navigate                           = useNavigate();
  const { page, setPage, paginationParams } = usePagination({ defaultSize: 10 });
  const { isAdmin }                        = useAuth();
  const toutes       = !ventes && isAdmin;
  const voirAcheteur = ventes || toutes;

  const { data, isLoading } = useQuery({
    queryKey: [ventes ? 'mes-ventes' : toutes ? 'toutes-commandes' : 'mes-commandes', paginationParams],
    queryFn:  () => (ventes ? commandeApi.getMesVentes
                    : toutes ? commandeApi.getToutes
                    : commandeApi.getMesCommandes)({
      ...paginationParams,
      sort: 'dateCommande,desc',
    }),
  });

  return (
    <div className="space-y-4">

      {isLoading ? (
        <div className="flex items-center justify-center h-48"><Spinner size="lg" /></div>
      ) : !data?.content?.length ? (
        ventes ? (
          <EmptyState
            icon={<ShoppingCart size={32} />}
            titre="Aucune vente"
            description="Les commandes passées sur vos produits apparaîtront ici."
            action={{ label: 'Publier une annonce', onClick: () => navigate('/agriculteur/produits/publier') }}
          />
        ) : toutes ? (
          <EmptyState
            icon={<ShoppingCart size={32} />}
            titre="Aucune commande"
            description="Aucune commande n'a encore été passée sur la marketplace."
          />
        ) : (
          <EmptyState
            icon={<ShoppingCart size={32} />}
            titre="Aucune commande"
            description="Parcourez le catalogue pour passer votre première commande."
            action={{ label: 'Voir le catalogue', onClick: () => navigate('/marketplace') }}
          />
        )
      ) : (
        <div className="card">
          <div className="table-container">
            <table className="table">
              <thead>
                <tr>
                  <th>Date</th>
                  {voirAcheteur && <th>Acheteur</th>}
                  <th>Montant</th>
                  <th>Statut</th>
                  <th>Adresse</th>
                  <th>Action</th>
                </tr>
              </thead>
              <tbody>
                {data.content.map((commande) => (
                  <tr key={commande.id}>
                    <td>{formatDateTime(commande.dateCommande)}</td>
                    {voirAcheteur && <td>{commande.acheteurNom}</td>}
                    <td className="font-semibold">{formatMonnaie(commande.montantTotal)}</td>
                    <td>
                      <Badge variant={BADGE_VARIANT_COMMANDE[commande.statut]}>
                        {LABELS_STATUT_COMMANDE[commande.statut]}
                      </Badge>
                    </td>
                    <td className="max-w-[180px] truncate text-gray-500 text-xs">
                      {commande.adresseLivraison}
                    </td>
                    <td>
                      <Button
                        variant="ghost" size="sm"
                        icon={<Eye size={14} />}
                        onClick={() => navigate(`/commandes/${commande.id}`)}
                      >
                        Détail
                      </Button>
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

export default MesCommandesPage;
