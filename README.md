# AgriDistribution

Plateforme web de gestion transparente de la distribution des intrants agricoles subventionnés (engrais, semences) et de commercialisation des produits agricoles au Sénégal.

Projet de fin de cycle, Licence en Génie Logiciel, ISI.

## Fonctionnalités

- Inscription des agriculteurs (NIN) et validation de leur dossier par l'administration
- Attribution de quotas d'intrants par saison et suivi des quantités reçues
- Approvisionnement des distributeurs, gestion des stocks et alertes de stock critique
- Enregistrement de chaque distribution, rattachée au quota et au bon de livraison
- Marketplace : publication de produits, commandes, paiement (Wave, Orange Money, Free Money, carte, espèces)
- Tableaux de bord et rapports statistiques

Quatre rôles : administrateur, agriculteur, distributeur et acheteur.

## Technologies

| Partie | Technologies |
|---|---|
| Backend | Java 17, Spring Boot 3.2, Spring Security (JWT en cookies httpOnly), Spring Data JPA, Flyway |
| Base de données | PostgreSQL 15 |
| Frontend | React 18, Vite 5, React Router 6, TanStack Query 5, Zustand, Tailwind CSS 3, Recharts |
| Déploiement | Docker, Docker Compose, Nginx |

## Lancer le projet avec Docker

```bash
cp .env.example .env      # puis renseigner les mots de passe et JWT_SECRET
docker compose up -d --build
```

L'application est alors servie par Nginx ; la documentation de l'API est disponible sur `/swagger-ui/`.

## Lancer en développement

Backend (PostgreSQL local requis, secrets lus dans `.env`) :

```bash
cd agridistrib-backend
./mvnw spring-boot:run
```

Frontend :

```bash
cd agridistrib-frontend
npm install
npm run dev
```

## Tests

```bash
cd agridistrib-backend
./mvnw test
```

## Structure

```
agridistrib-backend/    API REST Spring Boot (contrôleurs, services, repositories, migrations Flyway)
agridistrib-frontend/   Application React (pages par rôle, appels API, composants)
docker-compose.yml      PostgreSQL, Redis, backend et frontend
```
