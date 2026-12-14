/**
 * MonProfilPage.jsx — Page de profil de l'agriculteur connecté.
 *
 * Trois états gérés :
 *   1. Chargement       → spinner
 *   2. Profil inexistant (404) → formulaire de CRÉATION (POST /api/agriculteurs)
 *   3. Profil existant  → infos + formulaire de MODIFICATION (PUT /api/agriculteurs/{id})
 *
 * Le NIN n'est demandé qu'à la création, puis n'est plus modifiable.
 */

import { useForm } from 'react-hook-form';
import { yupResolver } from '@hookform/resolvers/yup';
import * as yup from 'yup';
import { useQuery, useMutation, useQueryClient } from '@tanstack/react-query';
import { MapPin, Phone, Mail, CheckCircle, Clock, AlertCircle, Sprout } from 'lucide-react';
import toast from 'react-hot-toast';

import Input from '@/components/ui/Input';
import Button from '@/components/ui/Button';
import Badge from '@/components/ui/Badge';
import Spinner from '@/components/ui/Spinner';
import useAuth from '@/hooks/useAuth';
import { agriculteurApi } from '@/api/agriculteurApi';
import { formatDate } from '@/utils/formatters';
import {
  STATUT_VERIFICATION,
  BADGE_VARIANT_VERIFICATION, LABELS_STATUT_VERIFICATION,
} from '@/utils/constants';

// ---- Schéma de modification (NIN déjà fixé) ----
const schemaModification = yup.object({
  superficieHa: yup
    .number()
    .typeError('Superficie invalide')
    .positive('La superficie doit être positive')
    .required('Obligatoire'),
  typeCulture: yup.string(),
});

// ---- Schéma de création (NIN requis) ----
const schemaCreation = yup.object({
  nin: yup
    .string()
    .trim()
    .min(10, 'NIN invalide (10 à 20 caractères)')
    .max(20, 'NIN invalide (10 à 20 caractères)')
    .required('Le NIN est obligatoire'),
  superficieHa: yup
    .number()
    .typeError('Superficie invalide')
    .positive('La superficie doit être positive')
    .min(0.1, 'Minimum 0.1 ha')
    .required('Obligatoire'),
  typeCulture: yup.string(),
});

function MonProfilPage() {
  const { user }    = useAuth();
  const queryClient = useQueryClient();

  // Charger le profil agriculteur (retry:false → ne pas spammer en cas de 404)
  const { data: profil, isLoading, isError, error } = useQuery({
    queryKey: ['mon-profil-agriculteur'],
    queryFn:  agriculteurApi.getMonProfil,
    retry:    false,
  });

  // 404 = l'utilisateur est agriculteur mais n'a pas encore créé son profil
  const profilInexistant = isError && error?.response?.status === 404;

  if (isLoading) {
    return (
      <div className="flex items-center justify-center h-64">
        <Spinner size="lg" />
      </div>
    );
  }

  // ---- État 2 : profil pas encore créé → formulaire de création ----
  if (profilInexistant) {
    return <CreationProfil user={user} queryClient={queryClient} />;
  }

  // ---- Erreur autre que 404 (réseau, 500...) ----
  if (isError || !profil) {
    return (
      <div className="max-w-md mx-auto mt-12 card p-8 text-center">
        <div className="w-14 h-14 rounded-2xl bg-red-100 flex items-center justify-center mx-auto mb-4">
          <AlertCircle size={28} className="text-red-600" />
        </div>
        <h2 className="text-base font-semibold text-gray-900 mb-2">
          Impossible de charger votre profil
        </h2>
        <p className="text-sm text-gray-500 mb-5">
          {error?.response?.data?.message || 'Une erreur est survenue. Réessayez plus tard.'}
        </p>
        <Button
          onClick={() => queryClient.invalidateQueries({ queryKey: ['mon-profil-agriculteur'] })}
        >
          Réessayer
        </Button>
      </div>
    );
  }

  // ---- État 3 : profil existant → modification ----
  return <ModificationProfil user={user} profil={profil} queryClient={queryClient} />;
}

// ============================================================
// Sous-composant : FORMULAIRE DE CRÉATION
// ============================================================

