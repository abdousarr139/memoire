-- =====================================================================
-- V2 — Compte ADMIN d'amorçage
--
-- L'inscription publique (POST /api/auth/register) refuse explicitement
-- de créer un compte ADMIN, et la création d'un compte par un admin
-- (POST /api/admin/users/distributeur) nécessite déjà d'être authentifié
-- en tant qu'ADMIN. Sans ce seed, il n'existe donc AUCUN moyen de créer
-- le tout premier compte admin sur une base fraîche.
--
-- Mot de passe : voir le fichier séparé communiqué hors du dépôt
-- (ne jamais committer un mot de passe en clair, seul le hash BCrypt
-- l'est ici). À changer immédiatement après la première connexion.
-- =====================================================================
INSERT INTO utilisateurs (id, nom, prenom, email, telephone, mot_de_passe, region, role, actif, created_at)
VALUES (
    gen_random_uuid(),
    'Admin',
    'AgriDistrib',
    'admin@agridistrib.sn',
    '770000000',
    '$2a$12$K5NsnGQrbRFUpLePgEikCO2yWaba/k29wgOooJmZOElFJ/w5CDrBy',
    'Dakar',
    'ADMIN',
    true,
    now()
);
