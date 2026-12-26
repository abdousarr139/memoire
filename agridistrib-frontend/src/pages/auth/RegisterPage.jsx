/**
 * RegisterPage.jsx — Page d'inscription AgriDistrib.
 *
 * L'utilisateur choisit son rôle lors de l'inscription :
 *   AGRICULTEUR  → accès aux quotas + marketplace vendeur
 *   ACHETEUR     → accès marketplace acheteur uniquement
 *   DISTRIBUTEUR → accès stocks + distributions (validé par admin)
 */

import { useForm } from 'react-hook-form';
import { yupResolver } from '@hookform/resolvers/yup';
import * as yup from 'yup';
import { useNavigate, Link } from 'react-router-dom';
import { Leaf, User, Mail, Lock, Phone, MapPin } from 'lucide-react';
import toast from 'react-hot-toast';

import Input from '@/components/ui/Input';
import Button from '@/components/ui/Button';
import useAuth from '@/hooks/useAuth';
import * as authApi from '@/api/authApi';
import { ROLES, REGIONS_SENEGAL } from '@/utils/constants';

// ---- Validation Yup ----
const schema = yup.object({
  nom:        yup.string().min(2).required('Le nom est obligatoire'),
  prenom:     yup.string().min(2).required('Le prénom est obligatoire'),
  email:      yup.string().email('Email invalide').required('L\'email est obligatoire'),
  telephone:  yup.string()
    .matches(/^7[0-8][0-9]{7}$/, 'Numéro sénégalais invalide (ex: 771234567)')
    .required('Le téléphone est obligatoire'),
  motDePasse: yup.string().min(8, 'Au moins 8 caractères').required('Obligatoire'),
  confirmer:  yup.string()
    .oneOf([yup.ref('motDePasse')], 'Les mots de passe ne correspondent pas')
    .required('Confirmez le mot de passe'),
  role:       yup.string().oneOf(
    [ROLES.AGRICULTEUR, ROLES.ACHETEUR],
    'Choisissez Agriculteur ou Acheteur'
  ).required('Choisissez un rôle'),
  region:     yup.string().required('Choisissez votre région'),
});

function RegisterPage() {
  const { login, getDashboardRoute } = useAuth();
  const navigate = useNavigate();

  const {
    register,
    handleSubmit,
    setError,
    watch,
    formState: { errors, isSubmitting },
  } = useForm({ resolver: yupResolver(schema), defaultValues: { role: ROLES.AGRICULTEUR } });

  const roleChoisi = watch('role');

  async function onSubmit(data) {
    try {
      const { confirmer, ...payload } = data; // Retirer confirmer avant l'envoi
      const utilisateur = await authApi.register(payload);
      login(utilisateur);
      toast.success('Compte créé avec succès !');
      navigate(getDashboardRoute(), { replace: true });
    } catch (err) {
      const message = err?.response?.data?.message || 'Erreur lors de l\'inscription.';
      setError('root', { message });
    }
  }

  return (
    <div className="min-h-screen bg-gradient-to-br from-primary-50 to-green-100 flex items-center justify-center p-4">
      <div className="w-full max-w-lg">

        {/* En-tête */}
        <div className="text-center mb-6">
          <div className="inline-flex items-center justify-center w-12 h-12 rounded-2xl bg-primary-600 mb-3">
            <Leaf size={24} className="text-white" />
          </div>
          <h1 className="text-xl font-semibold text-gray-900">Créer un compte</h1>
          <p className="text-gray-500 text-sm mt-1">Rejoignez la plateforme AgriDistribution</p>
        </div>

        <div className="card px-7 py-7">
          <form onSubmit={handleSubmit(onSubmit)} noValidate>

            {/* Nom + Prénom */}
            <div className="grid grid-cols-2 gap-3 mb-4">
              <Input label="Nom" placeholder="Sarr" icon={<User size={15} />}
                error={errors.nom?.message} required {...register('nom')} />
              <Input label="Prénom" placeholder="Abdou"
                error={errors.prenom?.message} required {...register('prenom')} />
            </div>

            {/* Email */}
            <div className="mb-4">
              <Input label="Email" type="email" placeholder="vous@exemple.sn"
                icon={<Mail size={15} />} error={errors.email?.message}
                required {...register('email')} />
            </div>

            {/* Téléphone */}
            <div className="mb-4">
              <Input label="Téléphone" placeholder="771234567"
                icon={<Phone size={15} />} error={errors.telephone?.message}
                hint="Format : 7XXXXXXXX (9 chiffres sans espaces)"
                required {...register('telephone')} />
            </div>

            {/* Région */}
            <div className="mb-4">
              <label className="form-label">
                Région <span className="text-red-500">*</span>
              </label>
              <div className="relative">
                <MapPin size={15} className="absolute left-3 top-1/2 -translate-y-1/2 text-gray-400" />
                <select
                  className={`form-input pl-9 ${errors.region ? 'form-input-error' : ''}`}
                  {...register('region')}
                >
                  <option value="">Sélectionner votre région</option>
                  {REGIONS_SENEGAL.map(r => (
                    <option key={r} value={r}>{r}</option>
                  ))}
                </select>
              </div>
              {errors.region && (
                <p className="form-error-message">{errors.region.message}</p>
              )}
            </div>

            {/* Rôle : Agriculteur (vend sur la marketplace + reçoit des quotas)
                ou Acheteur (achète sur la marketplace uniquement).
                DISTRIBUTEUR et ADMIN restent réservés à la création par un admin. */}
            <div className="mb-4">
              <label className="form-label">
                Je m'inscris en tant que <span className="text-red-500">*</span>
              </label>
              <div className="grid grid-cols-2 gap-3">
                <label className={`flex items-center gap-2 border rounded-lg px-3 py-2.5 cursor-pointer transition-colors ${
                  roleChoisi === ROLES.AGRICULTEUR ? 'border-primary-600 bg-primary-50' : 'border-gray-200'
                }`}>
                  <input type="radio" value={ROLES.AGRICULTEUR} className="accent-primary-600" {...register('role')} />
                  <span className="text-sm font-medium text-gray-700">Agriculteur</span>
                </label>
                <label className={`flex items-center gap-2 border rounded-lg px-3 py-2.5 cursor-pointer transition-colors ${
                  roleChoisi === ROLES.ACHETEUR ? 'border-primary-600 bg-primary-50' : 'border-gray-200'
                }`}>
                  <input type="radio" value={ROLES.ACHETEUR} className="accent-primary-600" {...register('role')} />
                  <span className="text-sm font-medium text-gray-700">Acheteur</span>
                </label>
              </div>
              {errors.role && (
                <p className="form-error-message">{errors.role.message}</p>
              )}
            </div>

            {/* Mots de passe */}
            <div className="grid grid-cols-2 gap-3 mb-6">
              <Input label="Mot de passe" type="password" placeholder="••••••••"
                icon={<Lock size={15} />} error={errors.motDePasse?.message}
                required {...register('motDePasse')} />
              <Input label="Confirmer" type="password" placeholder="••••••••"
                error={errors.confirmer?.message}
                required {...register('confirmer')} />
            </div>

            {/* Erreur globale */}
            {errors.root && (
              <div className="alert-danger mb-4">{errors.root.message}</div>
            )}

            <Button type="submit" loading={isSubmitting} className="w-full" size="lg">
              Créer mon compte
            </Button>
          </form>

          <p className="text-center text-sm text-gray-500 mt-5">
            Déjà un compte ?{' '}
            <Link to="/login" className="font-medium text-primary-600">Se connecter</Link>
          </p>
        </div>
      </div>
    </div>
  );
}

export default RegisterPage;
