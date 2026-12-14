/**
 * Badge.jsx — Composant d'affichage des statuts colorés.
 *
 * Utilisé partout dans l'app pour afficher les ENUMs Spring Boot
 * de façon visuellement claire : VERIFIE en vert, REJETE en rouge...
 *
 * UTILISATION :
 *   <Badge variant="success">Vérifié</Badge>
 *   <Badge variant="warning">En attente</Badge>
 *   <Badge variant="danger">Rejeté</Badge>
 *   <Badge variant="info">En cours</Badge>
 *   <Badge variant="neutral">Archivé</Badge>
 *
 *   // Raccourci avec statut automatique depuis les constantes :
 *   <Badge variant={BADGE_VARIANT_VERIFICATION[statut]}>
 *     {LABELS_STATUT_VERIFICATION[statut]}
 *   </Badge>
 *
 * @param {object} props
 * @param {'success'|'warning'|'danger'|'info'|'neutral'} props.variant
 * @param {React.ReactNode} props.children
 * @param {string} [props.className]
 */
function Badge({ variant = 'neutral', children, className = '' }) {

  // Correspond aux classes définies dans index.css (@layer components)
  const variantClass = `badge-${variant}`;

  return (
    <span className={`${variantClass} ${className}`}>
      {children}
    </span>
  );
}

export default Badge;
