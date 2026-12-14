/** @type {import('tailwindcss').Config} */
export default {
  // Tailwind scanne ces fichiers pour ne garder que les classes utilisées
  // (tree-shaking CSS → bundle final très léger)
  content: [
    './index.html',
    './src/**/*.{js,jsx}',
  ],

  theme: {
    extend: {
      /**
       * Palette de couleurs AgriDistrib
       * Inspirée des couleurs nationales du Sénégal (vert, rouge, jaune)
       * et des thèmes agricoles (terre, nature, eau)
       */
      colors: {
        // Couleur primaire — vert agriculture
        primary: {
          50:  '#f0fdf4',
          100: '#dcfce7',
          200: '#bbf7d0',
          300: '#86efac',
          400: '#4ade80',
          500: '#22c55e', // Couleur principale
          600: '#16a34a', // Hover
          700: '#15803d', // Active
          800: '#166534',
          900: '#14532d',
        },
        // Couleur secondaire — ocre/terre sénégalaise
        secondary: {
          50:  '#fffbeb',
          100: '#fef3c7',
          200: '#fde68a',
          300: '#fcd34d',
          400: '#fbbf24',
          500: '#f59e0b', // Couleur principale
          600: '#d97706', // Hover
          700: '#b45309',
          800: '#92400e',
          900: '#78350f',
        },
        // Statuts — cohérents avec les ENUMs Spring Boot
        success: '#16a34a',  // VERIFIE, COMPLETE, LIVREE
        warning: '#d97706',  // EN_ATTENTE, EN_COURS
        danger:  '#dc2626',  // REJETE, ANNULEE, stock critique
        info:    '#2563eb',  // informations générales
      },

      /**
       * Police personnalisée
       * Inter = police moderne très lisible, gratuite, idéale pour les dashboards
       */
      fontFamily: {
        sans: ['Inter', 'system-ui', 'sans-serif'],
        mono: ['JetBrains Mono', 'Consolas', 'monospace'],
      },

      /**
       * Animations personnalisées
       */
      keyframes: {
        // Animation d'entrée douce pour les modals et toasts
        'fade-in': {
          '0%':   { opacity: '0', transform: 'translateY(-8px)' },
          '100%': { opacity: '1', transform: 'translateY(0)' },
        },
        // Pulsation pour les alertes critiques
        'pulse-slow': {
          '0%, 100%': { opacity: '1' },
          '50%':      { opacity: '0.5' },
        },
      },
      animation: {
        'fade-in':    'fade-in 0.2s ease-out',
        'pulse-slow': 'pulse-slow 2s ease-in-out infinite',
      },

      /**
       * Ombres personnalisées pour les cartes et modals
       */
      boxShadow: {
        'card':  '0 1px 3px 0 rgb(0 0 0 / 0.1), 0 1px 2px -1px rgb(0 0 0 / 0.1)',
        'modal': '0 20px 60px -10px rgb(0 0 0 / 0.25)',
      },
    },
  },

  plugins: [],
};