// =====================================================================
// Données de démonstration d'AgriDistribution (celles des captures du mémoire).
//
// Le script passe uniquement par l'API : il applique donc toutes les règles
// métier (quotas, stocks, commandes, paiements) comme un vrai utilisateur.
// À lancer une seule fois, sur une base neuve, application démarrée :
//
//   node scripts/donnees-demo.js
//
// Variables facultatives :
//   AGRI_API        URL de l'API          (défaut : http://localhost:8080/api)
//   ADMIN_EMAIL     compte administrateur (défaut : admin@agridistrib.sn)
//   ADMIN_MDP       son mot de passe      (défaut : Demo@2026)
//
// Tous les comptes créés ont le mot de passe Demo@2026.
// Node.js 20 ou plus récent est requis (fetch intégré).
// =====================================================================
const API = process.env.AGRI_API || 'http://localhost:8080/api';
const ADMIN_EMAIL = process.env.ADMIN_EMAIL || 'admin@agridistrib.sn';
const ADMIN_MDP = process.env.ADMIN_MDP || 'Demo@2026';
const MDP = 'Demo@2026';

class Session {
  constructor(nom) { this.nom = nom; this.cookies = {}; }
  async req(method, path, body) {
    const headers = { 'Content-Type': 'application/json' };
    const c = Object.entries(this.cookies).map(([k, v]) => `${k}=${v}`).join('; ');
    if (c) headers.Cookie = c;
    const res = await fetch(API + path, { method, headers, body: body ? JSON.stringify(body) : undefined });
    for (const sc of res.headers.getSetCookie()) {
      const [kv] = sc.split(';'); const i = kv.indexOf('=');
      this.cookies[kv.slice(0, i)] = kv.slice(i + 1);
    }
    const txt = await res.text();
    let data; try { data = JSON.parse(txt); } catch { data = txt; }
    if (!res.ok) throw new Error(`${this.nom} ${method} ${path} -> ${res.status} ${txt.slice(0, 300)}`);
    return data;
  }
  login(email, mdp = MDP) { return this.req('POST', '/auth/login', { email, motDePasse: mdp }); }
}
const q = o => '?' + new URLSearchParams(o).toString();
const SAISON = '2025-HIVERNAGE';

