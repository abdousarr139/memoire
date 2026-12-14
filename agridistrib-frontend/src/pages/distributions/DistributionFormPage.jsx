/**
 * DistributionFormPage.jsx — Formulaire d'enregistrement d'une livraison (DISTRIBUTEUR).
 *
 * FLUX :
 *   1. Le distributeur sélectionne le quota de l'agriculteur
 *   2. Il saisit la quantité livrée (max = quota restant affiché)
 *   3. Il entre la référence du bon papier et la date
 *   4. Soumission → POST /api/distributions
 *      → stock décrémenté + quota mis à jour en une transaction
 */

import { useState } from 'react';
import { useForm } from 'react-hook-form';
import { yupResolver } from '@hookform/resolvers/yup';
import * as yup from 'yup';
import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query';
import { useNavigate } from 'react-router-dom';
import { Info } from 'lucide-react';
import toast from 'react-hot-toast';

import Input from '@/components/ui/Input';
import Button from '@/components/ui/Button';
import Badge from '@/components/ui/Badge';
import { quotaApi, distributionApi } from '@/api/index';
import { formatQuantite, formatDate } from '@/utils/formatters';
import { SAISONS_DISPONIBLES, BADGE_VARIANT_QUOTA, LABELS_STATUT_QUOTA } from '@/utils/constants';

const schema = yup.object({
  quotaId:             yup.string().required('Sélectionnez un quota'),
  quantiteDistribuee:  yup.number()
    .positive('La quantité doit être positive')
    .required('Obligatoire'),
  dateDistribution:    yup.string().required('La date est obligatoire'),
  reference:           yup.string().max(50, 'Max 50 caractères'),
  observations:        yup.string(),
});

function DistributionFormPage() {
  const navigate    = useNavigate();
  const queryClient = useQueryClient();
  const [saisonSelectee, setSaisonSelectee] = useState(SAISONS_DISPONIBLES[0]);
  const [quotaSelectionne, setQuotaSelectionne] = useState(null);

  const { register, handleSubmit, formState: { errors }, setValue, watch } =
    useForm({ resolver: yupResolver(schema) });

  const quotaIdValue = watch('quotaId');

  // Liste des quotas actifs de la saison (ATTRIBUE ou EN_COURS)
  const { data: quotas } = useQuery({
    queryKey: ['quotas-actifs', saisonSelectee],
    queryFn:  () => quotaApi.getBySaison(saisonSelectee, { size: 100 }),
  });

  // Quand un quota est sélectionné, on affiche ses infos
  function handleQuotaChange(e) {
    const id = e.target.value;
    setValue('quotaId', id);
    const quota = quotas?.content?.find(q => q.id === id);
    setQuotaSelectionne(quota || null);
  }

  const mutation = useMutation({
    mutationFn: distributionApi.enregistrer,
    onSuccess: () => {
      queryClient.invalidateQueries({ queryKey: ['quotas'] });
      queryClient.invalidateQueries({ queryKey: ['mes-stocks'] });
      queryClient.invalidateQueries({ queryKey: ['mes-distributions-recentes'] });
      toast.success('Livraison enregistrée avec succès');
      navigate('/distributeur/distributions');
    },
    onError: (err) => {
      toast.error(err?.response?.data?.message || 'Erreur lors de l\'enregistrement');
    },
  });

  return (
    <div className="max-w-lg mx-auto">
      <div className="card p-6">
        <h2 className="text-base font-semibold text-gray-900 mb-6">Enregistrer une livraison</h2>

        <form onSubmit={handleSubmit((data) => mutation.mutate(data))} className="space-y-4">

          {/* Sélection saison */}
          <div>
            <label className="form-label">Saison</label>
            <select className="form-input"
              value={saisonSelectee}
              onChange={(e) => { setSaisonSelectee(e.target.value); setValue('quotaId', ''); setQuotaSelectionne(null); }}>
              {SAISONS_DISPONIBLES.map(s => (
                <option key={s} value={s}>{s}</option>
              ))}
            </select>
          </div>

          {/* Sélection quota */}
          <div>
            <label className="form-label">Quota de l'agriculteur <span className="text-red-500">*</span></label>
            <select
              className={`form-input ${errors.quotaId ? 'form-input-error' : ''}`}
              value={quotaIdValue || ''}
              onChange={handleQuotaChange}
            >
              <option value="">Sélectionner un quota actif</option>
              {quotas?.content
                ?.filter(q => ['ATTRIBUE', 'EN_COURS'].includes(q.statut))
                .map(q => (
                  <option key={q.id} value={q.id}>
                    {q.agriculteurNom} — {q.intrant?.nom} (reste: {formatQuantite(q.quantiteAllouee - q.quantiteRecue, q.intrant?.unite)})
                  </option>
                ))}
            </select>
            {errors.quotaId && <p className="form-error-message">{errors.quotaId.message}</p>}
          </div>

          {/* Infos du quota sélectionné */}
          {quotaSelectionne && (
            <div className="p-4 rounded-xl bg-primary-50 border border-primary-100 flex items-start gap-3">
              <Info size={16} className="text-primary-600 flex-shrink-0 mt-0.5" />
              <div className="text-sm space-y-1">
                <p className="font-medium text-primary-900">{quotaSelectionne.intrant?.nom}</p>
                <p className="text-primary-700">
                  Quota : {formatQuantite(quotaSelectionne.quantiteAllouee, quotaSelectionne.intrant?.unite)} ·
                  Reçu : {formatQuantite(quotaSelectionne.quantiteRecue, quotaSelectionne.intrant?.unite)} ·
                  <strong> Reste : {formatQuantite(quotaSelectionne.quantiteAllouee - quotaSelectionne.quantiteRecue, quotaSelectionne.intrant?.unite)}</strong>
                </p>
                <Badge variant={BADGE_VARIANT_QUOTA[quotaSelectionne.statut]}>
                  {LABELS_STATUT_QUOTA[quotaSelectionne.statut]}
                </Badge>
              </div>
            </div>
          )}

          {/* Quantité */}
          <Input
            label="Quantité livrée"
            type="number" step="0.001" min="0.001"
            placeholder="Ex: 100"
            hint={quotaSelectionne
              ? `Max : ${formatQuantite(quotaSelectionne.quantiteAllouee - quotaSelectionne.quantiteRecue, quotaSelectionne.intrant?.unite)}`
              : undefined}
            error={errors.quantiteDistribuee?.message}
            required
            {...register('quantiteDistribuee', { valueAsNumber: true })}
          />

          {/* Date de distribution */}
          <Input
            label="Date de la livraison"
            type="datetime-local"
            defaultValue={new Date().toISOString().slice(0, 16)}
            error={errors.dateDistribution?.message}
            required
            {...register('dateDistribution')}
          />

          {/* Référence bon papier */}
          <Input
            label="Référence bon de livraison"
            placeholder="Ex: BL-2025-THI-0042"
            hint="Numéro du bon de livraison papier (optionnel)"
            error={errors.reference?.message}
            {...register('reference')}
          />

          {/* Observations */}
          <div>
            <label className="form-label">Observations</label>
            <textarea
              className="form-input resize-none"
              rows={3}
              placeholder="Notes libres sur la livraison..."
              {...register('observations')}
            />
          </div>

          {/* Actions */}
          <div className="flex gap-3 pt-2">
            <Button type="submit" loading={mutation.isPending} className="flex-1">
              Enregistrer la livraison
            </Button>
            <Button variant="secondary" onClick={() => navigate('/distributeur/dashboard')}>
              Annuler
            </Button>
          </div>
        </form>
      </div>
    </div>
  );
}

export default DistributionFormPage;
