# Remet la base de démonstration (agridistrib_demo) dans l'état des captures du mémoire.
# À lancer depuis le dossier du projet, Docker Desktop démarré :
#     powershell -ExecutionPolicy Bypass -File scripts\reinitialiser-demo.ps1
# Ne touche pas à l'ancienne base agridistrib_db.

$ErrorActionPreference = 'Stop'
Set-Location (Split-Path $PSScriptRoot -Parent)

function Invoke-Sql([string]$base, [string]$sql) {
    # Les identifiants sont lus dans le conteneur : aucun secret n'apparaît ici.
    $sql | docker compose exec -T postgres sh -c "psql -v ON_ERROR_STOP=1 -q -U `"`$POSTGRES_USER`" -d $base"
    if ($LASTEXITCODE -ne 0) { throw "Échec SQL sur $base" }
}

function Wait-Backend {
    for ($i = 0; $i -lt 60; $i++) {
        $etat = docker inspect -f '{{.State.Health.Status}}' agridistrib-backend 2>$null
        if ($etat -eq 'healthy') { return }
        Start-Sleep -Seconds 3
    }
    throw "Le backend n'a pas démarré (docker compose logs backend)."
}

Write-Host "1/4 Arrêt du backend..."
docker compose stop backend | Out-Null

Write-Host "2/4 Recréation de la base agridistrib_demo..."
Invoke-Sql 'postgres' "DROP DATABASE IF EXISTS agridistrib_demo WITH (FORCE);"
Invoke-Sql 'postgres' "CREATE DATABASE agridistrib_demo;"

Write-Host "3/4 Démarrage du backend (migrations Flyway)..."
docker compose start backend | Out-Null
Wait-Backend
Invoke-Sql 'agridistrib_demo' @"
CREATE EXTENSION IF NOT EXISTS pgcrypto;
UPDATE utilisateurs
   SET mot_de_passe = crypt('Demo@2026', gen_salt('bf', 12)),
       nom = 'Diallo', prenom = 'Mamadou'
 WHERE email = 'admin@agridistrib.sn';
"@

Write-Host "4/4 Chargement des données de démonstration..."
node scripts\donnees-demo.js | Out-Null
if ($LASTEXITCODE -ne 0) { throw "Échec de scripts\donnees-demo.js" }

Write-Host "Terminé : http://localhost  (mot de passe de tous les comptes : Demo@2026)"
