/**
 * imagesProduits.js — Photo d'illustration d'un produit de la marketplace.
 *
 * Le modèle de données ne stocke pas de photo (pas de téléversement de
 * fichiers dans cette version) : la photo est choisie d'après le nom du
 * produit, parmi celles du dossier public/produits. Un produit sans photo
 * correspondante garde l'icône de sa catégorie.
 * Sources et licences des photos : public/produits/CREDITS.md
 */

const PHOTOS = [
  { motsCles: ['patate'],            fichier: 'patate-douce.jpg' },
  { motsCles: ['riz'],               fichier: 'riz-paddy.jpg' },
  { motsCles: ['piment'],            fichier: 'piment.jpg' },
  { motsCles: ['oignon'],            fichier: 'oignon.jpg' },
  { motsCles: ['mil', 'souna'],      fichier: 'mil.jpg' },
  { motsCles: ['arachide'],          fichier: 'arachide.jpg' },
];

/** Minuscules, sans accents. */
const normaliser = (texte = '') =>
  texte.toLowerCase().normalize('NFD').replace(/[̀-ͯ]/g, '');

/**
 * @param {{ nom?: string }} produit
 * @returns {string|null} chemin de la photo, ou null si aucune ne correspond
 */
export function photoProduit(produit) {
  const mots = normaliser(produit?.nom).split(/[^a-z]+/);
  const trouve = PHOTOS.find((p) => p.motsCles.some((m) => mots.includes(m)));
  return trouve ? `/produits/${trouve.fichier}` : null;
}

/** Icône de secours, selon la catégorie. */
export function iconeCategorie(categorie) {
  return categorie === 'Céréales'     ? '🌾' :
         categorie === 'Légumineuses' ? '🫘' :
         categorie === 'Oléagineux'   ? '🥜' :
         categorie === 'Légumes'      ? '🥬' :
         categorie === 'Fruits'       ? '🍊' :
         categorie === 'Tubercules'   ? '🍠' : '🌱';
}
