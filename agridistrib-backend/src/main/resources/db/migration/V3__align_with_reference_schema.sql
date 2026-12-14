-- =====================================================================
-- V3 — Alignement sur le schéma de référence
--
-- Réconciliation avec un schéma Postgres pré-existant (plus mature,
-- avec triggers/checks) découvert sur un environnement local séparé.
-- Les entités JPA ont été corrigées pour matcher ce schéma ; ce script
-- ALTER la base créée par V1 pour obtenir exactement le même résultat,
-- sans perte des données déjà insérées (V1/V2 + tests).
-- =====================================================================

-- ---------------------------------------------------------------------
-- utilisateurs.role / intrants.type / paiements.methode :
-- passent de types ENUM Postgres natifs à VARCHAR(30) simple.
-- (produits_agricoles.statut et paiements.statut restent des enums natifs,
-- déjà conformes au schéma de référence.)
-- ---------------------------------------------------------------------
ALTER TABLE utilisateurs ALTER COLUMN role TYPE VARCHAR(30) USING role::text;
ALTER TABLE intrants     ALTER COLUMN type TYPE VARCHAR(30) USING type::text;
ALTER TABLE paiements    ALTER COLUMN methode TYPE VARCHAR(30) USING methode::text;

DROP TYPE IF EXISTS role_utilisateur;
DROP TYPE IF EXISTS type_intrant;
DROP TYPE IF EXISTS methode_paiement;

-- ---------------------------------------------------------------------
-- agriculteurs : NIN et superficie obligatoires (déjà garanti par
-- AgriculteurRequestDTO côté application), précision élargie.
-- ---------------------------------------------------------------------
ALTER TABLE agriculteurs ALTER COLUMN nin SET NOT NULL;
ALTER TABLE agriculteurs ALTER COLUMN superficie_ha TYPE NUMERIC(10,2);
ALTER TABLE agriculteurs ALTER COLUMN superficie_ha SET NOT NULL;

-- ---------------------------------------------------------------------
-- quotas : précision élargie (12,3), quantite_recue et date_attribution
-- obligatoires. date_attribution est maintenant générée par Hibernate
-- (@CreationTimestamp) — voir Quota.java, qui restait NULL auparavant
-- car aucun code ne la renseignait explicitement.
-- ---------------------------------------------------------------------
UPDATE quotas SET date_attribution = now() WHERE date_attribution IS NULL;
UPDATE quotas SET quantite_recue = 0 WHERE quantite_recue IS NULL;

ALTER TABLE quotas ALTER COLUMN quantite_allouee TYPE NUMERIC(12,3);
ALTER TABLE quotas ALTER COLUMN quantite_recue TYPE NUMERIC(12,3);
ALTER TABLE quotas ALTER COLUMN quantite_recue SET DEFAULT 0;
ALTER TABLE quotas ALTER COLUMN quantite_recue SET NOT NULL;
ALTER TABLE quotas ALTER COLUMN date_attribution SET DEFAULT now();
ALTER TABLE quotas ALTER COLUMN date_attribution SET NOT NULL;

-- ---------------------------------------------------------------------
-- commandes : précision élargie (14,2), montant et adresse obligatoires
-- (déjà garanti par CommandeService/CommandeRequestDTO côté application).
-- ---------------------------------------------------------------------
ALTER TABLE commandes ALTER COLUMN montant_total TYPE NUMERIC(14,2);
ALTER TABLE commandes ALTER COLUMN montant_total SET NOT NULL;
ALTER TABLE commandes ALTER COLUMN adresse_livraison SET NOT NULL;
