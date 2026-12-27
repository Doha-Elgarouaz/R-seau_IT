# 2026-12-27 · Sprint planning

> **Dans Confluence :** créer cette page sous **Réunions** avec le modèle *Notes de réunion (Meeting notes)*.

## Informations

- **Date** : `2026-12-27`
- **Participants** : `@Membre1` (PO), `@Membre2` (Scrum Master), `@Membre3` (Dev), `@Membre4` (Rédacteur)

## Ordre du jour

1. Priorisation du backlog **IT-Network** dans Trello.
2. Sélection des cartes engagées pour le Sprint 1.
3. Répartition des tâches et rappel du workflow Git (`feature/* → dev → qualification → prod`).
4. Mise en place de la documentation Confluence.

## Décisions prises

- **Cartes retenues pour le Sprint 1 (`À faire (Sprint)`)** :
  - `Créer un compte utilisateur`
  - `Se connecter (JWT)`
  - `Publier et consulter des offres IT`
  - `Postuler à une offre avec CV PDF`
  - `Configurer le dépôt Git et les branches` *(déjà terminée)*
  - `Rédiger le README et le guide d'installation` *(déjà terminée)*
- **Cartes laissées dans le `Backlog`** :
  - `Analyse et matching LLM anonymisé`
  - `Salons de discussion temps réel (WebSocket)`
- **Règle de fusion** : aucune modification directe sur `main` ni `prod` ; toute évolution passe par une branche `feature/*`, une PR et une CI verte.

## Tâches *(dans Confluence, utiliser `[]`, `@nom` et `//date`)*

- [ ] `@Membre1` Finaliser la validation des critères d'acceptation de `Se connecter (JWT)` — `//2026-12-29`
- [ ] `@Membre2` Inviter les coéquipiers et l'enseignante sur Trello et Confluence — `//2026-12-28`
- [ ] `@Membre3` Tester le guide `Installer le projet en local` sur un poste vierge — `//2026-12-30`
- [ ] `@Membre4` Mettre à jour les liens croisés Trello ↔ Confluence — `//2026-12-30`
