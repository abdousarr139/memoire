/**
 * AgriculteurDetailPage.jsx — Fiche complète d'un agriculteur.
 *
 * Affiche :
 *   - Infos personnelles (nom, région, NIN, superficie)
 *   - Statut de vérification avec boutons d'action (ADMIN)
 *   - Historique des quotas attribués
 *   - Produits publiés sur la marketplace
 */

import { useParams, useNavigate } from 'react-router-dom';
import { useQuery, useMutation, useQueryClient } from '@tanstack/react-query';
import { UserCheck, UserX, ArrowLeft, MapPin, Hash, Crop } from 'lucide-react';
import toast from 'react-hot-toast';

import Badge from '@/components/ui/Badge';
import Button from '@/components/ui/Button';
import Spinner from '@/components/ui/Spinner';
import { EmptyState } from '@/components/ui/StatCard';
import useAuth from '@/hooks/useAuth';
import { agriculteurApi } from '@/api/agriculteurApi';
import { quotaApi, produitApi } from '@/api/index';
import {
  formatNomComplet, formatDate, formatQuantite, formatMonnaie,
} from '@/utils/formatters';
import {
  STATUT_VERIFICATION,
  BADGE_VARIANT_VERIFICATION, LABELS_STATUT_VERIFICATION,
  BADGE_VARIANT_QUOTA, LABELS_STATUT_QUOTA,
  BADGE_VARIANT_PRODUIT, LABELS_STATUT_PRODUIT,
  SAISONS_DISPONIBLES,
} from '@/utils/constants';

