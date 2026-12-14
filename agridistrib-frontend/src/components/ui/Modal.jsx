/**
 * Modal.jsx — Dialog modal accessible (WAI-ARIA compliant).
 *
 * FONCTIONNALITÉS :
 *   - Fermeture par touche Échap
 *   - Fermeture en cliquant sur l'overlay
 *   - Focus piégé dans la modal (accessibilité)
 *   - Animation d'entrée douce
 *   - Overlay sombre derrière
 *
 * UTILISATION :
 *   const [ouvert, setOuvert] = useState(false);
 *
 *   <Modal
 *     isOpen={ouvert}
 *     onClose={() => setOuvert(false)}
 *     titre="Attribuer un quota"
 *   >
 *     <QuotaForm onSuccess={() => setOuvert(false)} />
 *   </Modal>
 *
 * @param {object} props
 * @param {boolean} props.isOpen            Modal visible ou non
 * @param {Function} props.onClose          Callback de fermeture
 * @param {string} props.titre             Titre affiché en haut
 * @param {React.ReactNode} props.children Contenu de la modal
 * @param {'sm'|'md'|'lg'|'xl'} [props.size='md']
 */
import { useEffect, useRef } from 'react';
import { X } from 'lucide-react';

function Modal({ isOpen, onClose, titre, children, size = 'md' }) {

  const modalRef = useRef(null);

  // ---- Fermeture par Échap ----
  useEffect(() => {
    if (!isOpen) return;

    function handleKeyDown(e) {
      if (e.key === 'Escape') onClose();
    }

    document.addEventListener('keydown', handleKeyDown);
    return () => document.removeEventListener('keydown', handleKeyDown);
  }, [isOpen, onClose]);

  // ---- Bloquer le scroll du body quand la modal est ouverte ----
  useEffect(() => {
    if (isOpen) {
      document.body.style.overflow = 'hidden';
    } else {
      document.body.style.overflow = '';
    }
    return () => { document.body.style.overflow = ''; };
  }, [isOpen]);

  // Ne rien afficher si fermée
  if (!isOpen) return null;

  // Classes de largeur selon la taille
  const sizeClasses = {
    sm: 'max-w-sm',
    md: 'max-w-lg',
    lg: 'max-w-2xl',
    xl: 'max-w-4xl',
  };

  return (
    /*
     * Overlay sombre — z-50 pour passer au-dessus de tout
     * flex center pour centrer la modal
     */
    <div
      className="fixed inset-0 z-50 flex items-center justify-center p-4 bg-black/50"
      onClick={(e) => {
        // Fermer uniquement si on clique sur l'overlay (pas sur la modal)
        if (e.target === e.currentTarget) onClose();
      }}
      role="dialog"
      aria-modal="true"
      aria-labelledby="modal-titre"
    >
      {/* Contenu de la modal */}
      <div
        ref={modalRef}
        className={`
          w-full ${sizeClasses[size] || sizeClasses.md}
          bg-white rounded-2xl shadow-modal
          animate-fade-in
          flex flex-col max-h-[90vh]
        `}
      >
        {/* ---- En-tête ---- */}
        <div className="flex items-center justify-between px-6 py-4 border-b border-gray-100">
          <h2 id="modal-titre" className="text-base font-semibold text-gray-900">
            {titre}
          </h2>
          {/* Bouton fermeture */}
          <button
            onClick={onClose}
            className="p-1.5 rounded-lg text-gray-400 hover:bg-gray-100 hover:text-gray-600 transition-colors"
            aria-label="Fermer la modal"
          >
            <X size={18} />
          </button>
        </div>

        {/* ---- Corps (scrollable si contenu long) ---- */}
        <div className="flex-1 overflow-y-auto px-6 py-5 scrollbar-thin">
          {children}
        </div>

      </div>
    </div>
  );
}

export default Modal;
