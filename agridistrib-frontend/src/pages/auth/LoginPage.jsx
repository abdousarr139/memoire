/**
 * LoginPage.jsx — Page de connexion AgriDistrib.
 *
 * FONCTIONNEMENT :
 *   1. L'utilisateur saisit email + mot de passe
 *   2. React Hook Form valide les champs (Yup)
 *   3. Appel POST /api/auth/login via authApi
 *   4. Succès → tokens stockés dans authStore → redirect dashboard
 *   5. Erreur  → message affiché sous le formulaire
 *
 * Redirection intelligente :
 *   Si l'utilisateur essayait d'accéder à /admin/quotas avant
 *   d'être connecté, ProtectedRoute sauvegarde l'URL dans
 *   location.state.from → il est redirigé là après login.
 */

import { useForm } from 'react-hook-form';
import { yupResolver } from '@hookform/resolvers/yup';
import * as yup from 'yup';
import { useNavigate, useLocation, Link, Navigate } from 'react-router-dom';
import { Leaf, Mail, Lock } from 'lucide-react';
import toast from 'react-hot-toast';

import Input from '@/components/ui/Input';
import Button from '@/components/ui/Button';
import useAuth from '@/hooks/useAuth';
import * as authApi from '@/api/authApi';

// ---- Schéma de validation Yup ----
const schema = yup.object({
  email: yup
    .string()
    .email('Format d\'email invalide')
    .required('L\'email est obligatoire'),
  motDePasse: yup
    .string()
    .min(6, 'Mot de passe trop court')
    .required('Le mot de passe est obligatoire'),
});

function LoginPage() {
  const { login, isAuthenticated, getDashboardRoute } = useAuth();
  const navigate  = useNavigate();
  const location  = useLocation();

  // URL cible sauvegardée par ProtectedRoute (ou dashboard par défaut)
  const from = location.state?.from || null;

  // React Hook Form
  const {
    register,
    handleSubmit,
    setError,
    formState: { errors, isSubmitting },
  } = useForm({ resolver: yupResolver(schema) });

  // Rediriger si déjà connecté
  // On utilise <Navigate> (composant) au lieu de navigate() (fonction)
  // car appeler navigate() directement dans le corps du composant
  // déclenche un setState pendant le rendu → warning React
  if (isAuthenticated) {
    return <Navigate to={from || getDashboardRoute()} replace />;
  }

  /**
   * Soumission du formulaire.
   * Appelé par handleSubmit après validation Yup réussie.
   */
  async function onSubmit({ email, motDePasse }) {
    try {
      // Appel API Spring Boot — les cookies httpOnly access/refresh sont posés
      // par le backend, seule le profil utilisateur revient dans le body.
      const utilisateur = await authApi.login(email, motDePasse);

      // Stocker le profil dans Zustand + localStorage
      login(utilisateur);

      toast.success(`Bienvenue ${utilisateur.prenom} !`);

      // Redirection vers la destination originale ou le dashboard
      navigate(from || getDashboardRoute(), { replace: true });

    } catch (err) {
      // Extraire le message d'erreur Spring Boot
      const message = err?.response?.data?.message || 'Email ou mot de passe incorrect.';

      // Afficher l'erreur sous le formulaire (pas en toast)
      setError('root', { message });
    }
  }

  return (
    <div className="min-h-screen bg-gradient-to-br from-primary-50 to-green-100 flex items-center justify-center p-4">
      <div className="w-full max-w-md">

        {/* ---- En-tête ---- */}
        <div className="text-center mb-8">
          <div className="inline-flex items-center justify-center w-14 h-14 rounded-2xl bg-primary-600 mb-4">
            <Leaf size={28} className="text-white" />
          </div>
          <h1 className="text-2xl font-semibold text-gray-900">AgriDistribution</h1>
          <p className="text-gray-500 mt-1 text-sm">Connectez-vous à votre compte</p>
        </div>

        {/* ---- Carte formulaire ---- */}
        <div className="card px-8 py-8">
          <form onSubmit={handleSubmit(onSubmit)} noValidate>

            {/* Email */}
            <div className="mb-4">
              <Input
                label="Email"
                type="email"
                placeholder="votre@email.com"
                icon={<Mail size={16} />}
                error={errors.email?.message}
                required
                {...register('email')}
              />
            </div>

            {/* Mot de passe */}
            <div className="mb-6">
              <Input
                label="Mot de passe"
                type="password"
                placeholder="••••••••"
                icon={<Lock size={16} />}
                error={errors.motDePasse?.message}
                required
                {...register('motDePasse')}
              />
            </div>

            {/* Erreur globale (email/mot de passe incorrect) */}
            {errors.root && (
              <div className="alert-danger mb-4">
                {errors.root.message}
              </div>
            )}

            {/* Bouton connexion */}
            <Button
              type="submit"
              loading={isSubmitting}
              className="w-full"
              size="lg"
            >
              Se connecter
            </Button>
          </form>

          {/* Lien inscription */}
          <p className="text-center text-sm text-gray-500 mt-6">
            Pas encore de compte ?{' '}
            <Link to="/register" className="font-medium text-primary-600 hover:text-primary-700">
              S'inscrire
            </Link>
          </p>
        </div>
      </div>
    </div>
  );
}

export default LoginPage;
