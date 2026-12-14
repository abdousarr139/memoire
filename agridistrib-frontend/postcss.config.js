/**
 * postcss.config.js — Configuration PostCSS pour Tailwind CSS.
 *
 * PostCSS est un outil de transformation CSS.
 * Tailwind l'utilise pour générer ses classes utilitaires.
 * Autoprefixer ajoute les préfixes vendeurs (-webkit-, -moz-...)
 * pour la compatibilité avec les anciens navigateurs.
 *
 * Ce fichier est requis par Vite pour que Tailwind fonctionne.
 */
export default {
  plugins: {
    tailwindcss: {},
    autoprefixer: {},
  },
};