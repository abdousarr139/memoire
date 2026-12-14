/**
 * AgriculteurDashboard.jsx — Tableau de bord de l'agriculteur.
 *
 * Montre :
 *   - Son statut de vérification (VERIFIE / EN_ATTENTE / REJETE)
 *   - Ses quotas de la saison en cours
 *   - Ses produits publiés sur la marketplace
 *   - Un rappel si son dossier n'est pas encore vérifié
 */

import { useState } from 'react';
import { useQuery } from '@tanstack/react-query';
import { useNavigate } from 'react-router-dom';
import { Package, ShoppingBag, CheckCircle, Clock, AlertCircle, Plus, ChevronDown, ChevronUp } from 'lucide-react';
import { StatCard, EmptyState } from '@/components/ui/StatCard';
import Badge from '@/components/ui/Badge';
import Button from '@/components/ui/Button';
import Spinner from '@/components/ui/Spinner';
import { agriculteurApi } from '@/api/agriculteurApi';
import { quotaApi, produitApi, distributionApi } from '@/api/index';
import { formatQuantite, formatMonnaie, formatDate } from '@/utils/formatters';
import {
  STATUT_VERIFICATION, BADGE_VARIANT_QUOTA, LABELS_STATUT_QUOTA,
  BADGE_VARIANT_PRODUIT, LABELS_STATUT_PRODUIT,
  SAISONS_DISPONIBLES,
} from '@/utils/constants';

