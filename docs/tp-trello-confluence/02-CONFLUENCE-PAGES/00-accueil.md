# Accueil — IT-Network (Espace `ITNET`)

> **Paramètres Confluence à configurer :**
> - Site : `itnetwork-equipeN.atlassian.net`
> - Nom de l'espace : `IT-Network`
> - Clé : `ITNET`
> - Arborescence des pages à créer sous cet accueil :
>   - `Spécifications` → `Exigences produit`, `User stories du sprint 1`
>   - `Architecture` → `Schéma de la base de données`
>   - `Réunions` → `2026-12-27 · Sprint planning`, `Post-mortem — Double candidature`
>   - `Décisions` → `Choix de la base de données`
>   - `Guides techniques` → `Installer le projet en local`

---

## Présentation du projet

**IT-Network** est une plateforme de réseau professionnel dédiée au secteur IT, réalisée dans le cadre du Projet de Fin d'Année (EMSI Maarif — 5DSIM G3). Elle permet aux candidats, recruteurs (`RESP_ENTREPRISE`) et administrateurs de gérer des publications, des offres IT, des candidatures avec matching LLM anonymisé et des salons de discussion en temps réel (WebSocket).

## Équipe & Rôles

| Membre | Rôle | Responsabilité |
| :--- | :--- | :--- |
| `[Nom 1]` | Product Owner | Rédige les user stories, fixe les priorités du backlog |
| `[Nom 2]` | Scrum Master | Crée Trello et Confluence, anime la planification |
| `[Nom 3]` | Développeur | Prend en charge les cartes, rédige les guides techniques |
| `[Nom 4]` | Rédacteur (tournant) | Rédige les comptes rendus de réunion dans Confluence |

## Liens utiles *(dans Confluence, taper `/info`)*

- **Dépôt GitHub** : `https://github.com/Doha-Elgarouaz/R-seau_IT`
- **Tableau Trello** : `[Coller l'URL du tableau Trello — Smart Link intégré]`
- **Workflow Git** : `feature/* → dev → qualification → prod (main)`

## Nos règles de fonctionnement *(Partie 3, Étape 3)*

- Chaque carte Trello de type *user story* pointe vers sa page de spécification dans Confluence.
- Une carte ne passe dans **Terminé** que si la documentation concernée est à jour (élément de la checklist *Définition de terminé*).
- Chaque réunion donne lieu à un compte rendu daté dans Confluence, avec des tâches assignées (`@` et `//`).
- Toute décision technique structurante fait l'objet d'une page dans la section **Décisions**.

## Pages enfants *(dans Confluence, taper `/enfants`)*

*(La macro `/children` listera automatiquement les 5 sections de l'espace.)*