function AgriculteurDetailPage() {
  const { id }      = useParams();
  const navigate    = useNavigate();
  const { isAdmin } = useAuth();
  const queryClient = useQueryClient();

  // Charger le profil agriculteur
  const { data: agri, isLoading } = useQuery({
    queryKey: ['agriculteur', id],
    queryFn:  () => agriculteurApi.getById(id),
  });

  // Quotas de cet agriculteur
  const { data: quotas } = useQuery({
    queryKey: ['quotas-agriculteur', id],
    queryFn:  () => quotaApi.getByAgriculteur(id, { size: 20, sort: 'id,desc' }),
    enabled:  !!id,
  });

  // Produits publiés
  const { data: produits } = useQuery({
    queryKey: ['produits-agriculteur', id],
    queryFn:  () => produitApi.parAgriculteur(id, { size: 10 }),
    enabled:  !!id,
  });

  // Mutation : changer statut de vérification
  const verifierMutation = useMutation({
    mutationFn: ({ nouveauStatut }) => agriculteurApi.verifier(id, nouveauStatut),
    onSuccess: (_, { nouveauStatut }) => {
      queryClient.invalidateQueries({ queryKey: ['agriculteur', id] });
      queryClient.invalidateQueries({ queryKey: ['agriculteurs'] });
      toast.success(
        nouveauStatut === STATUT_VERIFICATION.VERIFIE
          ? 'Dossier vérifié ✓'
          : 'Dossier rejeté'
      );
    },
    onError: () => toast.error('Impossible de modifier le statut'),
  });

  if (isLoading) {
    return (
      <div className="flex items-center justify-center h-64">
        <Spinner size="lg" />
      </div>
    );
  }

  if (!agri) {
    return (
      <div className="text-center py-16">
        <p className="text-gray-500">Agriculteur introuvable.</p>
        <Button variant="secondary" className="mt-4"
          onClick={() => navigate('/admin/agriculteurs')}>
          Retour à la liste
        </Button>
      </div>
    );
  }

  const u = agri.utilisateur;

  return (
    <div className="space-y-5 max-w-4xl mx-auto">

      {/* Retour */}
      <button
        onClick={() => navigate('/admin/agriculteurs')}
        className="flex items-center gap-2 text-sm text-gray-500 hover:text-gray-900 transition-colors"
      >
        <ArrowLeft size={16} />
        Retour à la liste
      </button>

      {/* ---- En-tête profil ---- */}
      <div className="card p-6">
        <div className="flex items-start justify-between gap-4">

          {/* Avatar + infos */}
          <div className="flex items-center gap-4">
            <div className="w-14 h-14 rounded-2xl bg-primary-100 flex items-center justify-center flex-shrink-0">
              <span className="text-xl font-bold text-primary-700">
                {u?.prenom?.charAt(0)}{u?.nom?.charAt(0)}
              </span>
            </div>
            <div>
              <h2 className="text-lg font-semibold text-gray-900">
                {formatNomComplet(u?.nom, u?.prenom)}
              </h2>
              <div className="flex flex-wrap items-center gap-x-3 gap-y-1 mt-1">
                <span className="flex items-center gap-1 text-sm text-gray-500">
                  <MapPin size={13} /> {u?.region}
                </span>
                <span className="text-gray-300">·</span>
                <span className="text-sm text-gray-500">{u?.telephone}</span>
                <span className="text-gray-300">·</span>
                <span className="text-sm text-gray-500">{u?.email}</span>
              </div>
              <div className="mt-2">
                <Badge variant={BADGE_VARIANT_VERIFICATION[agri.statutVerification]}>
                  {LABELS_STATUT_VERIFICATION[agri.statutVerification]}
                </Badge>
              </div>
            </div>
          </div>

          {/* Actions ADMIN */}
          {isAdmin && (
            <div className="flex gap-2 flex-shrink-0">
              {agri.statutVerification !== STATUT_VERIFICATION.VERIFIE && (
                <Button
                  variant="primary"
                  size="sm"
                  icon={<UserCheck size={14} />}
                  loading={verifierMutation.isPending}
                  onClick={() => verifierMutation.mutate({
                    nouveauStatut: STATUT_VERIFICATION.VERIFIE,
                  })}
                >
                  Vérifier
                </Button>
              )}
              {agri.statutVerification !== STATUT_VERIFICATION.REJETE && (
                <Button
                  variant="danger"
                  size="sm"
                  icon={<UserX size={14} />}
                  loading={verifierMutation.isPending}
                  onClick={() => verifierMutation.mutate({
                    nouveauStatut: STATUT_VERIFICATION.REJETE,
                  })}
                >
                  Rejeter
                </Button>
              )}
            </div>
          )}
        </div>

        {/* Méta-données agriculteur */}
        <div className="grid grid-cols-2 sm:grid-cols-3 gap-4 mt-5 pt-5 border-t border-gray-100">
          <div>
            <p className="text-xs text-gray-400 uppercase tracking-wider mb-1 flex items-center gap-1">
              <Hash size={11} /> NIN
            </p>
            <p className="text-sm font-mono text-gray-800">{agri.nin}</p>
          </div>
          <div>
            <p className="text-xs text-gray-400 uppercase tracking-wider mb-1 flex items-center gap-1">
              <Crop size={11} /> Superficie
            </p>
            <p className="text-sm text-gray-800">{agri.superficieHa} ha</p>
          </div>
          <div>
            <p className="text-xs text-gray-400 uppercase tracking-wider mb-1">Culture(s)</p>
            <p className="text-sm text-gray-800">{agri.typeCulture || '—'}</p>
          </div>
          <div>
            <p className="text-xs text-gray-400 uppercase tracking-wider mb-1">Inscrit le</p>
            <p className="text-sm text-gray-800">{formatDate(agri.createdAt)}</p>
          </div>
        </div>
      </div>

      {/* ---- Quotas ---- */}
      <div className="card">
        <div className="card-header">
          <h3 className="text-sm font-semibold text-gray-800">Historique des quotas</h3>
        </div>
        <div className="divide-y divide-gray-50">
          {!quotas?.content?.length ? (
            <div className="p-6">
              <EmptyState titre="Aucun quota attribué" />
            </div>
          ) : (
            quotas.content.map((quota) => {
              const pct = quota.quantiteAllouee > 0
                ? Math.round((quota.quantiteRecue / quota.quantiteAllouee) * 100)
                : 0;

              return (
                <div key={quota.id} className="px-5 py-4">
                  <div className="flex items-center justify-between mb-2">
                    <div>
                      <p className="text-sm font-medium text-gray-900">
                        {quota.intrant?.nom}
                      </p>
                      <p className="text-xs text-gray-500">{quota.saison}</p>
                    </div>
                    <Badge variant={BADGE_VARIANT_QUOTA[quota.statut]}>
                      {LABELS_STATUT_QUOTA[quota.statut]}
                    </Badge>
                  </div>
                  <div className="flex items-center gap-3">
                    <div className="flex-1 bg-gray-100 rounded-full h-1.5">
                      <div
                        className="h-1.5 rounded-full bg-primary-500 transition-all"
                        style={{ width: `${Math.min(pct, 100)}%` }}
                      />
                    </div>
                    <span className="text-xs text-gray-500 w-28 text-right">
                      {formatQuantite(quota.quantiteRecue, quota.intrant?.unite)} /
                      {formatQuantite(quota.quantiteAllouee, quota.intrant?.unite)}
                    </span>
                  </div>
                </div>
              );
            })
          )}
        </div>
      </div>

      {/* ---- Produits marketplace ---- */}
      <div className="card">
        <div className="card-header">
          <h3 className="text-sm font-semibold text-gray-800">Produits sur la marketplace</h3>
        </div>
        <div className="divide-y divide-gray-50">
          {!produits?.content?.length ? (
            <div className="p-6">
              <EmptyState titre="Aucun produit publié" />
            </div>
          ) : (
            produits.content.map((produit) => (
              <div key={produit.id} className="flex items-center justify-between px-5 py-3">
                <div>
                  <p className="text-sm font-medium text-gray-900">{produit.nom}</p>
                  <p className="text-xs text-gray-500">
                    {produit.categorie} · {formatMonnaie(produit.prixUnitaire)} /
                    {produit.unite} · {formatQuantite(produit.quantiteDisponible, produit.unite)} dispo
                  </p>
                </div>
                <Badge variant={BADGE_VARIANT_PRODUIT[produit.statut]}>
                  {LABELS_STATUT_PRODUIT[produit.statut]}
                </Badge>
              </div>
            ))
          )}
        </div>
      </div>

    </div>
  );
}

export default AgriculteurDetailPage;
