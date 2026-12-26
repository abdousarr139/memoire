-- =====================================================================
-- V4 — Historique des approvisionnements
--
-- Jusqu'ici, un approvisionnement ajoutait la quantité à la ligne de
-- stock sans en garder la trace. Chaque approvisionnement est désormais
-- enregistré : quel stock, quelle quantité, quand et par quel administrateur.
-- =====================================================================

CREATE TABLE approvisionnements (
    id                      UUID           PRIMARY KEY,
    stock_id                UUID           NOT NULL,
    administrateur_id       UUID,
    quantite                NUMERIC(12,3)  NOT NULL,
    date_approvisionnement  TIMESTAMP      NOT NULL DEFAULT now(),
    CONSTRAINT fk_approvisionnement_stock          FOREIGN KEY (stock_id)          REFERENCES stocks (id) ON DELETE CASCADE,
    CONSTRAINT fk_approvisionnement_administrateur FOREIGN KEY (administrateur_id) REFERENCES utilisateurs (id) ON DELETE SET NULL,
    CONSTRAINT ck_approvisionnement_quantite       CHECK (quantite > 0)
);

CREATE INDEX idx_approvisionnement_stock ON approvisionnements (stock_id, date_approvisionnement DESC);

-- Reprise de l'existant : chaque stock déjà présent devient son premier
-- approvisionnement (quantité initiale, date enregistrée sur le stock).
INSERT INTO approvisionnements (id, stock_id, administrateur_id, quantite, date_approvisionnement)
SELECT gen_random_uuid(), s.id, NULL, s.quantite_initiale, s.date_approvisionnement
FROM stocks s
WHERE s.quantite_initiale > 0;
