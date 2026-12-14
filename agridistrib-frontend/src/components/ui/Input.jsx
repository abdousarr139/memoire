/**
 * Input.jsx — Champ de saisie réutilisable avec gestion d'erreur.
 *
 * INTÉGRATION avec React Hook Form :
 *   const { register, formState: { errors } } = useForm();
 *   <Input
 *     label="Email"
 *     error={errors.email?.message}
 *     {...register('email')}
 *   />
 *
 * VARIANTES :
 *   Normal  : bordure grise, focus vert (couleur primaire)
 *   Erreur  : bordure rouge, message d'erreur sous le champ
 *
 * @param {object} props
 * @param {string} props.label         Texte du label au-dessus
 * @param {string} [props.error]       Message d'erreur (React Hook Form)
 * @param {string} [props.hint]        Texte d'aide sous le champ
 * @param {React.ReactNode} [props.icon] Icône Lucide à gauche
 * @param {boolean} [props.required]
 * @param {string} [props.className]
 */
import { forwardRef } from 'react';
import { AlertCircle } from 'lucide-react';

const Input = forwardRef(function Input({
  label,
  error,
  hint,
  icon,
  required = false,
  className = '',
  id,
  ...rest
}, ref) {

  // Générer un ID unique si non fourni (accessibilité label → input)
  const inputId = id || `input-${label?.toLowerCase().replace(/\s+/g, '-')}`;

  return (
    <div className={`w-full ${className}`}>

      {/* Label */}
      {label && (
        <label htmlFor={inputId} className="form-label">
          {label}
          {/* Astérisque rouge pour les champs obligatoires */}
          {required && (
            <span className="text-red-500 ml-1" aria-hidden="true">*</span>
          )}
        </label>
      )}

      {/* Wrapper pour l'icône + input */}
      <div className="relative">

        {/* Icône à gauche (optionnelle) */}
        {icon && (
          <div
            className="absolute left-3 top-1/2 -translate-y-1/2 text-gray-400"
            aria-hidden="true"
          >
            {icon}
          </div>
        )}

        {/* Champ de saisie */}
        <input
          ref={ref}
          id={inputId}
          className={`
            ${error ? 'form-input-error' : 'form-input'}
            ${icon ? 'pl-9' : ''}
          `}
          aria-invalid={!!error}
          aria-describedby={
            error ? `${inputId}-error` :
            hint  ? `${inputId}-hint`  : undefined
          }
          {...rest}
        />
      </div>

      {/* Message d'erreur */}
      {error && (
        <p
          id={`${inputId}-error`}
          className="form-error-message"
          role="alert"
        >
          <AlertCircle size={12} aria-hidden="true" />
          {error}
        </p>
      )}

      {/* Texte d'aide (masqué si erreur affichée) */}
      {hint && !error && (
        <p id={`${inputId}-hint`} className="mt-1 text-xs text-gray-500">
          {hint}
        </p>
      )}

    </div>
  );
});

export default Input;
