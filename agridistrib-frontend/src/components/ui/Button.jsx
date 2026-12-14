/**
 * Button.jsx — Composant bouton réutilisable avec états complets.
 *
 * VARIANTES :
 *   primary   → vert (action principale : Enregistrer, Attribuer...)
 *   secondary → blanc/gris (actions secondaires : Annuler, Retour...)
 *   danger    → rouge (actions destructives : Supprimer, Annuler commande...)
 *   ghost     → transparent (liens-boutons discrets)
 *
 * ÉTATS :
 *   loading   → spinner + texte "Chargement..." + désactivé
 *   disabled  → grisé + non cliquable
 *
 * TAILLES :
 *   sm → compact (tableaux, badges-boutons)
 *   md → standard (formulaires)
 *   lg → proéminent (CTA principal de page)
 *
 * UTILISATION :
 *   <Button onClick={handleSubmit}>Enregistrer</Button>
 *   <Button variant="danger" onClick={handleDelete}>Supprimer</Button>
 *   <Button loading={isSaving}>Enregistrement...</Button>
 *   <Button variant="secondary" size="sm">Annuler</Button>
 *
 * @param {object} props
 * @param {'primary'|'secondary'|'danger'|'ghost'} [props.variant='primary']
 * @param {'sm'|'md'|'lg'} [props.size='md']
 * @param {boolean} [props.loading=false]
 * @param {boolean} [props.disabled=false]
 * @param {string} [props.type='button']
 * @param {React.ReactNode} [props.icon] Icône Lucide à gauche du texte
 * @param {string} [props.className]
 * @param {Function} [props.onClick]
 * @param {React.ReactNode} props.children
 */
import Spinner from './Spinner';

function Button({
  variant  = 'primary',
  size     = 'md',
  loading  = false,
  disabled = false,
  type     = 'button',
  icon     = null,
  className = '',
  onClick,
  children,
  ...rest
}) {

  // ---- Classes de variante (définies dans index.css) ----
  const variantClasses = {
    primary:   'btn-primary',
    secondary: 'btn-secondary',
    danger:    'btn-danger',
    ghost: `
      inline-flex items-center justify-center gap-2
      px-4 py-2 rounded-lg text-sm font-medium
      text-gray-600 hover:bg-gray-100
      disabled:opacity-50 disabled:cursor-not-allowed
      transition-colors duration-150
    `,
  };

  // ---- Classes de taille ----
  const sizeClasses = {
    sm: 'px-3 py-1.5 text-xs',
    md: '', // Taille par défaut gérée dans btn-primary etc.
    lg: 'px-6 py-3 text-base',
  };

  const isDisabled = disabled || loading;

  return (
    <button
      type={type}
      disabled={isDisabled}
      onClick={onClick}
      className={`
        ${variantClasses[variant] || variantClasses.primary}
        ${size !== 'md' ? sizeClasses[size] : ''}
        ${className}
      `}
      aria-busy={loading}
      {...rest}
    >
      {/* Spinner de chargement (remplace l'icône pendant loading) */}
      {loading ? (
        <Spinner
          size="sm"
          color={variant === 'primary' || variant === 'danger' ? 'white' : 'gray'}
        />
      ) : (
        icon && <span aria-hidden="true">{icon}</span>
      )}

      {/* Texte du bouton */}
      <span>{loading ? 'Chargement...' : children}</span>
    </button>
  );
}

export default Button;