(async () => {
  const admin = new Session('admin');
  await admin.login(ADMIN_EMAIL, ADMIN_MDP);

  // --- Intrants ---
  const intrants = {};
  for (const i of [
    { nom: 'Urée 46 %', type: 'ENGRAIS', unite: 'sac de 50 kg', description: 'Engrais azoté pour céréales', prixSubventionne: 7500 },
    { nom: 'NPK 15-15-15', type: 'ENGRAIS', unite: 'sac de 50 kg', description: 'Engrais complet de fond', prixSubventionne: 8000 },
    { nom: "Semences d'arachide certifiées", type: 'SEMENCE', unite: 'kg', description: 'Variété Fleur 11', prixSubventionne: 350 },
    { nom: 'Semences de mil Souna 3', type: 'SEMENCE', unite: 'kg', description: 'Variété à cycle court', prixSubventionne: 300 },
  ]) intrants[i.nom] = await admin.req('POST', '/intrants', i);

  // --- Agriculteurs (Aminata Sow reste en attente de vérification) ---
  const agriculteurs = [
    { nom: 'Diop', prenom: 'Moussa', email: 'moussa.diop@demo.sn', telephone: '771234501', region: 'Kaolack', nin: '1751199000123', superficieHa: 4.5, typeCulture: 'Arachide, mil', verifier: true },
    { nom: 'Ndiaye', prenom: 'Fatou', email: 'fatou.ndiaye@demo.sn', telephone: '772345602', region: 'Thiès', nin: '2761988000456', superficieHa: 2.0, typeCulture: 'Maraîchage, oignon', verifier: true },
    { nom: 'Fall', prenom: 'Ibrahima', email: 'ibrahima.fall@demo.sn', telephone: '773456703', region: 'Saint-Louis', nin: '1782001000789', superficieHa: 6.0, typeCulture: 'Riz', verifier: true },
    { nom: 'Sow', prenom: 'Aminata', email: 'aminata.sow@demo.sn', telephone: '774567804', region: 'Kolda', nin: '2791995000321', superficieHa: 3.2, typeCulture: 'Maïs, arachide', verifier: false },
  ];
  for (const a of agriculteurs) {
    const s = new Session(a.prenom);
    await s.req('POST', '/auth/register', { nom: a.nom, prenom: a.prenom, email: a.email, telephone: a.telephone, motDePasse: MDP, role: 'AGRICULTEUR', region: a.region });
    await s.login(a.email);
    a.profil = await s.req('POST', '/agriculteurs', { nin: a.nin, superficieHa: a.superficieHa, typeCulture: a.typeCulture });
    a.session = s;
    if (a.verifier) await admin.req('PATCH', `/agriculteurs/${a.profil.id}/verifier` + q({ statut: 'VERIFIE' }));
  }

  // --- Distributeur (créé par l'administrateur) ---
  await admin.req('POST', '/admin/users/distributeur', { nom: 'Ba', prenom: 'Ousmane', email: 'ousmane.ba@demo.sn', telephone: '775678905', motDePasse: MDP, role: 'DISTRIBUTEUR', region: 'Kaolack' });
  const dist = new Session('distributeur');
  await dist.login('ousmane.ba@demo.sn');
  const profilDist = await dist.req('POST', '/distributeurs', { codeAgence: 'KL-001', zoneCouverte: 'Kaolack, Nioro du Rip, Guinguinéo' });

  // --- Approvisionnement du distributeur ---
  for (const [nom, qte] of [['Urée 46 %', 400], ['NPK 15-15-15', 300], ["Semences d'arachide certifiées", 2000], ['Semences de mil Souna 3', 40]])
    await admin.req('POST', '/stocks/approvisionner' + q({ distributeurId: profilDist.id, intrantId: intrants[nom].id, quantite: qte }));

  // --- Quotas ---
  const quotas = [];
  for (const [a, nom, qte] of [[0, 'Urée 46 %', 10], [0, "Semences d'arachide certifiées", 150], [1, 'NPK 15-15-15', 6], [2, 'Urée 46 %', 12], [2, 'Semences de mil Souna 3', 30]])
    quotas.push(await admin.req('POST', '/quotas', { agriculteurId: agriculteurs[a].profil.id, intrantId: intrants[nom].id, quantiteAllouee: qte, saison: SAISON }));

  // --- Distributions ---
  const jour = d => `2025-07-${String(d).padStart(2, '0')}T09:30:00`;
  await dist.req('POST', '/distributions', { quotaId: quotas[0].id, quantiteDistribuee: 10, dateDistribution: jour(3), reference: 'BL-2026-0001', observations: 'Remis en totalité' });
  await dist.req('POST', '/distributions', { quotaId: quotas[1].id, quantiteDistribuee: 100, dateDistribution: jour(5), reference: 'BL-2026-0002', observations: 'Premier lot' });
  await dist.req('POST', '/distributions', { quotaId: quotas[2].id, quantiteDistribuee: 6, dateDistribution: jour(8), reference: 'BL-2026-0003', observations: '' });
  await dist.req('POST', '/distributions', { quotaId: quotas[4].id, quantiteDistribuee: 20, dateDistribution: jour(10), reference: 'BL-2026-0004', observations: 'Reste à livrer : 10 kg' });

  // --- Produits de la marketplace ---
  const produits = [];
  for (const [a, p] of [
    [0, { nom: 'Arachide décortiquée', categorie: 'Oléagineux', prixUnitaire: 650, unite: 'kg', quantiteDisponible: 800, description: 'Récolte 2025, triée et séchée, origine Kaolack.' }],
    [0, { nom: 'Mil Souna', categorie: 'Céréales', prixUnitaire: 300, unite: 'kg', quantiteDisponible: 1200, description: 'Mil local, idéal pour le thiéré et le lakh.' }],
    [1, { nom: 'Oignon violet de Galmi', categorie: 'Légumes', prixUnitaire: 450, unite: 'kg', quantiteDisponible: 600, description: 'Oignons des Niayes, bonne conservation.' }],
    [1, { nom: 'Piment frais', categorie: 'Épices', prixUnitaire: 1200, unite: 'kg', quantiteDisponible: 80, description: 'Piment fort cueilli à la commande.' }],
    [2, { nom: 'Riz paddy de la vallée', categorie: 'Céréales', prixUnitaire: 250, unite: 'kg', quantiteDisponible: 3000, description: 'Riz de la vallée du fleuve Sénégal.' }],
    [2, { nom: 'Patate douce', categorie: 'Tubercules', prixUnitaire: 400, unite: 'kg', quantiteDisponible: 500, description: 'Patate douce à chair orange.' }],
  ]) produits.push(await agriculteurs[a].session.req('POST', '/produits', p));

  // --- Acheteuse, commandes et paiements ---
  const acheteur = new Session('acheteur');
  await acheteur.req('POST', '/auth/register', { nom: 'Gueye', prenom: 'Awa', email: 'awa.gueye@demo.sn', telephone: '776789006', motDePasse: MDP, role: 'ACHETEUR', region: 'Dakar' });
  await acheteur.login('awa.gueye@demo.sn');
  // Commande 1 : payée par Wave puis mise en livraison par le vendeur
  const c1 = await acheteur.req('POST', '/commandes', { adresseLivraison: 'Sacré-Cœur 3, Villa 45, Dakar', lignes: [{ produitId: produits[0].id, quantite: 25 }, { produitId: produits[1].id, quantite: 50 }] });
  const p1 = await acheteur.req('POST', '/paiements' + q({ commandeId: c1.id, methode: 'WAVE' }));
  await acheteur.req('PATCH', `/paiements/${p1.id}/confirmer` + q({ reference: 'WAVE-TXN-8F3K29' }));
  await agriculteurs[0].session.req('PATCH', `/commandes/${c1.id}/statut` + q({ statut: 'EN_LIVRAISON' }));
  // Commande 2 : en attente de paiement
  const c2 = await acheteur.req('POST', '/commandes', { adresseLivraison: 'Marché Castors, Dakar', lignes: [{ produitId: produits[2].id, quantite: 40 }] });
  // Commande 3 : payée par Orange Money (confirmée)
  const c3 = await acheteur.req('POST', '/commandes', { adresseLivraison: 'Liberté 6, Dakar', lignes: [{ produitId: produits[4].id, quantite: 100 }] });
  const p3 = await acheteur.req('POST', '/paiements' + q({ commandeId: c3.id, methode: 'ORANGE_MONEY' }));
  await acheteur.req('PATCH', `/paiements/${p3.id}/confirmer` + q({ reference: 'OM-2026-55120' }));

  console.log(JSON.stringify({ commande_en_attente: c2.id, commande_livraison: c1.id, commande_confirmee: c3.id, produit: produits[0].id }));
  console.error(`Données créées : ${Object.keys(intrants).length} intrants, ${agriculteurs.length} agriculteurs, 1 distributeur, ${quotas.length} quotas, 4 distributions, ${produits.length} produits, 3 commandes.`);
})().catch(e => { console.error('ÉCHEC :', e.message); process.exit(1); });
