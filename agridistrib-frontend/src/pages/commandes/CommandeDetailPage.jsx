/**
 * CommandeDetailPage.jsx — Détail d'une commande.
 *
 *   Acheteur              → paiement, annulation
 *   Vendeur (agriculteur) → faire avancer la commande, annulation,
 *                           confirmer la réception d'un paiement en espèces
 *   Admin                 → idem vendeur, sur toutes les commandes
 *
 * Les droits réels sont vérifiés côté serveur (CommandeService) :
 * ici on n'affiche que les boutons pertinents.
 */

import { useState } from 'react';
import { useParams, useNavigate } from 'react-router-dom';
import { useQuery, useMutation, useQueryClient } from '@tanstack/react-query';
import { ArrowLeft, CreditCard, CheckCircle, XCircle, Banknote } from 'lucide-react';
import toast from 'react-hot-toast';

import Badge from '@/components/ui/Badge';
import Button from '@/components/ui/Button';
import Spinner from '@/components/ui/Spinner';
import useAuth from '@/hooks/useAuth';
import { commandeApi, paiementApi } from '@/api/index';
import { formatMonnaie, formatQuantite, formatDateTime } from '@/utils/formatters';
import {
  BADGE_VARIANT_COMMANDE, LABELS_STATUT_COMMANDE,
  BADGE_VARIANT_PAIEMENT, LABELS_STATUT_PAIEMENT,
  METHODE_PAIEMENT, LABELS_METHODE_PAIEMENT,
} from '@/utils/constants';

/** Étape suivante du cycle de vie, côté vendeur (miroir de CommandeService.TRANSITIONS). */
const ETAPE_SUIVANTE = {
  EN_ATTENTE:   { statut: 'CONFIRMEE',    label: 'Confirmer la commande' },
  CONFIRMEE:    { statut: 'EN_LIVRAISON', label: 'Mettre en livraison' },
  EN_LIVRAISON: { statut: 'LIVREE',       label: 'Marquer comme livrée' },
};

const STATUTS_ANNULABLES = ['EN_ATTENTE', 'CONFIRMEE'];

