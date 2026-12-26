/**
 * StockListPage.jsx — Stocks du distributeur avec alertes.
 *
 * Pour l'ADMIN : bouton "Approvisionner" qui ouvre un formulaire
 * (distributeur + intrant + quantité) appelant POST /api/stocks/approvisionner.
 */

import { useState } from 'react';
import { useQuery, useMutation, useQueryClient } from '@tanstack/react-query';
import { useForm } from 'react-hook-form';
import { yupResolver } from '@hookform/resolvers/yup';
import * as yup from 'yup';
import { AlertTriangle, PackagePlus, History } from 'lucide-react';
import toast from 'react-hot-toast';

import Spinner from '@/components/ui/Spinner';
import { EmptyState } from '@/components/ui/StatCard';
import Modal from '@/components/ui/Modal';
import Button from '@/components/ui/Button';
import Input from '@/components/ui/Input';
import { stockApi, distributeurApi, intrantApi } from '@/api/index';
import { formatQuantite, formatDate } from '@/utils/formatters';
import useAuth from '@/hooks/useAuth';

const schema = yup.object({
  distributeurId: yup.string().required('Sélectionnez un distributeur'),
  intrantId:       yup.string().required('Sélectionnez un intrant'),
  quantite:        yup.number().positive('La quantité doit être positive').required('Obligatoire'),
});

