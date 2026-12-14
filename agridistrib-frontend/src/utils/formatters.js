/**
 * formatters.js — Fonctions d'affichage pour AgriDistrib
 *
 * Toutes les fonctions ici sont PURES (pas d'effets de bord,
 * même entrée = même sortie). Idéales pour les tests unitaires.
 *
 * Contexte Sénégal :
 *   - Monnaie : FCFA (XOF), pas de décimales en usage courant
 *   - Format date : JJ/MM/AAAA (français)
 *   - Séparateur milliers : espace (norme française)
 */

import { format, formatDistanceToNow, parseISO, isValid } from 'date-fns';
import { fr } from 'date-fns/locale';

// ============================================================
// MONNAIE
// ============================================================

/**
 * Formate un montant en FCFA pour l'affichage.
 *
 * Exemples :
 *   formatMonnaie(12500)   → "12 500 FCFA"
 *   formatMonnaie(0)       → "0 FCFA"
 *   formatMonnaie(null)    → "—"
 *
 * @param {number|string|null} montant Montant en FCFA
 * @returns {string} Montant formaté
 */
export function formatMonnaie(montant) {
  if (montant === null || montant === undefined) return '—';

  const valeur = typeof montant === 'string' ? parseFloat(montant) : montant;
  if (isNaN(valeur)) return '—';

  // Intl.NumberFormat pour le formatage avec séparateur de milliers
  return new Intl.NumberFormat('fr-SN', {
    style: 'currency',
    currency: 'XOF',           // Franc CFA Ouest Africain
    minimumFractionDigits: 0,  // Pas de décimales pour le FCFA
    maximumFractionDigits: 0,
  }).format(valeur);
}

/**
 * Formate un nombre simple avec séparateur de milliers.
 *
 * Exemple : formatNombre(12500) → "12 500"
 *
 * @param {number|null} nombre
 * @returns {string}
 */
export function formatNombre(nombre) {
  if (nombre === null || nombre === undefined) return '—';
  return new Intl.NumberFormat('fr-FR').format(nombre);
}

// ============================================================
// QUANTITÉS
// ============================================================

/**
 * Formate une quantité avec son unité.
 *
 * Exemples :
 *   formatQuantite(250, 'kg')      → "250 kg"
 *   formatQuantite(2.5, 'tonne')   → "2,5 tonne"
 *   formatQuantite(null, 'litre')  → "— litre"
 *
 * @param {number|null} quantite
 * @param {string} unite Unité de mesure
 * @returns {string}
 */
export function formatQuantite(quantite, unite) {
  if (quantite === null || quantite === undefined) return `— ${unite || ''}`;

  const valeur = typeof quantite === 'string' ? parseFloat(quantite) : quantite;

  // Si c'est un entier, on n'affiche pas les décimales
  const formatted = Number.isInteger(valeur)
    ? valeur.toString()
    : new Intl.NumberFormat('fr-FR', { maximumFractionDigits: 3 }).format(valeur);

  return unite ? `${formatted} ${unite}` : formatted;
}

/**
 * Calcule et formate le pourcentage d'un quota consommé.
 *
 * Exemple : formatPourcentageQuota(75, 250) → "30 %"
 *
 * @param {number} recu     Quantité reçue
 * @param {number} alloue   Quantité allouée
 * @returns {string}
 */
export function formatPourcentageQuota(recu, alloue) {
  if (!alloue || alloue === 0) return '0 %';
  const pct = Math.round((recu / alloue) * 100);
  return `${pct} %`;
}

// ============================================================
// DATES
// ============================================================

/**
 * Formate une date ISO en format court JJ/MM/AAAA.
 *
 * Exemples :
 *   formatDate('2025-06-15T10:30:00')  → "15/06/2025"
 *   formatDate(null)                   → "—"
 *
 * @param {string|Date|null} date
 * @returns {string}
 */
export function formatDate(date) {
  if (!date) return '—';
  try {
    const d = typeof date === 'string' ? parseISO(date) : date;
    if (!isValid(d)) return '—';
    return format(d, 'dd/MM/yyyy', { locale: fr });
  } catch {
    return '—';
  }
}

/**
 * Formate une date avec heure : JJ/MM/AAAA à HH:mm.
 *
 * Exemple : formatDateTime('2025-06-15T10:30:00') → "15/06/2025 à 10:30"
 *
 * @param {string|Date|null} date
 * @returns {string}
 */
export function formatDateTime(date) {
  if (!date) return '—';
  try {
    const d = typeof date === 'string' ? parseISO(date) : date;
    if (!isValid(d)) return '—';
    return format(d, "dd/MM/yyyy 'à' HH:mm", { locale: fr });
  } catch {
    return '—';
  }
}

/**
 * Formate une date en temps relatif.
 *
 * Exemples :
 *   formatDateRelative('2025-06-14T10:00:00')  → "il y a 1 jour"
 *   formatDateRelative('2025-06-10T08:00:00')  → "il y a 5 jours"
 *
 * @param {string|Date|null} date
 * @returns {string}
 */
export function formatDateRelative(date) {
  if (!date) return '—';
  try {
    const d = typeof date === 'string' ? parseISO(date) : date;
    if (!isValid(d)) return '—';
    return formatDistanceToNow(d, { addSuffix: true, locale: fr });
  } catch {
    return '—';
  }
}

// ============================================================
// TEXTES
// ============================================================

/**
 * Tronque un texte long avec des points de suspension.
 *
 * Exemple : truncate('Bonjour tout le monde', 10) → "Bonjour..."
 *
 * @param {string|null} texte
 * @param {number} longueur Max de caractères avant troncature
 * @returns {string}
 */
export function truncate(texte, longueur = 50) {
  if (!texte) return '—';
  if (texte.length <= longueur) return texte;
  return texte.substring(0, longueur) + '…';
}

/**
 * Formate un nom complet à partir de nom + prénom.
 *
 * Exemple : formatNomComplet('Sarr', 'Abdou') → "Abdou Sarr"
 *
 * @param {string} nom
 * @param {string} prenom
 * @returns {string}
 */
export function formatNomComplet(nom, prenom) {
  const parts = [prenom, nom].filter(Boolean);
  return parts.join(' ') || '—';
}

/**
 * Génère les initiales d'un utilisateur pour l'avatar.
 *
 * Exemple : getInitiales('Sarr', 'Abdou') → "AS"
 *
 * @param {string} nom
 * @param {string} prenom
 * @returns {string}
 */
export function getInitiales(nom, prenom) {
  const n = (nom || '').charAt(0).toUpperCase();
  const p = (prenom || '').charAt(0).toUpperCase();
  return (p + n) || '?';
}

/**
 * Formate un numéro de téléphone sénégalais.
 *
 * Exemple : formatTelephone('771234567') → "77 123 45 67"
 *
 * @param {string|null} tel
 * @returns {string}
 */
export function formatTelephone(tel) {
  if (!tel) return '—';
  const clean = tel.replace(/\D/g, '');
  if (clean.length === 9) {
    return `${clean.slice(0,2)} ${clean.slice(2,5)} ${clean.slice(5,7)} ${clean.slice(7)}`;
  }
  return tel;
}