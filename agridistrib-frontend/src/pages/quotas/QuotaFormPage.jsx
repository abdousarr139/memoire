/**
 * QuotaFormPage.jsx — Formulaire d'attribution de quota (ADMIN).
 */

import { useForm } from 'react-hook-form';
import { yupResolver } from '@hookform/resolvers/yup';
import * as yup from 'yup';
import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query';
import { useNavigate } from 'react-router-dom';
import toast from 'react-hot-toast';

import Input from '@/components/ui/Input';
import Button from '@/components/ui/Button';
import { quotaApi, intrantApi } from '@/api/index';
import { agriculteurApi } from '@/api/agriculteurApi';
import { SAISONS_DISPONIBLES, STATUT_VERIFICATION } from '@/utils/constants';

const schema = yup.object({
  agriculteurId:    yup.string().required('Sélectionnez un agriculteur'),
  intrantId:        yup.string().required('Sélectionnez un intrant'),
  quantiteAllouee:  yup.number().positive('La quantité doit être positive').required('Obligatoire'),
  saison:           yup.string().required('Sélectionnez une saison'),
});

function QuotaFormPage() {
  const navigate     = useNavigate();
  const queryClient  = useQueryClient();

  const { register, handleSubmit, formState: { errors } } = useForm({
    resolver: yupResolver(schema),
    defaultValues: { saison: SAISONS_DISPONIBLES[0] },
  });

  // Listes pour les selects
  const { data: agriculteurs } = useQuery({
    queryKey: ['agriculteurs-verifies'],
    queryFn:  () => agriculteurApi.getAll({
      statut: STATUT_VERIFICATION.VERIFIE,
      size: 100,
      sort: 'utilisateur.nom,asc',
    }),
  });

  const { data: intrants } = useQuery({
    queryKey: ['intrants'],
    queryFn:  intrantApi.getAll,
  });

  const mutation = useMutation({
    mutationFn: quotaApi.attribuer,
    onSuccess: () => {
      queryClient.invalidateQueries({ queryKey: ['quotas'] });
      toast.success('Quota attribué avec succès');
      navigate('/admin/quotas');
    },
    onError: (err) => {
      toast.error(err?.response?.data?.message || 'Erreur lors de l\'attribution');
    },
  });

  return (
    <div className="max-w-lg mx-auto">
      <div className="card p-6">
        <h2 className="text-base font-semibold text-gray-900 mb-6">Attribuer un quota</h2>

        <form onSubmit={handleSubmit((data) => mutation.mutate(data))} className="space-y-4">

          {/* Agriculteur */}
          <div>
            <label className="form-label">Agriculteur <span className="text-red-500">*</span></label>
            <select className={`form-input ${errors.agriculteurId ? 'form-input-error' : ''}`}
              {...register('agriculteurId')}>
              <option value="">Sélectionner un agriculteur vérifié</option>
              {agriculteurs?.content?.map(a => (
                <option key={a.id} value={a.id}>
                  {a.utilisateur?.prenom} {a.utilisateur?.nom} — {a.utilisateur?.region} ({a.superficieHa} ha)
                </option>
              ))}
            </select>
            {errors.agriculteurId && <p className="form-error-message">{errors.agriculteurId.message}</p>}
          </div>

          {/* Intrant */}
          <div>
            <label className="form-label">Intrant <span className="text-red-500">*</span></label>
            <select className={`form-input ${errors.intrantId ? 'form-input-error' : ''}`}
              {...register('intrantId')}>
              <option value="">Sélectionner un intrant</option>
              {(Array.isArray(intrants) ? intrants : intrants?.content ?? []).map(i => (
                <option key={i.id} value={i.id}>
                  {i.nom} ({i.unite})
                </option>
              ))}
            </select>
            {errors.intrantId && <p className="form-error-message">{errors.intrantId.message}</p>}
          </div>

          {/* Quantité */}
          <Input
            label="Quantité allouée"
            type="number" step="0.001" min="0.001"
            placeholder="Ex: 250"
            error={errors.quantiteAllouee?.message}
            hint="Dans l'unité définie par l'intrant (kg, litre...)"
            required
            {...register('quantiteAllouee', { valueAsNumber: true })}
          />

          {/* Saison */}
          <div>
            <label className="form-label">Saison <span className="text-red-500">*</span></label>
            <select className="form-input" {...register('saison')}>
              {SAISONS_DISPONIBLES.map(s => (
                <option key={s} value={s}>{s}</option>
              ))}
            </select>
          </div>

          {/* Actions */}
          <div className="flex gap-3 pt-2">
            <Button type="submit" loading={mutation.isPending} className="flex-1">
              Attribuer le quota
            </Button>
            <Button variant="secondary" onClick={() => navigate('/admin/quotas')}>
              Annuler
            </Button>
          </div>
        </form>
      </div>
    </div>
  );
}

export default QuotaFormPage;
