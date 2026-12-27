# Exigences produit

> **Dans Confluence :** créer cette page sous **Spécifications** avec le modèle *Exigences produit (Product requirements)*.
> **Statut (macro `/statut`) :** `EN REVUE` *(passer de `BROUILLON` à `EN REVUE`)*

| Champ | Valeur |
| :--- | :--- |
| **Propriétaire** | `@ProductOwner` |
| **Version cible** | Sprint 1 (`v1.0`) |
| **Statut** | `EN REVUE` |

## Contexte et objectif

Les candidats IT et les recruteurs manquent d'une plateforme unique combinant réseau professionnel, gestion structurée des candidatures et échanges temps réel. **IT-Network** centralise les offres, automatise la présélection via un adaptateur LLM anonymisé (Gemini / OpenAI / fallback local) et sécurise les échanges par JWT et RBAC. Ce document recense les exigences fonctionnelles prioritaires du Sprint 1.

## Tableau des exigences (liées aux cartes Trello)

| ID | Exigence / User story | Description courte | Priorité | Carte Trello |
| :--- | :--- | :--- | :--- | :--- |
| REQ-1 | Créer un compte utilisateur | Inscription candidat ou recruteur avec mot de passe chiffré (BCrypt). | **Must have** | `[lien carte]` |
| REQ-2 | Se connecter (JWT) | Authentification via `/api/auth/login` et contrôle d'accès par rôle (`CANDIDAT`, `RESP_ENTREPRISE`, `ADMIN`). | **Must have** | `[lien carte]` |
| REQ-3 | Publier et consulter des offres IT | CRUD des offres par `RESP_ENTREPRISE`, consultation et filtrage par les candidats. | **Must have** | `[lien carte]` |
| REQ-4 | Postuler à une offre avec CV PDF | Soumission de candidature, extraction de texte PDF (`PdfTextExtractor`) et suivi d'état (`EN_ATTENTE`, `EN_COURS_EXAMEN`, `ACCEPTEE`, `REFUSEE`, `RETIREE`). | **Must have** | `[lien carte]` |
| REQ-5 | Matching LLM anonymisé | Calcul de correspondance via `FournisseurLLM` (pattern *Strategy*) et `AdaptateurLLM` (anonymisation emails/téléphones). | **Should have** | `[lien carte]` |
| REQ-6 | Salons de discussion temps réel | Messagerie temps réel basée sur WebSocket (`RealtimeWebSocketHandler`). | **Should have** | `[lien carte]` |
| REQ-7 | Workflow Git & CI/CD | Branches `feature/* → dev → qualification → prod`, PR obligatoire, CI GitHub Actions. | **Must have** | `[lien carte]` |
| REQ-8 | Documentation d'installation | `README.md` et guide Confluence testable en moins de 15 minutes. | **Nice to have** | `[lien carte]` |
