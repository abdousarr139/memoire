-- =====================================================================
-- V1 — Schéma initial AgriDistrib
--
-- Ce script remplace la génération automatique du schéma par Hibernate
-- (ddl-auto: update) : Flyway crée désormais le schéma de façon
-- versionnée et reproductible, Hibernate se contente de le valider
-- (ddl-auto: validate) au démarrage.
--
-- L'ordre des tables suit les dépendances de clés étrangères.
-- Les types ENUM Postgres ci-dessous DOIVENT rester synchronisés avec
-- les enums Java correspondants (com.agridistrib.entity.enums.*).
-- =====================================================================

-- ---------------------------------------------------------------------
-- Types énumérés Postgres (colonnes avec columnDefinition dans les entités)
-- ---------------------------------------------------------------------
CREATE TYPE role_utilisateur AS ENUM ('ADMIN', 'AGRICULTEUR', 'DISTRIBUTEUR', 'ACHETEUR');
CREATE TYPE statut_produit   AS ENUM ('DISPONIBLE', 'EPUISE', 'SUSPENDU', 'ARCHIVE');
CREATE TYPE type_intrant     AS ENUM ('ENGRAIS', 'SEMENCE', 'PESTICIDE', 'MATERIEL');
CREATE TYPE methode_paiement AS ENUM ('WAVE', 'ORANGE_MONEY', 'FREE_MONEY', 'CARTE_BANCAIRE', 'ESPECES');
CREATE TYPE statut_paiement  AS ENUM ('EN_ATTENTE', 'REUSSI', 'ECHOUE', 'REMBOURSE');