function CommandeDetailPage() {
  const { id }      = useParams();
  const navigate    = useNavigate();
  const queryClient = useQueryClient();
  const { user, isAdmin, isAgriculteur } = useAuth();

  const [methode, setMethode]       = useState(METHODE_PAIEMENT.WAVE);
  const [reference, setReference]   = useState('');
  const [etapePaiement, setEtape]   = useState('choix'); // 'choix' | 'confirmation'
  const [changerMoyen, setChangerMoyen] = useState(false);

  const { data: commande, isLoading } = useQuery({
    queryKey: ['commande', id],
    queryFn:  () => commandeApi.getById(id),
  });

  const { data: paiement } = useQuery({
    queryKey: ['paiement', id],
    queryFn:  () => paiementApi.getByCommande(id),
    enabled:  !!commande,
    retry:    false,
  });

  // Initier paiement
  const initierMutation = useMutation({
    mutationFn: () => paiementApi.initier(id, methode),
    onSuccess: () => {
      queryClient.invalidateQueries({ queryKey: ['paiement', id] });
      setChangerMoyen(false);
      if (methode === METHODE_PAIEMENT.ESPECES) {
        // Espèces : pas de référence à saisir, le vendeur confirmera à la réception de l'argent
        toast.success('Paiement en espèces enregistré : vous réglerez le vendeur à la livraison.');
      } else {
        setEtape('confirmation');
        toast.success(`Paiement ${LABELS_METHODE_PAIEMENT[methode]} initié`);
      }
    },
    onError: (err) => toast.error(err?.response?.data?.message || 'Erreur'),
  });

  // Confirmer paiement
  const confirmerMutation = useMutation({
    mutationFn: (paiementId) => paiementApi.confirmer(paiementId, reference),
    onSuccess: () => {
      queryClient.invalidateQueries({ queryKey: ['commande', id] });
      queryClient.invalidateQueries({ queryKey: ['paiement', id] });
      toast.success('Paiement confirmé ! Votre commande est validée.');
      setEtape('choix');
    },
    onError: (err) => toast.error(err?.response?.data?.message || 'Référence invalide'),
  });

  // Confirmer la réception d'un paiement en espèces (vendeur / admin)
  const receptionEspecesMutation = useMutation({
    mutationFn: (paiementId) => paiementApi.confirmer(paiementId, ''),
    onSuccess: () => {
      queryClient.invalidateQueries({ queryKey: ['commande', id] });
      queryClient.invalidateQueries({ queryKey: ['paiement', id] });
      queryClient.invalidateQueries({ queryKey: ['mes-ventes'] });
      toast.success('Réception du paiement en espèces confirmée');
    },
    onError: (err) => toast.error(err?.response?.data?.message || 'Erreur'),
  });

  const rafraichir = () => {
    queryClient.invalidateQueries({ queryKey: ['commande', id] });
    queryClient.invalidateQueries({ queryKey: ['mes-commandes'] });
    queryClient.invalidateQueries({ queryKey: ['mes-ventes'] });
  };

  // Faire avancer la commande (vendeur / admin)
  const statutMutation = useMutation({
    mutationFn: (statut) => commandeApi.changerStatut(id, statut),
    onSuccess: (maj) => {
      rafraichir();
      toast.success(`Commande : ${LABELS_STATUT_COMMANDE[maj.statut]}`);
    },
    onError: (err) => toast.error(err?.response?.data?.message || 'Erreur'),
  });

  // Annuler (acheteur, vendeur ou admin) — le stock est remis en vente côté serveur
  const annulerMutation = useMutation({
    mutationFn: () => commandeApi.annuler(id),
    onSuccess: () => {
      rafraichir();
      toast.success('Commande annulée');
    },
    onError: (err) => toast.error(err?.response?.data?.message || 'Erreur'),
  });

  if (isLoading) {
    return <div className="flex items-center justify-center h-64"><Spinner size="lg" /></div>;
  }

  if (!commande) {
    return <div className="text-center py-16 text-gray-500">Commande introuvable.</div>;
  }

  const estAcheteur  = user?.id === commande.acheteurId;
  // Si le serveur nous a laissé voir la commande sans qu'on en soit l'acheteur,
  // c'est qu'on en est vendeur (ou admin).
  const peutGerer    = !estAcheteur && (isAgriculteur || isAdmin);
  const etapeSuivante = peutGerer ? ETAPE_SUIVANTE[commande.statut] : null;
  const peutAnnuler  = STATUTS_ANNULABLES.includes(commande.statut);
  const retourVentes = !estAcheteur && isAgriculteur;
  const especesEnAttente = paiement?.methode === METHODE_PAIEMENT.ESPECES
    && paiement?.statut === 'EN_ATTENTE'
    && commande.statut !== 'ANNULEE';

  return (
    <div className="max-w-2xl mx-auto space-y-5">

      {/* Retour */}
      <button onClick={() => navigate(retourVentes ? '/agriculteur/ventes' : '/commandes')}
        className="flex items-center gap-2 text-sm text-gray-500 hover:text-gray-900 transition-colors">
        <ArrowLeft size={16} /> {retourVentes ? 'Mes ventes' : isAdmin ? 'Commandes' : 'Mes commandes'}
      </button>

      {/* ---- Récapitulatif commande ---- */}
      <div className="card p-6">
        <div className="flex items-start justify-between mb-4">
          <div>
            <p className="text-xs text-gray-400 mb-1">{formatDateTime(commande.dateCommande)}</p>
            <h2 className="text-base font-semibold text-gray-900">Commande</h2>
          </div>
          <Badge variant={BADGE_VARIANT_COMMANDE[commande.statut]}>
            {LABELS_STATUT_COMMANDE[commande.statut]}
          </Badge>
        </div>

        {/* Lignes */}
        <div className="divide-y divide-gray-50 mb-4">
          {commande.lignes?.map((ligne) => (
            <div key={ligne.id} className="flex justify-between items-center py-3">
              <div>
                <p className="text-sm font-medium text-gray-900">{ligne.produitNom}</p>
                <p className="text-xs text-gray-500">
                  {formatQuantite(ligne.quantite, ligne.unite)} × {formatMonnaie(ligne.prixUnitaire)}
                </p>
              </div>
              <p className="font-semibold text-gray-900">{formatMonnaie(ligne.sousTotal)}</p>
            </div>
          ))}
        </div>

        {/* Total */}
        <div className="pt-3 border-t border-gray-200 flex justify-between items-center">
          <span className="font-medium text-gray-700">Total</span>
          <span className="text-xl font-bold text-gray-900">{formatMonnaie(commande.montantTotal)}</span>
        </div>

        {/* Adresse */}
        <p className="text-xs text-gray-500 mt-3">📍 {commande.adresseLivraison}</p>
        {!estAcheteur && (
          <p className="text-xs text-gray-500 mt-1">Acheteur : {commande.acheteurNom}</p>
        )}
      </div>

      {/* ---- Actions sur la commande ---- */}
      {(etapeSuivante || peutAnnuler) && (
        <div className="card p-5 flex flex-wrap gap-3">
          {etapeSuivante && (
            <Button icon={<CheckCircle size={15} />}
              loading={statutMutation.isPending}
              onClick={() => statutMutation.mutate(etapeSuivante.statut)}>
              {etapeSuivante.label}
            </Button>
          )}
          {peutAnnuler && (
            <Button variant="danger" icon={<XCircle size={15} />}
              loading={annulerMutation.isPending}
              onClick={() => {
                if (window.confirm('Annuler cette commande ? Les quantités seront remises en vente.')) {
                  annulerMutation.mutate();
                }
              }}>
              Annuler la commande
            </Button>
          )}
        </div>
      )}

      {/* ---- Section paiement (acheteur uniquement) ---- */}
      {/* ---- Paiement en espèces en attente ---- */}
      {especesEnAttente && (
        <div className="card p-5 bg-amber-50 border-amber-200 space-y-3">
          <div className="flex items-start gap-3">
            <Banknote size={20} className="text-amber-600 flex-shrink-0 mt-0.5" />
            <div>
              <p className="font-medium text-amber-900">
                Paiement en espèces à la livraison · {formatMonnaie(paiement.montant ?? commande.montantTotal)}
              </p>
              <p className="text-sm text-amber-800">
                {peutGerer
                  ? "Confirmez la réception de l'argent lorsque l'acheteur vous a payé."
                  : "Vous réglerez le vendeur en espèces à la réception. C'est lui qui confirmera le paiement."}
              </p>
            </div>
          </div>
          {peutGerer && (
            <Button icon={<CheckCircle size={15} />}
              loading={receptionEspecesMutation.isPending}
              onClick={() => receptionEspecesMutation.mutate(paiement.id)}>
              Confirmer la réception du paiement
            </Button>
          )}
          {estAcheteur && commande.statut === 'EN_ATTENTE' && !changerMoyen && (
            <Button variant="secondary" onClick={() => setChangerMoyen(true)}>
              Choisir un autre moyen de paiement
            </Button>
          )}
        </div>
      )}

      {estAcheteur && commande.statut === 'EN_ATTENTE' && (!especesEnAttente || changerMoyen) && (
        <div className="card p-6">
          <h3 className="text-sm font-semibold text-gray-900 mb-4 flex items-center gap-2">
            <CreditCard size={16} />
            Paiement
          </h3>

          {etapePaiement === 'choix' ? (
            <div className="space-y-4">
              {/* Sélection méthode */}
              <div className="grid grid-cols-2 gap-2">
                {Object.entries(LABELS_METHODE_PAIEMENT).map(([val, label]) => (
                  <label
                    key={val}
                    className={`flex items-center gap-2 p-3 rounded-xl border-2 cursor-pointer transition-colors ${
                      methode === val
                        ? 'border-primary-600 bg-primary-50'
                        : 'border-gray-200 hover:border-primary-300'
                    }`}
                  >
                    <input type="radio" value={val} checked={methode === val}
                      onChange={() => setMethode(val)} className="sr-only" />
                    <span className="text-sm font-medium text-gray-800">{label}</span>
                  </label>
                ))}
              </div>
              <Button className="w-full" icon={<CreditCard size={15} />}
                loading={initierMutation.isPending}
                onClick={() => initierMutation.mutate()}>
                {methode === METHODE_PAIEMENT.ESPECES
                  ? `Payer ${formatMonnaie(commande.montantTotal)} en espèces à la livraison`
                  : `Payer ${formatMonnaie(commande.montantTotal)} avec ${LABELS_METHODE_PAIEMENT[methode]}`}
              </Button>
            </div>
          ) : (
            /* Étape confirmation référence */
            <div className="space-y-4">
              <div className="alert-info text-sm">
                Effectuez votre paiement sur {LABELS_METHODE_PAIEMENT[methode]}, puis saisissez
                la référence de transaction ci-dessous.
              </div>
              <input
                type="text"
                className="form-input"
                placeholder="Ex: WAVE-TXN-ABC123456"
                value={reference}
                onChange={(e) => setReference(e.target.value)}
              />
              <div className="flex gap-3">
                <Button className="flex-1" icon={<CheckCircle size={15} />}
                  loading={confirmerMutation.isPending}
                  disabled={!reference}
                  onClick={() => {
                    const paiementId = initierMutation.data?.id;
                    if (paiementId) confirmerMutation.mutate(paiementId);
                  }}>
                  Confirmer le paiement
                </Button>
                <Button variant="secondary" onClick={() => setEtape('choix')}>
                  Retour
                </Button>
              </div>
            </div>
          )}
        </div>
      )}

      {/* Paiement confirmé */}
      {paiement?.statut === 'REUSSI' && (
        <div className="card p-5 flex items-center gap-3 bg-green-50 border-green-200">
          <CheckCircle size={20} className="text-green-600 flex-shrink-0" />
          <div>
            <p className="font-medium text-green-900">Paiement confirmé</p>
            <p className="text-sm text-green-700">
              {paiement.referenceTransaction
                ? <>Réf: {paiement.referenceTransaction} · </>
                : null}
              {LABELS_METHODE_PAIEMENT[paiement.methode]}
              {paiement.methode === METHODE_PAIEMENT.ESPECES && ' · reçu par le vendeur'}
            </p>
          </div>
        </div>
      )}
    </div>
  );
}

export default CommandeDetailPage;
