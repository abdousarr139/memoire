/**
 * Spinner.jsx — Indicateur de chargement réutilisable.
 *
 * UTILISATION :
 *   <Spinner />                  → taille medium, couleur primaire
 *   <Spinner size="sm" />        → petit (formulaires)
 *   <Spinner size="lg" />        → grand (chargement de page)
 *   <Spinner color="white" />    → sur fond coloré (bouton en loading)
 *
 * @param {object} props
 * @param {'sm'|'md'|'lg'} [props.size='md']
 * @param {'primary'|'white'|'gray'} [props.color='primary']
 * @param {string} [props.className]
 */
function Spinner({ size = 'md', color = 'primary', className = '' }) {

  // Classes de taille
  const sizeClasses = {
    sm: 'w-4 h-4 border-2',
    md: 'w-6 h-6 border-2',
    lg: 'w-10 h-10 border-3',
  };

  // Classes de couleur
  const colorClasses = {
    primary: 'border-primary-600 border-t-transparent',
    white:   'border-white border-t-transparent',
    gray:    'border-gray-400 border-t-transparent',
  };

  return (
    <div
      role="status"
      aria-label="Chargement en cours"
      className={`
        inline-block rounded-full animate-spin
        ${sizeClasses[size] || sizeClasses.md}
        ${colorClasses[color] || colorClasses.primary}
        ${className}
      `}
    />
  );
}

export default Spinner;