-- ---------------------------------------------------------------------
-- utilisateurs (table centrale d'authentification)
-- ---------------------------------------------------------------------
CREATE TABLE utilisateurs (
    id            UUID PRIMARY KEY,
    nom           VARCHAR(100)  NOT NULL,
    prenom        VARCHAR(100)  NOT NULL,
    email         VARCHAR(150)  NOT NULL,
    telephone     VARCHAR(20)   NOT NULL,
    mot_de_passe  VARCHAR(255)  NOT NULL,
    region        VARCHAR(100),
    role          role_utilisateur NOT NULL,
    actif         BOOLEAN       NOT NULL DEFAULT true,
    created_at    TIMESTAMP     NOT NULL DEFAULT now(),
    updated_at    TIMESTAMP,
    CONSTRAINT uk_utilisateur_email     UNIQUE (email),
    CONSTRAINT uk_utilisateur_telephone UNIQUE (telephone)
);

-- ---------------------------------------------------------------------
-- agriculteurs
-- ---------------------------------------------------------------------
CREATE TABLE agriculteurs (
    id                   UUID PRIMARY KEY,
    utilisateur_id       UUID NOT NULL,
    nin                  VARCHAR(20),
    superficie_ha        NUMERIC(8,2),
    type_culture         VARCHAR(200),
    statut_verification  VARCHAR(30) NOT NULL DEFAULT 'EN_ATTENTE',
    created_at           TIMESTAMP NOT NULL DEFAULT now(),
    CONSTRAINT uk_agriculteur_utilisateur UNIQUE (utilisateur_id),
    CONSTRAINT fk_agriculteur_utilisateur FOREIGN KEY (utilisateur_id) REFERENCES utilisateurs (id)
);

-- ---------------------------------------------------------------------
-- distributeurs
-- ---------------------------------------------------------------------
CREATE TABLE distributeurs (
    id             UUID PRIMARY KEY,
    utilisateur_id UUID NOT NULL,
    code_agence    VARCHAR(20) NOT NULL,
    zone_couverte  VARCHAR(300),
    CONSTRAINT uk_distributeur_utilisateur UNIQUE (utilisateur_id),
    CONSTRAINT uk_distributeur_code_agence UNIQUE (code_agence),
    CONSTRAINT fk_distributeur_utilisateur FOREIGN KEY (utilisateur_id) REFERENCES utilisateurs (id)
);

-- ---------------------------------------------------------------------
-- intrants (référentiel)
-- ---------------------------------------------------------------------
CREATE TABLE intrants (
    id                  UUID PRIMARY KEY,
    nom                 VARCHAR(150) NOT NULL,
    type                type_intrant NOT NULL,
    unite               VARCHAR(30)  NOT NULL,
    description         TEXT,
    prix_subventionne   NUMERIC(12,2)
);

-- ---------------------------------------------------------------------
-- produits_agricoles (marketplace)
-- ---------------------------------------------------------------------
CREATE TABLE produits_agricoles (
    id                   UUID PRIMARY KEY,
    agriculteur_id       UUID NOT NULL,
    nom                  VARCHAR(150) NOT NULL,
    categorie            VARCHAR(80)  NOT NULL,
    prix_unitaire        NUMERIC(12,2) NOT NULL,
    unite                VARCHAR(30)  NOT NULL,
    quantite_disponible  NUMERIC(12,3) NOT NULL,
    description          TEXT,
    statut               statut_produit NOT NULL DEFAULT 'DISPONIBLE',
    date_publication     TIMESTAMP NOT NULL DEFAULT now(),
    CONSTRAINT fk_produit_agriculteur FOREIGN KEY (agriculteur_id) REFERENCES agriculteurs (id)
);

CREATE INDEX idx_produit_statut     ON produits_agricoles (statut);
CREATE INDEX idx_produit_categorie  ON produits_agricoles (categorie);
CREATE INDEX idx_produit_agriculteur ON produits_agricoles (agriculteur_id);

-- ---------------------------------------------------------------------
-- quotas
-- ---------------------------------------------------------------------
CREATE TABLE quotas (
    id                 UUID PRIMARY KEY,
    agriculteur_id     UUID NOT NULL,
    intrant_id         UUID NOT NULL,
    saison             VARCHAR(30) NOT NULL,
    quantite_allouee   NUMERIC(10,2) NOT NULL,
    quantite_recue     NUMERIC(10,2) DEFAULT 0,
    statut             VARCHAR(30) NOT NULL DEFAULT 'ATTRIBUE',
    date_attribution   TIMESTAMP,
    CONSTRAINT fk_quota_agriculteur FOREIGN KEY (agriculteur_id) REFERENCES agriculteurs (id),
    CONSTRAINT fk_quota_intrant     FOREIGN KEY (intrant_id) REFERENCES intrants (id),
    -- Un seul quota par (agriculteur, intrant, saison) — cf. QuotaService.attribuer()
    CONSTRAINT uk_quota_agriculteur_intrant_saison UNIQUE (agriculteur_id, intrant_id, saison)
);

CREATE INDEX idx_quota_agriculteur ON quotas (agriculteur_id);
CREATE INDEX idx_quota_saison      ON quotas (saison);

-- ---------------------------------------------------------------------
-- distributions (traçabilité des livraisons)
-- ---------------------------------------------------------------------
CREATE TABLE distributions (
    id                    UUID PRIMARY KEY,
    quota_id              UUID NOT NULL,
    distributeur_id       UUID NOT NULL,
    quantite_distribuee   NUMERIC(12,3) NOT NULL,
    date_distribution     TIMESTAMP NOT NULL,
    reference             VARCHAR(50),
    observations          TEXT,
    CONSTRAINT fk_distribution_quota        FOREIGN KEY (quota_id) REFERENCES quotas (id),
    CONSTRAINT fk_distribution_distributeur FOREIGN KEY (distributeur_id) REFERENCES distributeurs (id)
);

CREATE INDEX idx_distribution_quota        ON distributions (quota_id);
CREATE INDEX idx_distribution_distributeur ON distributions (distributeur_id);
-- Référence de bon de livraison unique quand renseignée — cf. DistributionService.enregistrer()
CREATE UNIQUE INDEX uk_distribution_reference ON distributions (reference) WHERE reference IS NOT NULL;

-- ---------------------------------------------------------------------
-- stocks
-- ---------------------------------------------------------------------
CREATE TABLE stocks (
    id                       UUID PRIMARY KEY,
    distributeur_id          UUID NOT NULL,
    intrant_id               UUID NOT NULL,
    quantite_disponible      NUMERIC(12,3) NOT NULL,
    quantite_initiale        NUMERIC(12,3) NOT NULL,
    date_approvisionnement   TIMESTAMP NOT NULL DEFAULT now(),
    CONSTRAINT uk_stock_distributeur_intrant UNIQUE (distributeur_id, intrant_id),
    CONSTRAINT fk_stock_distributeur FOREIGN KEY (distributeur_id) REFERENCES distributeurs (id),
    CONSTRAINT fk_stock_intrant      FOREIGN KEY (intrant_id) REFERENCES intrants (id)
);

-- ---------------------------------------------------------------------
-- commandes (marketplace)
-- ---------------------------------------------------------------------
CREATE TABLE commandes (
    id                  UUID PRIMARY KEY,
    acheteur_id         UUID NOT NULL,
    statut              VARCHAR(30) NOT NULL DEFAULT 'EN_ATTENTE',
    montant_total       NUMERIC(12,2),
    adresse_livraison   VARCHAR(300),
    date_commande       TIMESTAMP NOT NULL DEFAULT now(),
    CONSTRAINT fk_commande_acheteur FOREIGN KEY (acheteur_id) REFERENCES utilisateurs (id)
);

CREATE INDEX idx_commande_acheteur ON commandes (acheteur_id);
CREATE INDEX idx_commande_statut   ON commandes (statut);

-- ---------------------------------------------------------------------
-- lignes_commande
-- ---------------------------------------------------------------------
CREATE TABLE lignes_commande (
    id             UUID PRIMARY KEY,
    commande_id    UUID NOT NULL,
    produit_id     UUID NOT NULL,
    quantite       NUMERIC(12,3) NOT NULL,
    prix_unitaire  NUMERIC(12,2) NOT NULL,
    sous_total     NUMERIC(14,2) NOT NULL,
    CONSTRAINT fk_ligne_commande FOREIGN KEY (commande_id) REFERENCES commandes (id),
    CONSTRAINT fk_ligne_produit  FOREIGN KEY (produit_id) REFERENCES produits_agricoles (id)
);

CREATE INDEX idx_ligne_commande_commande ON lignes_commande (commande_id);
CREATE INDEX idx_ligne_commande_produit  ON lignes_commande (produit_id);

-- ---------------------------------------------------------------------
-- paiements
-- ---------------------------------------------------------------------
CREATE TABLE paiements (
    id                       UUID PRIMARY KEY,
    commande_id              UUID NOT NULL,
    montant                  NUMERIC(14,2) NOT NULL,
    methode                  methode_paiement NOT NULL,
    statut                   statut_paiement  NOT NULL DEFAULT 'EN_ATTENTE',
    reference_transaction    VARCHAR(100),
    date_paiement            TIMESTAMP,
    CONSTRAINT uk_paiement_commande    UNIQUE (commande_id),
    CONSTRAINT uk_paiement_reference   UNIQUE (reference_transaction),
    CONSTRAINT fk_paiement_commande    FOREIGN KEY (commande_id) REFERENCES commandes (id)
);