function CreationProfil({ user, queryClient }) {
  const { register, handleSubmit, formState: { errors, isSubmitting } } = useForm({
    resolver: yupResolver(schemaCreation),
    defaultValues: { nin: '', superficieHa: '', typeCulture: '' },
  });

  const creerMutation = useMutation({
    mutationFn: (data) => agriculteurApi.create({
      nin:          data.nin.trim(),
      superficieHa: data.superficieHa,
      typeCulture:  data.typeCulture || null,
    }),
    onSuccess: () => {
      queryClient.invalidateQueries({ queryKey: ['mon-profil-agriculteur'] });
      toast.success('Profil agriculteur créé avec succès !');
    },
    onError: (err) => {
      toast.error(err?.response?.data?.message || 'Erreur lors de la création du profil');
    },
  });

  return (
    <div className="max-w-2xl mx-auto space-y-5">
      <div className="p-5 rounded-xl border bg-primary-50 border-primary-200 flex items-start gap-3">
        <div className="w-10 h-10 rounded-xl bg-primary-100 flex items-center justify-center flex-shrink-0">
          <Sprout size={20} className="text-primary-600" />
        </div>
        <div>
          <p className="font-medium text-sm text-gray-900">Complétez votre profil agriculteur</p>
          <p className="text-xs mt-0.5 text-gray-500">
            Ces informations permettent à l'administration de vérifier votre dossier
            et de vous attribuer des quotas d'intrants.
          </p>
        </div>
      </div>

      <div className="card p-6">
        <h2 className="text-sm font-semibold text-gray-900 mb-4">Informations agricoles</h2>

        <form
          onSubmit={handleSubmit((data) => creerMutation.mutate(data))}
          className="space-y-4"
        >
          <Input
            label="Numéro d'Identification Nationale (NIN)"
            type="text"
            placeholder="Ex: 1234567890123"
            hint="Entre 10 et 20 caractères — non modifiable après création"
            error={errors.nin?.message}
            required
            {...register('nin')}
          />

          <Input
            label="Superficie cultivée (ha)"
            type="number"
            step="0.01"
            min="0.1"
            placeholder="Ex: 2.5"
            hint="Surface totale de vos terres cultivées"
            error={errors.superficieHa?.message}
            required
            {...register('superficieHa', { valueAsNumber: true })}
          />

          <div>
            <label className="form-label">Type(s) de culture</label>
            <input
              type="text"
              className="form-input"
              placeholder="Ex: Arachide, Mil, Sorgho"
              {...register('typeCulture')}
            />
            <p className="mt-1 text-xs text-gray-500">
              Séparez les cultures par des virgules
            </p>
          </div>

          <Button
            type="submit"
            loading={isSubmitting || creerMutation.isPending}
            className="w-full sm:w-auto"
          >
            Créer mon profil
          </Button>
        </form>
      </div>
    </div>
  );
}

// ============================================================
// Sous-composant : FORMULAIRE DE MODIFICATION
// ============================================================

