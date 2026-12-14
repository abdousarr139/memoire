/**
 * uiStore.js — Store Zustand pour l'état global de l'interface.
 *
 * Gère les éléments d'UI qui doivent être partagés entre composants :
 *   - Sidebar ouverte/fermée (responsive mobile)
 *   - Notifications toast (succès, erreur, info)
 *   - Loader global (pendant les opérations longues)
 *
 * POURQUOI UN STORE SÉPARÉ D'authStore ?
 *   Séparation des responsabilités : auth gère l'identité,
 *   ui gère l'apparence. Les deux évoluent indépendamment.
 */

import { create } from 'zustand';

const useUiStore = create((set, get) => ({

  // ---- Sidebar ----

  /** true = sidebar visible (desktop) / tirée (mobile) */
  sidebarOuverte: true,

  /** Ouvre/ferme la sidebar */
  toggleSidebar: () => set((state) => ({ sidebarOuverte: !state.sidebarOuverte })),

  /** Ferme la sidebar (utilisé sur mobile après navigation) */
  fermerSidebar: () => set({ sidebarOuverte: false }),

  // ---- Loader global ----

  /**
   * Compteur de chargements en cours.
   * On utilise un compteur (pas un booléen) pour gérer les
   * requêtes parallèles : si 3 requêtes sont en cours,
   * le loader reste affiché jusqu'à ce que les 3 se terminent.
   */
  loadingCount: 0,

  /** true si au moins une opération est en cours */
  isLoading: () => get().loadingCount > 0,

  /** Incrémente le compteur de chargement */
  startLoading: () => set((state) => ({ loadingCount: state.loadingCount + 1 })),

  /** Décrémente le compteur (jamais en dessous de 0) */
  stopLoading: () => set((state) => ({
    loadingCount: Math.max(0, state.loadingCount - 1)
  })),

  // ---- Toasts (notifications) ----

  /**
   * Liste des toasts affichés.
   * Chaque toast : { id, type, message, duration }
   * Géré par react-hot-toast dans l'app, ce store sert
   * de bridge pour les appeler depuis n'importe où.
   */
  toasts: [],

  /**
   * Affiche un toast de succès.
   * Raccourci utilisé après une action réussie.
   *
   * @param {string} message Message à afficher
   */
  toastSuccess: (message) => {
    // react-hot-toast est importé directement où c'est utilisé
    // Ce store expose juste l'API pour la cohérence
    set((state) => ({
      toasts: [...state.toasts, { id: Date.now(), type: 'success', message }]
    }));
  },

  /**
   * Affiche un toast d'erreur.
   *
   * @param {string} message Message d'erreur (ou message générique si null)
   */
  toastError: (message) => {
    set((state) => ({
      toasts: [...state.toasts, {
        id: Date.now(),
        type: 'error',
        message: message || 'Une erreur est survenue. Veuillez réessayer.'
      }]
    }));
  },

  /**
   * Affiche un toast informatif.
   *
   * @param {string} message
   */
  toastInfo: (message) => {
    set((state) => ({
      toasts: [...state.toasts, { id: Date.now(), type: 'info', message }]
    }));
  },

  /** Supprime un toast par son ID */
  removeToast: (id) => {
    set((state) => ({
      toasts: state.toasts.filter((t) => t.id !== id)
    }));
  },

  // ---- Modal de confirmation ----

  /**
   * État de la modal de confirmation globale.
   * Permet d'avoir une seule modal réutilisable dans toute l'app
   * au lieu d'une modal dans chaque composant.
   */
  confirmModal: {
    visible:   false,
    titre:     '',
    message:   '',
    onConfirm: null,
    onCancel:  null,
    variant:   'danger', // 'danger' | 'warning' | 'info'
  },

  /**
   * Affiche la modal de confirmation.
   *
   * Exemple d'utilisation :
   *   showConfirm({
   *     titre: 'Supprimer le produit ?',
   *     message: 'Cette action est irréversible.',
   *     onConfirm: () => supprimerProduit(id),
   *   });
   *
   * @param {object} options
   */
  showConfirm: (options) => {
    set({
      confirmModal: {
        visible:   true,
        titre:     options.titre || 'Confirmer',
        message:   options.message || 'Voulez-vous continuer ?',
        onConfirm: options.onConfirm || null,
        onCancel:  options.onCancel || null,
        variant:   options.variant || 'danger',
      }
    });
  },

  /** Cache la modal de confirmation */
  hideConfirm: () => {
    set({
      confirmModal: {
        visible: false, titre: '', message: '',
        onConfirm: null, onCancel: null, variant: 'danger'
      }
    });
  },
}));

export default useUiStore;