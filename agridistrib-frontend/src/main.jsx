/**
 * main.jsx — Point d'entrée de l'application React AgriDistrib.
 *
 * Responsabilités :
 *   1. Monter React dans le DOM (div#root de index.html)
 *   2. Envelopper l'app avec les providers globaux :
 *      - BrowserRouter : navigation React Router
 *      - QueryClientProvider : cache des données (React Query)
 *      - Toaster : système de notifications toast
 *
 * L'ordre des providers est important :
 *   Router doit être au-dessus des composants qui utilisent useNavigate.
 *   QueryClient doit être au-dessus des composants qui font des requêtes.
 */

import React from 'react';
import ReactDOM from 'react-dom/client';
import { BrowserRouter } from 'react-router-dom';
import { QueryClientProvider } from '@tanstack/react-query';
import { ReactQueryDevtools } from '@tanstack/react-query-devtools';
import { Toaster } from 'react-hot-toast';

import App from './App';
import queryClient from '@/config/queryClient';
import './index.css';

ReactDOM.createRoot(document.getElementById('root')).render(
  <React.StrictMode>
    {/* Router : active useNavigate, useLocation, Link dans tous les composants */}
    <BrowserRouter>
      {/* QueryClientProvider : active useQuery, useMutation dans tous les composants */}
      <QueryClientProvider client={queryClient}>

        {/* Application principale avec toutes les routes */}
        <App />

        {/* Toaster : affiche les notifications en haut à droite */}
        <Toaster
          position="top-right"
          toastOptions={{
            duration: 4000,
            style: {
              borderRadius: '10px',
              fontSize: '14px',
            },
            success: {
              iconTheme: { primary: '#16a34a', secondary: '#fff' },
            },
            error: {
              iconTheme: { primary: '#dc2626', secondary: '#fff' },
            },
          }}
        />

        {/* Devtools React Query — visible UNIQUEMENT en développement */}
        {import.meta.env.DEV && (
          <ReactQueryDevtools initialIsOpen={false} />
        )}

      </QueryClientProvider>
    </BrowserRouter>
  </React.StrictMode>
);
