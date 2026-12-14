import { defineConfig } from 'vite';
import react from '@vitejs/plugin-react';
import path from 'path';

/**
 * Configuration Vite pour AgriDistrib Frontend.
 *
 * Points clés :
 *
 * 1. PROXY API : en développement, toutes les requêtes vers /api
 *    sont redirigées vers Spring Boot (localhost:8080).
 *    Avantage : évite les erreurs CORS pendant le développement.
 *    En production, le serveur web (Nginx) fait cette redirection.
 *
 * 2. ALIAS @ : permet d'écrire import X from '@/components/...'
 *    au lieu de '../../components/...' — plus lisible et sans
 *    risque de se tromper dans les chemins relatifs.
 *
 * 3. CHUNKING : sépare les grosses librairies (recharts, react-query)
 *    en chunks distincts pour optimiser le chargement initial.
 */
export default defineConfig({
  plugins: [
    react(), // Support JSX + React Fast Refresh (hot reload)
  ],

  resolve: {
    alias: {
      // @ pointe vers le dossier src/
      // Exemple : import Button from '@/components/ui/Button'
      '@': path.resolve(__dirname, './src'),
    },
  },

  server: {
    port: 5173, // Port de développement React

    proxy: {
      // Toutes les requêtes commençant par /api sont redirigées
      // vers Spring Boot pendant le développement
      '/api': {
        target: 'http://localhost:8080',
        changeOrigin: true, // Modifie le header Host de la requête
        secure: false,      // Accepte les certificats auto-signés en dev
      },
    },
  },

  build: {
    outDir: 'dist',           // Dossier de sortie du build
    sourcemap: false,          // Désactiver en production
    rollupOptions: {
      output: {
        // Séparation des chunks pour optimiser le cache navigateur
        // Chaque chunk est mis en cache séparément → rechargement plus rapide
        manualChunks: {
          // Librairies React core (changent rarement)
          'react-vendor': ['react', 'react-dom', 'react-router-dom'],
          // Librairies de données (changent rarement)
          'data-vendor': ['axios', 'zustand', '@tanstack/react-query'],
          // Recharts est volumineux → chunk séparé
          'chart-vendor': ['recharts'],
          // Formulaires
          'form-vendor': ['react-hook-form', '@hookform/resolvers', 'yup'],
        },
      },
    },
  },
});