/**
 * useDebounce.js — Retarde la mise à jour d'une valeur.
 *
 * Essentiel pour la recherche : évite d'envoyer une requête API
 * à chaque frappe clavier. On attend que l'utilisateur arrête
 * de taper pendant `delay` ms avant de lancer la recherche.
 *
 * Exemple : frappe "ara" → attend 300ms → envoie UNE requête
 * Sans debounce : "a", "ar", "ara" → 3 requêtes inutiles
 *
 * UTILISATION :
 *   const [search, setSearch] = useState('');
 *   const debouncedSearch = useDebounce(search, 300);
 *   // debouncedSearch ne change que 300ms après le dernier changement de search
 *
 * @param {*} value Valeur à débouncer
 * @param {number} delay Délai en millisecondes (défaut: 300ms)
 * @returns {*} Valeur débouncée
 */
import { useState, useEffect } from 'react';

export function useDebounce(value, delay = 300) {
  const [debouncedValue, setDebouncedValue] = useState(value);

  useEffect(() => {
    // Démarrer un timer qui met à jour la valeur après `delay` ms
    const timer = setTimeout(() => {
      setDebouncedValue(value);
    }, delay);

    // Nettoyer le timer si `value` change avant la fin du délai
    // Cela annule la mise à jour précédente → recommence le timer
    return () => clearTimeout(timer);
  }, [value, delay]);

  return debouncedValue;
}

/**
 * usePagination.js — Gestion de la pagination Spring Boot.
 *
 * Spring Boot retourne des objets Page<T> :
 * { content: [...], totalPages, number, size, totalElements }
 *
 * Ce hook gère le numéro de page, la taille, et le tri
 * de façon cohérente dans toutes les pages listées.
 *
 * UTILISATION :
 *   const { page, size, sort, setPage, setSort, paginationParams } = usePagination();
 *   const { data } = useQuery(['agriculteurs', paginationParams], () =>
 *     agriculteurApi.getAll(paginationParams)
 *   );
 *
 * @param {object} [options]
 * @param {number} [options.defaultSize=20]
 * @param {string} [options.defaultSort='createdAt,desc']
 */
export function usePagination({
  defaultSize = 20,
  defaultSort = 'createdAt,desc',
} = {}) {
  const [page, setPage]   = useState(0); // Spring Boot commence à 0
  const [size, setSize]   = useState(defaultSize);
  const [sort, setSort]   = useState(defaultSort);

  // Revenir à la page 0 quand on change la taille ou le tri
  function handleSetSize(newSize) {
    setSize(newSize);
    setPage(0);
  }

  function handleSetSort(newSort) {
    setSort(newSort);
    setPage(0);
  }

  return {
    page,
    size,
    sort,
    setPage,
    setSize: handleSetSize,
    setSort: handleSetSort,
    // Objet prêt à passer en params Axios
    paginationParams: { page, size, sort },
  };
}
