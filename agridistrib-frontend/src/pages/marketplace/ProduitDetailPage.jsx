/**
 * ProduitDetailPage.jsx — Fiche détail produit + formulaire de commande.
 */

import { useState } from 'react';
import { useParams, useNavigate } from 'react-router-dom';
import { useQuery, useMutation, useQueryClient } from '@tanstack/react-query';
import { ShoppingCart, MapPin, ArrowLeft, User } from 'lucide-react';
import toast from 'react-hot-toast';

import Spinner from '@/components/ui/Spinner';
import Button from '@/components/ui/Button';
import Badge from '@/components/ui/Badge';
import Input from '@/components/ui/Input';
import useAuth from '@/hooks/useAuth';
import { produitApi, commandeApi } from '@/api/index';
import { formatMonnaie, formatQuantite, formatDate, formatNomComplet } from '@/utils/formatters';
import { BADGE_VARIANT_PRODUIT, LABELS_STATUT_PRODUIT } from '@/utils/constants';
import { photoProduit } from '@/utils/imagesProduits';

function ProduitDetailPage() {
  const { id }             = useParams();
  const navigate           = useNavigate();
  const { isAuthenticated, isAcheteur } = useAuth();
  const queryClient        = useQueryClient();

  const [quantite, setQuantite] = useState(1);
  const [adresse, setAdresse]   = useState('');

  // Charger le produit
  const { data: produit, isLoading } = useQuery({
    queryKey: ['produit', id],
    queryFn:  () => produitApi.getById(id),
  });

  // Mutation : passer commande
  const commandeMutation = useMutation({
    mutationFn: () => commandeApi.creer({
      adresseLivraison: adresse,
      lignes: [{ produitId: id, quantite: parseFloat(quantite) }],
    }),
    onSuccess: (commande) => {
      queryClient.invalidateQueries({ queryKey: ['catalogue'] });
      toast.success('Commande passée avec succès !');
      navigate(`/commandes/${commande.id}`);
    },
    onError: (err) => {
      toast.error(err?.response?.data?.message || 'Erreur lors de la commande');
    },
  });

  if (isLoading) {
    return <div className="flex items-center justify-center h-64"><Spinner size="lg" /></div>;
  }

  if (!produit) {
    return (
      <div className="text-center py-16">
        <p className="text-gray-500">Produit introuvable.</p>
        <Button variant="secondary" className="mt-4" onClick={() => navigate('/marketplace')}>
          Retour au catalogue
        </Button>
      </div>
    );
  }

  const total = produit.prixUnitaire * parseFloat(quantite || 0);

  return (
    <div className="max-w-4xl mx-auto space-y-6">

      {/* Retour */}
      <button
        onClick={() => navigate('/marketplace')}
        className="flex items-center gap-2 text-sm text-gray-500 hover:text-gray-900 transition-colors"
      >
        <ArrowLeft size={16} />
        Retour au catalogue
      </button>

      <div className="grid grid-cols-1 lg:grid-cols-3 gap-6">

        {/* ---- Infos produit (2/3) ---- */}
        <div className="lg:col-span-2 space-y-4">
          <div className="card overflow-hidden">
            {photoProduit(produit) && (
              <img src={photoProduit(produit)} alt={produit.nom} className="w-full h-64 object-cover" />
            )}
          <div className="p-6">

            {/* Catégorie + statut */}
            <div className="flex items-center gap-2 mb-3">
              <Badge variant="success">{produit.categorie}</Badge>
              <Badge variant={BADGE_VARIANT_PRODUIT[produit.statut]}>
                {LABELS_STATUT_PRODUIT[produit.statut]}
              </Badge>
            </div>

            {/* Titre */}
            <h1 className="text-xl font-semibold text-gray-900 mb-2">{produit.nom}</h1>

            {/* Vendeur */}
            <div className="flex items-center gap-2 text-sm text-gray-500 mb-4">
              <User size={14} />
              <span>{produit.agriculteurNom}</span>
              {produit.region && (
                <>
                  <span>·</span>
                  <MapPin size={14} />
                  <span>{produit.region}</span>
                </>
              )}
            </div>

            {/* Description */}
            {produit.description && (
              <p className="text-gray-700 text-sm leading-relaxed">{produit.description}</p>
            )}

            {/* Méta-infos */}
            <div className="grid grid-cols-2 gap-4 mt-5 pt-5 border-t border-gray-100">
              <div>
                <p className="text-xs text-gray-400 uppercase tracking-wider mb-1">Prix unitaire</p>
                <p className="text-lg font-bold text-gray-900">
                  {formatMonnaie(produit.prixUnitaire)} / {produit.unite}
                </p>
              </div>
              <div>
                <p className="text-xs text-gray-400 uppercase tracking-wider mb-1">Disponible</p>
                <p className="text-lg font-bold text-primary-700">
                  {formatQuantite(produit.quantiteDisponible, produit.unite)}
                </p>
              </div>
              <div>
                <p className="text-xs text-gray-400 uppercase tracking-wider mb-1">Publié le</p>
                <p className="text-sm text-gray-700">{formatDate(produit.datePublication)}</p>
              </div>
            </div>
          </div>
          </div>
        </div>

        {/* ---- Formulaire de commande (1/3) ---- */}
        <div className="card p-5 h-fit">
          <h2 className="text-sm font-semibold text-gray-900 mb-4">Passer une commande</h2>

          {!isAuthenticated ? (
            <div className="text-center py-4">
              <p className="text-sm text-gray-500 mb-3">Connectez-vous pour commander</p>
              <Button
                className="w-full"
                onClick={() => navigate('/login', { state: { from: `/marketplace/${id}` } })}
              >
                Se connecter
              </Button>
            </div>
          ) : !isAcheteur ? (
            <div className="alert-info text-sm">
              La commande est réservée aux comptes acheteurs de la marketplace.
            </div>
          ) : produit.statut !== 'DISPONIBLE' ? (
            <div className="alert-warning text-sm">
              Ce produit n'est plus disponible à la commande.
            </div>
          ) : (
            <div className="space-y-4">
              {/* Quantité */}
              <Input
                label={`Quantité (${produit.unite})`}
                type="number"
                min="0.001"
                step="0.001"
                max={produit.quantiteDisponible}
                value={quantite}
                onChange={(e) => setQuantite(e.target.value)}
                hint={`Max : ${formatQuantite(produit.quantiteDisponible, produit.unite)}`}
              />

              {/* Adresse */}
              <div>
                <label className="form-label">Adresse de livraison <span className="text-red-500">*</span></label>
                <textarea
                  className="form-input resize-none"
                  rows={3}
                  placeholder="Votre adresse complète..."
                  value={adresse}
                  onChange={(e) => setAdresse(e.target.value)}
                />
              </div>

              {/* Récapitulatif */}
              {quantite > 0 && (
                <div className="p-3 rounded-xl bg-gray-50 border border-gray-200">
                  <div className="flex justify-between text-sm">
                    <span className="text-gray-600">{quantite} {produit.unite} × {formatMonnaie(produit.prixUnitaire)}</span>
                    <span className="font-bold text-gray-900">{formatMonnaie(total)}</span>
                  </div>
                </div>
              )}

              <Button
                className="w-full"
                icon={<ShoppingCart size={15} />}
                loading={commandeMutation.isPending}
                disabled={!quantite || !adresse || parseFloat(quantite) > produit.quantiteDisponible}
                onClick={() => commandeMutation.mutate()}
              >
                Commander
              </Button>
            </div>
          )}
        </div>
      </div>
    </div>
  );
}

export default ProduitDetailPage;