function ModificationProfil({ user, profil, queryClient }) {
  const { register, handleSubmit, formState: { errors, isSubmitting } } = useForm({
    resolver: yupResolver(schemaModification),
    values: {
      superficieHa: profil?.superficieHa ?? '',
      typeCulture:  profil?.typeCulture  ?? '',
    },
  });

  const modifierMutation = useMutation({
    mutationFn: (data) => agriculteurApi.update(profil.id, {
      nin:          profil.nin,
      superficieHa: data.superficieHa,
      typeCulture:  data.typeCulture,
    }),
    onSuccess: () => {
      queryClient.invalidateQueries({ queryKey: ['mon-profil-agriculteur'] });
      toast.success('Profil mis à jour avec succès');
    },
    onError: (err) => {
      toast.error(err?.response?.data?.message || 'Erreur lors de la mise à jour');
    },
  });

  const statut = profil?.statutVerification;

  return (
    <div className="max-w-2xl mx-auto space-y-5">

      {/* ---- Carte statut vérification ---- */}
      <div className={`p-5 rounded-xl border flex items-start gap-3 ${
        statut === STATUT_VERIFICATION.VERIFIE
          ? 'bg-green-50 border-green-200'
          : statut === STATUT_VERIFICATION.REJETE
          ? 'bg-red-50 border-red-200'
          : 'bg-amber-50 border-amber-200'
      }`}>
        {statut === STATUT_VERIFICATION.VERIFIE
          ? <CheckCircle size={20} className="text-green-600 flex-shrink-0 mt-0.5" />
          : statut === STATUT_VERIFICATION.REJETE
          ? <AlertCircle size={20} className="text-red-600 flex-shrink-0 mt-0.5" />
          : <Clock size={20} className="text-amber-600 flex-shrink-0 mt-0.5" />
        }
        <div>
          <p className="font-medium text-sm">
            Statut du dossier :{' '}
            <Badge variant={BADGE_VARIANT_VERIFICATION[statut]}>
              {LABELS_STATUT_VERIFICATION[statut]}
            </Badge>
          </p>
          <p className="text-xs mt-1 opacity-75">
            {statut === STATUT_VERIFICATION.VERIFIE
              ? 'Votre dossier est validé. Vous pouvez recevoir des quotas d\'intrants.'
              : statut === STATUT_VERIFICATION.REJETE
              ? 'Votre dossier a été rejeté. Contactez l\'administration pour plus d\'informations.'
              : 'Votre dossier est en cours d\'examen par l\'administration.'
            }
          </p>
        </div>
      </div>

      {/* ---- Infos personnelles (lecture seule) ---- */}
      <div className="card p-6">
        <h2 className="text-sm font-semibold text-gray-900 mb-4">Informations personnelles</h2>

        <div className="grid grid-cols-1 sm:grid-cols-2 gap-4">
          <div className="p-3 rounded-xl bg-gray-50">
            <p className="text-xs text-gray-400 mb-1">Nom complet</p>
            <p className="text-sm font-medium text-gray-900">
              {user?.prenom} {user?.nom}
            </p>
          </div>

          <div className="p-3 rounded-xl bg-gray-50">
            <p className="text-xs text-gray-400 mb-1 flex items-center gap-1">
              <Mail size={11} /> Email
            </p>
            <p className="text-sm text-gray-900">{user?.email}</p>
          </div>

          <div className="p-3 rounded-xl bg-gray-50">
            <p className="text-xs text-gray-400 mb-1 flex items-center gap-1">
              <Phone size={11} /> Téléphone
            </p>
            <p className="text-sm text-gray-900">{user?.telephone}</p>
          </div>

          <div className="p-3 rounded-xl bg-gray-50">
            <p className="text-xs text-gray-400 mb-1 flex items-center gap-1">
              <MapPin size={11} /> Région
            </p>
            <p className="text-sm text-gray-900">{user?.region}</p>
          </div>

          <div className="p-3 rounded-xl bg-gray-50">
            <p className="text-xs text-gray-400 mb-1">NIN</p>
            <p className="text-sm font-mono text-gray-900">{profil?.nin}</p>
            <p className="text-xs text-gray-400 mt-1">Non modifiable après vérification</p>
          </div>

          <div className="p-3 rounded-xl bg-gray-50">
            <p className="text-xs text-gray-400 mb-1">Inscrit le</p>
            <p className="text-sm text-gray-900">{formatDate(profil?.createdAt)}</p>
          </div>
        </div>
      </div>

      {/* ---- Informations modifiables ---- */}
      <div className="card p-6">
        <h2 className="text-sm font-semibold text-gray-900 mb-4">Informations agricoles</h2>

        <form
          onSubmit={handleSubmit((data) => modifierMutation.mutate(data))}
          className="space-y-4"
        >
          <Input
            label="Superficie cultivée (ha)"
            type="number"
            step="0.01"
            min="0.1"
            placeholder="Ex: 2.5"
            hint="Surface totale de vos terres cultivées"
            error={errors.superficieHa?.message}
            required
            {...register('superficieHa', { valueAsNumber: true })}
          />

          <div>
            <label className="form-label">Type(s) de culture</label>
            <input
              type="text"
              className="form-input"
              placeholder="Ex: Arachide, Mil, Sorgho"
              {...register('typeCulture')}
            />
            <p className="mt-1 text-xs text-gray-500">
              Séparez les cultures par des virgules
            </p>
          </div>

          <Button
            type="submit"
            loading={isSubmitting || modifierMutation.isPending}
            className="w-full sm:w-auto"
          >
            Enregistrer les modifications
          </Button>
        </form>
      </div>

    </div>
  );
}

export default MonProfilPage;