function StockListPage() {
  const { isAdmin } = useAuth();
  const queryClient = useQueryClient();
  const [modalOuvert, setModalOuvert] = useState(false);

  const { data: stocks, isLoading } = useQuery({
    queryKey: ['mes-stocks-detail'],
    queryFn:  () => stockApi.getMesStocks({ size: 50 }),
  });

  const { data: historique } = useQuery({
    queryKey: ['historique-approvisionnements', isAdmin],
    queryFn:  () => isAdmin
      ? stockApi.getApprovisionnements({ size: 20 })
      : stockApi.getMesApprovisionnements({ size: 20 }),
  });

  if (isLoading) {
    return <div className="flex items-center justify-center h-48"><Spinner size="lg" /></div>;
  }

  return (
    <div className="space-y-5">

      {/* En-tête + bouton approvisionnement (ADMIN uniquement) */}
      {isAdmin && (
        <div className="flex justify-end">
          <Button icon={<PackagePlus size={15} />} onClick={() => setModalOuvert(true)}>
            Approvisionner un distributeur
          </Button>
        </div>
      )}

      {/* Alertes critiques */}
      {stocks?.content?.some(s => s.quantiteDisponible <= s.quantiteInitiale * 0.1) && (
        <div className="alert-danger flex items-center gap-2">
          <AlertTriangle size={16} />
          <span>
            Attention : certains stocks sont en dessous de 10% de leur niveau initial.
            Contactez l'administration pour un réapprovisionnement.
          </span>
        </div>
      )}

      <div className="card">
        {!stocks?.content?.length ? (
          <EmptyState titre="Aucun stock" description="Vos stocks apparaîtront ici après approvisionnement." />
        ) : (
          <div className="table-container">
            <table className="table">
              <thead>
                <tr>
                  <th>Intrant</th>
                  <th>Type</th>
                  {isAdmin && <th>Distributeur</th>}
                  <th>Disponible</th>
                  <th>Initial</th>
                  <th>Niveau</th>
                  <th>Approvisionnement</th>
                </tr>
              </thead>
              <tbody>
                {stocks.content.map((stock) => {
                  const pct = stock.quantiteInitiale > 0
                    ? Math.round((stock.quantiteDisponible / stock.quantiteInitiale) * 100)
                    : 0;
                  const critique = pct <= 10;
                  const faible   = pct <= 25 && pct > 10;

                  return (
                    <tr key={stock.id}>
                      <td className="font-medium">{stock.intrant?.nom}</td>
                      <td>{stock.intrant?.type}</td>
                      {isAdmin && (
                        <td>{stock.distributeur?.codeAgence || '—'}</td>
                      )}
                      <td className={critique ? 'text-red-600 font-semibold' : 'text-gray-900'}>
                        {formatQuantite(stock.quantiteDisponible, stock.intrant?.unite)}
                      </td>
                      <td>{formatQuantite(stock.quantiteInitiale, stock.intrant?.unite)}</td>
                      <td>
                        <div className="flex items-center gap-2 min-w-[120px]">
                          <div className="flex-1 bg-gray-100 rounded-full h-2">
                            <div
                              className={`h-2 rounded-full ${
                                critique ? 'bg-red-500' : faible ? 'bg-amber-400' : 'bg-primary-500'
                              }`}
                              style={{ width: `${Math.min(pct, 100)}%` }}
                            />
                          </div>
                          <span className={`text-xs w-8 ${critique ? 'text-red-600' : 'text-gray-500'}`}>
                            {pct}%
                          </span>
                          {critique && <AlertTriangle size={13} className="text-red-500" />}
                        </div>
                      </td>
                      <td className="text-gray-500">{formatDate(stock.dateApprovisionnement)}</td>
                    </tr>
                  );
                })}
              </tbody>
            </table>
          </div>
        )}
      </div>

      {/* Historique des approvisionnements (une ligne par livraison de l'administration) */}
      <div className="card">
        <h3 className="font-semibold text-gray-900 flex items-center gap-2 mb-3">
          <History size={16} /> Historique des approvisionnements
        </h3>
        {!historique?.content?.length ? (
          <EmptyState titre="Aucun approvisionnement" description="Chaque approvisionnement effectué par l'administration apparaîtra ici." />
        ) : (
          <div className="table-container">
            <table className="table">
              <thead>
                <tr>
                  <th>Date</th>
                  <th>Intrant</th>
                  {isAdmin && <th>Distributeur</th>}
                  <th>Quantité ajoutée</th>
                  <th>Effectué par</th>
                </tr>
              </thead>
              <tbody>
                {historique.content.map((a) => (
                  <tr key={a.id}>
                    <td className="text-gray-500">{formatDate(a.dateApprovisionnement)}</td>
                    <td className="font-medium">{a.intrantNom}</td>
                    {isAdmin && <td>{a.distributeurNom || '—'}</td>}
                    <td className="text-primary-700 font-semibold">+ {formatQuantite(a.quantite, a.unite)}</td>
                    <td>{a.administrateurNom || '—'}</td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        )}
      </div>

      {isAdmin && (
        <ApprovisionnerModal
          isOpen={modalOuvert}
          onClose={() => setModalOuvert(false)}
          onSuccess={() => {
            queryClient.invalidateQueries({ queryKey: ['mes-stocks-detail'] });
            queryClient.invalidateQueries({ queryKey: ['historique-approvisionnements'] });
          }}
        />
      )}
    </div>
  );
}

/**
 * Formulaire d'approvisionnement d'un distributeur (ADMIN).
 * POST /api/stocks/approvisionner — ajoute la quantité au stock existant
 * du couple (distributeur, intrant), ou crée une nouvelle ligne de stock.
 */
function ApprovisionnerModal({ isOpen, onClose, onSuccess }) {
  const { register, handleSubmit, reset, formState: { errors } } = useForm({
    resolver: yupResolver(schema),
  });

  const { data: distributeurs } = useQuery({
    queryKey: ['distributeurs-tous'],
    queryFn:  () => distributeurApi.getAll({ size: 100 }),
    enabled:  isOpen,
  });

  const { data: intrants } = useQuery({
    queryKey: ['intrants'],
    queryFn:  intrantApi.getAll,
    enabled:  isOpen,
  });

  const mutation = useMutation({
    mutationFn: (data) =>
      stockApi.approvisionner(data.distributeurId, data.intrantId, data.quantite),
    onSuccess: () => {
      toast.success('Stock approvisionné avec succès');
      reset();
      onSuccess();
      onClose();
    },
    onError: (err) => {
      toast.error(err?.response?.data?.message || 'Erreur lors de l\'approvisionnement');
    },
  });

  return (
    <Modal isOpen={isOpen} onClose={onClose} titre="Approvisionner un distributeur">
      <form onSubmit={handleSubmit((data) => mutation.mutate(data))} className="space-y-4">

        {/* Distributeur */}
        <div>
          <label className="form-label">Distributeur <span className="text-red-500">*</span></label>
          <select className={`form-input ${errors.distributeurId ? 'form-input-error' : ''}`}
            {...register('distributeurId')}>
            <option value="">Sélectionner un distributeur</option>
            {distributeurs?.content?.map(d => (
              <option key={d.id} value={d.id}>
                {d.codeAgence} — {d.utilisateur?.prenom} {d.utilisateur?.nom} ({d.utilisateur?.region})
              </option>
            ))}
          </select>
          {errors.distributeurId && <p className="form-error-message">{errors.distributeurId.message}</p>}
        </div>

        {/* Intrant */}
        <div>
          <label className="form-label">Intrant <span className="text-red-500">*</span></label>
          <select className={`form-input ${errors.intrantId ? 'form-input-error' : ''}`}
            {...register('intrantId')}>
            <option value="">Sélectionner un intrant</option>
            {(Array.isArray(intrants) ? intrants : intrants?.content ?? []).map(i => (
              <option key={i.id} value={i.id}>{i.nom} ({i.unite})</option>
            ))}
          </select>
          {errors.intrantId && <p className="form-error-message">{errors.intrantId.message}</p>}
        </div>

        {/* Quantité */}
        <Input
          label="Quantité à ajouter"
          type="number" step="0.001" min="0.001"
          placeholder="Ex: 500"
          error={errors.quantite?.message}
          hint="S'ajoute à la quantité déjà en stock pour cet intrant"
          required
          {...register('quantite', { valueAsNumber: true })}
        />

        <div className="flex gap-3 pt-2">
          <Button type="submit" loading={mutation.isPending} className="flex-1">
            Approvisionner
          </Button>
          <Button type="button" variant="secondary" onClick={onClose}>
            Annuler
          </Button>
        </div>
      </form>
    </Modal>
  );
}

export default StockListPage;