function AgriculteurDashboard() {
  const navigate = useNavigate();

  // Profil de l'agriculteur connecté
  const { data: profil, isLoading, isError } = useQuery({
    queryKey: ['mon-profil-agriculteur'],
    queryFn:  agriculteurApi.getMonProfil,
    retry: false, // Ne pas réessayer si 403
  });

  // Quotas de la saison en cours (premier élément de la liste)
  const saisonCourante = SAISONS_DISPONIBLES[0];
  const { data: quotas } = useQuery({
    queryKey: ['mes-quotas', profil?.id],
    queryFn:  () => quotaApi.getByAgriculteur(profil.id, { size: 10 }),
    enabled:  !!profil?.id,
  });

  // Produits publiés
  const { data: produits } = useQuery({
    queryKey: ['mes-produits', profil?.id],
    queryFn:  () => produitApi.parAgriculteur(profil.id, { size: 5 }),
    enabled:  !!profil?.id,
  });

  if (isLoading) {
    return (
      <div className="flex items-center justify-center h-64">
        <Spinner size="lg" />
      </div>
    );
  }

  // Profil non trouvé (utilisateur sans profil agriculteur)
  if (isError || !profil) {
    return (
      <div className="max-w-md mx-auto mt-12">
        <div className="card p-8 text-center">
          <div className="w-14 h-14 rounded-2xl bg-amber-100 flex items-center justify-center mx-auto mb-4">
            <Clock size={28} className="text-amber-600" />
          </div>
          <h2 className="text-base font-semibold text-gray-900 mb-2">
            Profil agriculteur non créé
          </h2>
          <p className="text-sm text-gray-500 mb-5">
            Vous devez compléter votre profil agriculteur pour accéder au tableau de bord.
          </p>
          <Button onClick={() => navigate('/agriculteur/profil')}>
            Créer mon profil
          </Button>
        </div>
      </div>
    );
  }

  const estVerifie = profil?.statutVerification === STATUT_VERIFICATION.VERIFIE;
  const estEnAttente = profil?.statutVerification === STATUT_VERIFICATION.EN_ATTENTE;

  return (
    <div className="space-y-6">

      {/* ---- Alerte si dossier non vérifié ---- */}
      {!estVerifie && (
        <div className={`p-4 rounded-xl border flex items-start gap-3 ${
          estEnAttente
            ? 'bg-amber-50 border-amber-200 text-amber-800'
            : 'bg-red-50 border-red-200 text-red-800'
        }`}>
          {estEnAttente
            ? <Clock size={18} className="flex-shrink-0 mt-0.5" />
            : <AlertCircle size={18} className="flex-shrink-0 mt-0.5" />
          }
          <div>
            <p className="font-medium text-sm">
              {estEnAttente
                ? 'Dossier en cours de vérification'
                : 'Dossier rejeté — contactez l\'administration'
              }
            </p>
            <p className="text-xs mt-0.5 opacity-80">
              {estEnAttente
                ? 'Vous pourrez recevoir des quotas une fois votre dossier validé.'
                : 'Votre dossier a été rejeté. Contactez un administrateur pour plus d\'informations.'
              }
            </p>
          </div>
        </div>
      )}

      {/* ---- KPIs ---- */}
      <div className="grid grid-cols-1 sm:grid-cols-3 gap-4">
        <StatCard
          label="Superficie cultivée"
          value={`${profil?.superficieHa ?? '—'} ha`}
          icon={<Package size={20} />}
          color="green"
        />
        <StatCard
          label="Quotas actifs"
          value={quotas?.totalElements ?? '—'}
          icon={<Package size={20} />}
          color="amber"
          trend={saisonCourante}
        />
        <StatCard
          label="Produits en vente"
          value={produits?.totalElements ?? '—'}
          icon={<ShoppingBag size={20} />}
          color="blue"
        />
      </div>

      {/* ---- Quotas ---- */}
      <div className="card">
        <div className="card-header flex items-center justify-between">
          <h2 className="text-sm font-semibold text-gray-800">Mes quotas — {saisonCourante}</h2>
          <Button variant="ghost" size="sm" onClick={() => navigate('/agriculteur/profil')}>
            Voir mon profil
          </Button>
        </div>
        <div className="divide-y divide-gray-50">
          {!quotas?.content?.length ? (
            <div className="p-6">
              <EmptyState
                icon={<Package size={24} />}
                titre="Aucun quota attribué"
                description="Les quotas sont attribués par l'administration selon votre superficie."
              />
            </div>
          ) : (
            quotas.content.map((quota) => {
              // Pourcentage consommé
              const pct = quota.quantiteAllouee > 0
                ? Math.round((quota.quantiteRecue / quota.quantiteAllouee) * 100)
                : 0;

              return (
                <div key={quota.id} className="px-5 py-4">
                  <div className="flex items-center justify-between mb-2">
                    <div>
                      <p className="text-sm font-medium text-gray-900">{quota.intrant?.nom}</p>
                      <p className="text-xs text-gray-500">{quota.saison}</p>
                    </div>
                    <Badge variant={BADGE_VARIANT_QUOTA[quota.statut]}>
                      {LABELS_STATUT_QUOTA[quota.statut]}
                    </Badge>
                  </div>
                  {/* Barre de progression */}
                  <div className="flex items-center gap-3">
                    <div className="flex-1 bg-gray-100 rounded-full h-2">
                      <div
                        className="h-2 rounded-full bg-primary-500 transition-all"
                        style={{ width: `${Math.min(pct, 100)}%` }}
                      />
                    </div>
                    <span className="text-xs text-gray-500 w-20 text-right">
                      {formatQuantite(quota.quantiteRecue, quota.intrant?.unite)} / {formatQuantite(quota.quantiteAllouee, quota.intrant?.unite)}
                    </span>
                  </div>
                  {quota.quantiteRecue > 0 && (
                    <LivraisonsQuota quotaId={quota.id} unite={quota.intrant?.unite} />
                  )}
                </div>
              );
            })
          )}
        </div>
      </div>

      {/* ---- Mes produits ---- */}
      <div className="card">
        <div className="card-header flex items-center justify-between">
          <h2 className="text-sm font-semibold text-gray-800">Mes annonces marketplace</h2>
          <Button
            variant="primary"
            size="sm"
            icon={<Plus size={14} />}
            onClick={() => navigate('/agriculteur/produits/publier')}
          >
            Publier
          </Button>
        </div>
        <div className="divide-y divide-gray-50">
          {!produits?.content?.length ? (
            <div className="p-6">
              <EmptyState
                icon={<ShoppingBag size={24} />}
                titre="Aucune annonce publiée"
                description="Publiez vos produits pour les vendre directement aux acheteurs."
                action={{ label: 'Publier une annonce', onClick: () => navigate('/agriculteur/produits/publier') }}
              />
            </div>
          ) : (
            produits.content.map((produit) => (
              <div key={produit.id} className="flex items-center justify-between px-5 py-3">
                <div>
                  <p className="text-sm font-medium text-gray-900">{produit.nom}</p>
                  <p className="text-xs text-gray-500">
                    {formatMonnaie(produit.prixUnitaire)} / {produit.unite} ·{' '}
                    {formatQuantite(produit.quantiteDisponible, produit.unite)} disponible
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

/**
 * Livraisons reçues au titre d'un quota (chargées à la demande).
 * Le serveur vérifie que le quota appartient bien à l'agriculteur connecté.
 */
function LivraisonsQuota({ quotaId, unite }) {
  const [ouvert, setOuvert] = useState(false);
  const { data, isLoading } = useQuery({
    queryKey: ['livraisons-quota', quotaId],
    queryFn:  () => distributionApi.getByQuota(quotaId, { size: 20, sort: 'dateDistribution,desc' }),
    enabled:  ouvert,
  });

  return (
    <div className="mt-2">
      <button type="button" onClick={() => setOuvert(!ouvert)}
        className="flex items-center gap-1 text-xs font-medium text-primary-700 hover:text-primary-800">
        {ouvert ? <ChevronUp size={14} /> : <ChevronDown size={14} />}
        {ouvert ? 'Masquer les livraisons' : 'Voir les livraisons'}
      </button>
      {ouvert && (
        <div className="mt-2 rounded-lg bg-gray-50 divide-y divide-gray-100">
          {isLoading ? (
            <div className="p-3 flex justify-center"><Spinner size="sm" /></div>
          ) : !data?.content?.length ? (
            <p className="p-3 text-xs text-gray-500">Aucune livraison enregistrée.</p>
          ) : (
            data.content.map((l) => (
              <div key={l.id} className="flex items-center justify-between px-3 py-2 text-xs">
                <div>
                  <p className="font-medium text-gray-800">{formatDate(l.dateDistribution)} · {l.distributeurNom}</p>
                  <p className="text-gray-500">Bon n° {l.reference || '—'}</p>
                </div>
                <span className="font-semibold text-gray-900">{formatQuantite(l.quantiteDistribuee, unite)}</span>
              </div>
            ))
          )}
        </div>
      )}
    </div>
  );
}

export default AgriculteurDashboard;
