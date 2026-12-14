/**
 * StatCard.jsx — Carte KPI pour les tableaux de bord.
 *
 * Affiche une métrique clé avec son libellé et une icône optionnelle.
 *
 * UTILISATION :
 *   <StatCard
 *     label="Agriculteurs vérifiés"
 *     value={142}
 *     icon={<Users size={20} />}
 *     trend="+12 ce mois"
 *     color="green"
 *   />
 *
 * @param {object} props
 * @param {string} props.label     Libellé de la métrique
 * @param {string|number} props.value Valeur à afficher
 * @param {React.ReactNode} [props.icon]
 * @param {string} [props.trend]   Texte de tendance (ex: "+5 ce mois")
 * @param {'green'|'blue'|'amber'|'red'} [props.color='green']
 */
export function StatCard({ label, value, icon, trend, color = 'green' }) {

  // Couleurs de l'icône selon la variante
  const iconColors = {
    green: 'bg-primary-50 text-primary-600',
    blue:  'bg-blue-50 text-blue-600',
    amber: 'bg-amber-50 text-amber-600',
    red:   'bg-red-50 text-red-600',
  };

  return (
    <div className="stat-card">
      <div className="flex items-start justify-between">
        <div className="flex-1">
          {/* Label */}
          <p className="stat-card-label">{label}</p>
          {/* Valeur principale */}
          <p className="stat-card-value">{value ?? '—'}</p>
          {/* Tendance optionnelle */}
          {trend && (
            <p className="mt-1 text-xs text-gray-500">{trend}</p>
          )}
        </div>
        {/* Icône */}
        {icon && (
          <div className={`p-2.5 rounded-xl flex-shrink-0 ${iconColors[color] || iconColors.green}`}>
            {icon}
          </div>
        )}
      </div>
    </div>
  );
}

// ============================================================

/**
 * EmptyState.jsx — Écran vide contextuel.
 *
 * Affiché quand une liste est vide (aucun agriculteur, aucun produit...).
 * Donne un message clair et une action possible pour remplir la liste.
 *
 * UTILISATION :
 *   <EmptyState
 *     icon={<Users size={32} />}
 *     titre="Aucun agriculteur"
 *     description="Aucun dossier en attente de vérification."
 *     action={{ label: 'Voir tous les dossiers', onClick: () => navigate('/admin/agriculteurs') }}
 *   />
 *
 * @param {object} props
 * @param {React.ReactNode} [props.icon]
 * @param {string} props.titre
 * @param {string} [props.description]
 * @param {{ label: string, onClick: Function }} [props.action]
 */
export function EmptyState({ icon, titre, description, action }) {
  return (
    <div className="flex flex-col items-center justify-center py-16 text-center">
      {/* Icône dans un cercle gris doux */}
      {icon && (
        <div className="w-16 h-16 rounded-full bg-gray-100 flex items-center justify-center text-gray-400 mb-4">
          {icon}
        </div>
      )}
      {/* Titre */}
      <h3 className="text-base font-medium text-gray-800 mb-1">{titre}</h3>
      {/* Description */}
      {description && (
        <p className="text-sm text-gray-500 max-w-xs">{description}</p>
      )}
      {/* Bouton d'action */}
      {action && (
        <button
          onClick={action.onClick}
          className="mt-4 btn-primary"
        >
          {action.label}
        </button>
      )}
    </div>
  );
}

// ============================================================

/**
 * Pagination.jsx — Navigation entre pages (Spring Boot Pageable).
 *
 * Compatible avec le format de réponse Spring Boot :
 *   { content: [...], totalPages: 5, number: 0, size: 20, totalElements: 98 }
 *
 * UTILISATION :
 *   <Pagination
 *     page={pageData}
 *     onPageChange={(newPage) => setPage(newPage)}
 *   />
 *
 * @param {object} props
 * @param {object} props.page   Objet Page de Spring Boot
 * @param {Function} props.onPageChange Callback avec le nouveau numéro de page
 */
export function Pagination({ page, onPageChange }) {
  if (!page || page.totalPages <= 1) return null;

  const {
    number: currentPage,  // Spring Boot : 0-indexed
    totalPages,
    totalElements,
    size,
  } = page;

  // Calcul des indices d'affichage (1-indexed pour l'utilisateur)
  const debut = currentPage * size + 1;
  const fin   = Math.min((currentPage + 1) * size, totalElements);

  return (
    <div className="flex items-center justify-between mt-4 px-1">

      {/* Infos sur les éléments affichés */}
      <p className="text-sm text-gray-500">
        {debut}–{fin} sur {totalElements} résultats
      </p>

      {/* Boutons de navigation */}
      <div className="flex items-center gap-1">

        {/* Bouton Précédent */}
        <button
          onClick={() => onPageChange(currentPage - 1)}
          disabled={currentPage === 0}
          className="px-3 py-1.5 text-sm rounded-lg border border-gray-200 text-gray-600
                     hover:bg-gray-50 disabled:opacity-40 disabled:cursor-not-allowed
                     transition-colors"
          aria-label="Page précédente"
        >
          ← Précédent
        </button>

        {/* Numéros de pages (max 5 affichés) */}
        {Array.from({ length: Math.min(totalPages, 5) }, (_, i) => {
          // Centrer les pages autour de la page courante
          let pageNum;
          if (totalPages <= 5) {
            pageNum = i;
          } else if (currentPage < 3) {
            pageNum = i;
          } else if (currentPage > totalPages - 3) {
            pageNum = totalPages - 5 + i;
          } else {
            pageNum = currentPage - 2 + i;
          }

          return (
            <button
              key={pageNum}
              onClick={() => onPageChange(pageNum)}
              className={`
                w-8 h-8 text-sm rounded-lg transition-colors
                ${pageNum === currentPage
                  ? 'bg-primary-600 text-white font-medium'
                  : 'text-gray-600 hover:bg-gray-100 border border-gray-200'
                }
              `}
              aria-current={pageNum === currentPage ? 'page' : undefined}
              aria-label={`Page ${pageNum + 1}`}
            >
              {pageNum + 1}
            </button>
          );
        })}

        {/* Bouton Suivant */}
        <button
          onClick={() => onPageChange(currentPage + 1)}
          disabled={currentPage >= totalPages - 1}
          className="px-3 py-1.5 text-sm rounded-lg border border-gray-200 text-gray-600
                     hover:bg-gray-50 disabled:opacity-40 disabled:cursor-not-allowed
                     transition-colors"
          aria-label="Page suivante"
        >
          Suivant →
        </button>

      </div>
    </div>
  );
}
