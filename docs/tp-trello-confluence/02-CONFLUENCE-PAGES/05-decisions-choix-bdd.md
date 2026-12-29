# Choix de la base de données

> **Dans Confluence :** créer cette page sous **Décisions** avec le modèle *Décision (ou DACI)*.

| Champ | Valeur |
| :--- | :--- |
| **Date** | `2026-12-27` |
| **Statut** | `VALIDÉE` |
| **Personnes impliquées** | `@ProductOwner`, `@ScrumMaster`, `@DevBack` |

## Contexte

**IT-Network** manipule des données fortement relationnelles (utilisateurs, rôles, offres, candidatures avec machine à états, salons, adhésions, messages). Il faut une base fiable en production via Docker Compose et un démarrage rapide pour les tests locaux et la CI.

## Options envisagées

| Option | Avantages | Inconvénients |
| :--- | :--- | :--- |
| **PostgreSQL 16** | Très robuste, respect strict de l'intégrité relationnelle et des contraintes d'unicité, excellente intégration Spring Data JPA et Docker (`postgres:16-alpine`). | Légèrement plus lourd à configurer manuellement hors Docker. |
| **MySQL 8** | Très répandu, bonne performance en lecture, support JPA standard. | Moins avancé que PostgreSQL sur certains types de requêtes, contraintes et fonctionnalités SQL. |
| **MongoDB** | Schéma flexible (NoSQL), pratique pour des documents JSON non structurés. | Inadapté aux relations fortes (`Candidature` ↔ `Offre` ↔ `Utilisateur`, `AdhesionSalon`) et aux transactions multi-entités. |

## Décision retenue

Nous retenons **PostgreSQL 16** comme base de données principale (déployée via `docker-compose.yml` avec healthcheck et volume persistant `postgres_data`), complétée par **H2** pour le profil de développement/test rapide et les tests unitaires/E2E (`./mvnw test`).
