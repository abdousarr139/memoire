/**
 * PublierProduitPage.jsx — Formulaire publication annonce marketplace.
 */

import { useForm } from 'react-hook-form';
import { yupResolver } from '@hookform/resolvers/yup';
import * as yup from 'yup';
import { useMutation, useQueryClient } from '@tanstack/react-query';
import { useNavigate } from 'react-router-dom';
import toast from 'react-hot-toast';

import Input from '@/components/ui/Input';
import Button from '@/components/ui/Button';
import { produitApi } from '@/api/index';
import { CATEGORIES_PRODUITS } from '@/utils/constants';

const schema = yup.object({
  nom:                yup.string().required('Le nom est obligatoire'),
  categorie:          yup.string().required('La catégorie est obligatoire'),
  prixUnitaire:       yup.number().positive('Prix positif requis').required('Obligatoire'),
  unite:              yup.string().required('L\'unité est obligatoire'),
  quantiteDisponible: yup.number().positive('Quantité positive requise').required('Obligatoire'),
  description:        yup.string(),
});

export function PublierProduitPage() {
  const navigate    = useNavigate();
  const queryClient = useQueryClient();

  const { register, handleSubmit, formState: { errors } } = useForm({
    resolver: yupResolver(schema),
  });

  const mutation = useMutation({
    mutationFn: produitApi.publier,
    onSuccess: () => {
      queryClient.invalidateQueries({ queryKey: ['catalogue'] });
      toast.success('Annonce publiée avec succès !');
      navigate('/agriculteur/dashboard');
    },
    onError: (err) => {
      toast.error(err?.response?.data?.message || 'Erreur lors de la publication');
    },
  });

  return (
    <div className="max-w-lg mx-auto">
      <div className="card p-6">
        <h2 className="text-base font-semibold text-gray-900 mb-6">Publier une annonce</h2>
        <form onSubmit={handleSubmit((data) => mutation.mutate(data))} className="space-y-4">

          <Input label="Nom du produit" placeholder="Ex: Arachides coques fraîches"
            error={errors.nom?.message} required {...register('nom')} />

          <div>
            <label className="form-label">Catégorie <span className="text-red-500">*</span></label>
            <select className={`form-input ${errors.categorie ? 'form-input-error' : ''}`}
              {...register('categorie')}>
              <option value="">Sélectionner une catégorie</option>
              {CATEGORIES_PRODUITS.map(c => <option key={c} value={c}>{c}</option>)}
            </select>
            {errors.categorie && <p className="form-error-message">{errors.categorie.message}</p>}
          </div>

          <div className="grid grid-cols-2 gap-3">
            <Input label="Prix unitaire (FCFA)" type="number" min="1" step="1"
              placeholder="Ex: 450" error={errors.prixUnitaire?.message}
              required {...register('prixUnitaire', { valueAsNumber: true })} />
            <Input label="Unité" placeholder="kg, sac, litre..."
              error={errors.unite?.message} required {...register('unite')} />
          </div>

          <Input label="Quantité disponible" type="number" min="0.001" step="0.001"
            placeholder="Ex: 500" error={errors.quantiteDisponible?.message}
            required {...register('quantiteDisponible', { valueAsNumber: true })} />

          <div>
            <label className="form-label">Description</label>
            <textarea className="form-input resize-none" rows={4}
              placeholder="Décrivez votre produit (qualité, origine, mode de culture...)"
              {...register('description')} />
          </div>

          <div className="flex gap-3 pt-2">
            <Button type="submit" loading={mutation.isPending} className="flex-1">
              Publier l'annonce
            </Button>
            <Button variant="secondary" onClick={() => navigate('/agriculteur/dashboard')}>
              Annuler
            </Button>
          </div>
        </form>
      </div>
    </div>
  );
}

export default PublierProduitPage;
