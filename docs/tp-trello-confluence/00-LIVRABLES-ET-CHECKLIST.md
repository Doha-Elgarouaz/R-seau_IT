# Livrables & Checklist d'examen — TP Trello & Confluence

Ce document regroupe tout ce qu'il faut présenter au professeur le jour de l'examen pour le TP **Collaborer avec Trello et Confluence** (Pr. Imane Chlioui), appliqué au projet **IT-Network** (`R-seau_IT`).

## 1. Liens à compléter et vérifier

- **Dépôt GitHub** : `https://github.com/Doha-Elgarouaz/R-seau_IT`
- **Tableau Trello** : `[Coller l'URL de votre tableau Trello]` *(enseignante invitée + visibilité Espace de travail)*
- **Espace Confluence** : `[Coller l'URL https://itnetwork-equipeN.atlassian.net/wiki/spaces/ITNET]` *(enseignante invitée)*

## 2. Les 3 captures d'écran demandées (§4.2)

1. Le **tableau Trello** complet (`IT-Network – Sprint 1`) avec les 5 listes, étiquettes, checklists, échéances et membres.
2. L'**arborescence Confluence** (barre latérale ouverte montrant `Spécifications`, `Architecture`, `Réunions`, `Décisions`, `Guides techniques` et leurs pages enfants).
3. La page Confluence **« Installer le projet en local »** (sommaire, panneau Info, blocs de code, panneau Avertissement, section dépliable).

## 3. Réponse à l'encadré « Question » du TP (page 3)

> **Question :** Pourquoi une liste « En revue » distincte de « En cours » ? Quel lien faites-vous avec les pull requests vues dans le cours Git ?

**Réponse :**
Séparer **« En revue »** de **« En cours »** évite de confondre une tâche encore en développement avec une tâche terminée qui attend une validation par un pair. Cela rend les goulots d'étranglement visibles (si plusieurs cartes s'accumulent en revue, l'équipe sait qu'il faut relire avant de démarrer de nouvelles tâches) et garantit la qualité avant de passer en « Terminé ».

Dans le cours Git, cette colonne correspond exactement à l'ouverture d'une **Pull Request (PR) / Merge Request (MR)** : le développeur a fini son code sur sa branche `feature/*`, a poussé ses commits et demande une relecture ainsi que le passage de la pipeline CI avant la fusion dans `dev` (ou `main`) et la suppression de la branche.

## 4. Grille d'évaluation (/20) — Contrôle avant rendu

| Critère | Pts | Fichier de référence dans ce dossier |
| :--- | :-: | :--- |
| Tableau Trello (5 listes, user stories, étiquettes) | 4 | `01-TRELLO-BOARD.md` |
| Cartes enrichies (critères, checklists, échéances, membres) | 3 | `01-TRELLO-BOARD.md` (§4) |
| Automatisation Butler (≥ 1 règle fonctionnelle et justifiée) | 2 | `01-TRELLO-BOARD.md` (§5) |
| Structure Confluence (accueil + arborescence imbriquée) | 3 | `02-CONFLUENCE-PAGES/00-accueil.md` |
| Qualité des pages (exigences, CR, guide, décision) | 4 | `02-CONFLUENCE-PAGES/01..06` |
| Traçabilité (liens croisés Trello ↔ Confluence + règles d'équipe) | 2 | `00-accueil.md` + descriptions cartes |
| Exercice de synthèse (carte BUG + post-mortem factuel) | 2 | `01-TRELLO-BOARD.md` (§7) + `04-reunions-post-mortem-bug.md` |
| **Total** | **20** | |
