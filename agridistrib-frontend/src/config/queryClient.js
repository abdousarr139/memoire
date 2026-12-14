/**
 * queryClient.js — Configuration globale de React Query (TanStack Query).
 *
 * React Query gère le cache des données serveur :
 *   - Évite de refaire la même requête API si les données sont fraîches
 *   - Synchronise automatiquement les données entre composants
 *   - Gère les états loading/error/success
 *   - Rafraîchit les données quand la fenêtre reprend le focus
 *
 * CONFIGURATION CHOISIE :
 *   - staleTime 5min : les données sont "fraîches" pendant 5 minutes
 *     → pas de refetch inutile si on revient sur une page récente
 *   - retry 1 : en cas d'erreur, réessayer 1 fois avant d'afficher l'erreur
 *     → utile pour les erreurs réseau temporaires en zone rurale
 *   - refetchOnWindowFocus false : évite les refetchs surprises
 *     quand l'utilisateur change d'onglet
 */

import { QueryClient } from '@tanstack/react-query';
import toast from 'react-hot-toast';

const queryClient = new QueryClient({
  defaultOptions: {
    queries: {
      /**
       * staleTime : durée pendant laquelle les données sont considérées "fraîches".
       * Pendant cette durée, React Query ne refait pas la requête même si
       * le composant est remonté ou si la fenêtre reprend le focus.
       *
       * 5 minutes pour la plupart des données AgriDistrib qui changent peu
       * souvent (catalogue produits, liste intrants...).
       */
      staleTime: 5 * 60 * 1000, // 5 minutes

      /**
       * gcTime (garbage collection) : durée de conservation en cache
       * après que tous les composants abonnés se sont démontés.
       * 10 minutes = si on revient sur une page dans les 10min,
       * les données s'affichent instantanément depuis le cache.
       */
      gcTime: 10 * 60 * 1000, // 10 minutes

      /**
       * retry : nombre de tentatives automatiques en cas d'erreur.
       * On ne réessaie pas les erreurs 4xx (erreurs client = inutile de réessayer).
       */
      retry: (failureCount, error) => {
        // Pas de retry sur les erreurs HTTP 4xx (400, 401, 403, 404...)
        if (error?.response?.status >= 400 && error?.response?.status < 500) {
          return false;
        }
        // 1 retry max pour les erreurs réseau et 5xx
        return failureCount < 1;
      },

      /**
       * refetchOnWindowFocus : false pour éviter les refetchs inattendus
       * quand l'utilisateur revient sur l'onglet.
       * Mettre à true pour des données très dynamiques (cours de bourse, etc.)
       * — pas nécessaire pour AgriDistrib.
       */
      refetchOnWindowFocus: false,

      /**
       * refetchOnReconnect : true = refetch quand la connexion revient.
       * Utile dans les zones rurales avec connexion instable.
       */
      refetchOnReconnect: true,
    },

    mutations: {
      /**
       * Pas de retry sur les mutations (POST, PUT, PATCH, DELETE).
       * Une mutation en erreur ne doit pas être rejouée automatiquement
       * (risque de créer des doublons en base de données).
       */
      retry: false,

      /**
       * Handler d'erreur global pour les mutations.
       * Affiche un toast d'erreur si la mutation échoue sans
       * que le composant ne le gère lui-même.
       */
      onError: (error) => {
        // Message d'erreur depuis la réponse Spring Boot
        const message = error?.response?.data?.message
          || error?.response?.data?.erreur
          || 'Une erreur est survenue. Veuillez réessayer.';

        console.error('[React Query] Mutation error:', message);
        toast.error(message);
      },
    },
  },
});

export default queryClient;