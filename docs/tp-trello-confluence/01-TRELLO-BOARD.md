# Partie 1 — Tableau Trello prêt à créer (IT-Network)

Ce fichier contient tout le contenu prêt à copier-coller dans **Trello** pour répondre à 100 % aux consignes du TP de Pr. Imane Chlioui, adapté à votre projet réel **IT-Network** (`R-seau_IT`).

## 1. Espace de travail & Tableau

- **Espace de travail** : `IT-Network – Équipe [N]`
  - **Type** : Ingénierie / Informatique
  - **Description** : `Projet fil rouge DevOps — Plateforme de réseau professionnel dédiée à l'IT (PFA 5DSIM)`
  - **Membres à inviter** : coéquipiers + enseignante (`Pr. Imane Chlioui`)
- **Tableau (board)** : `IT-Network – Sprint 1`
  - **Visibilité** : **Espace de travail** *(ne jamais mettre en Public)*

## 2. Les 5 listes (colonnes) — de gauche à droite

1. `Backlog`
2. `À faire (Sprint)`
3. `En cours`
4. `En revue`
5. `Terminé`

## 3. Les 5 étiquettes (couleurs exactes du TP)

| Étiquette | Couleur |
| :--- | :--- |
| `Front` | Bleu |
| `Back` | Orange |
| `Bug` | Rouge |
| `Doc` | Vert olive |
| `DevOps` | Violet |

## 4. Cartes (User Stories) à créer dans `Backlog` puis répartir

| # | Titre de la carte | Liste cible | Étiquettes | User story (à coller dans la description) |
| :-: | :--- | :--- | :--- | :--- |
| 1 | `Créer un compte utilisateur` | `À faire (Sprint)` | `Front`, `Back` | En tant que candidat ou recruteur, je veux créer un compte avec mon e-mail et un mot de passe afin d'accéder à la plateforme IT-Network. |
| 2 | `Se connecter (JWT)` | `En revue` | `Front`, `Back` | En tant qu'utilisateur inscrit, je veux me connecter afin d'accéder à mon espace selon mon rôle (`CANDIDAT`, `RESP_ENTREPRISE`, `ADMIN`). |
| 3 | `Publier et consulter des offres IT` | `À faire (Sprint)` | `Front`, `Back` | En tant que recruteur (`RESP_ENTREPRISE`), je veux publier des offres de stage/emploi afin que les candidats puissent les filtrer et postuler. |
| 4 | `Postuler à une offre avec CV PDF` | `En cours` | `Back` | En tant que candidat, je veux soumettre ma candidature sur une offre ouverte avec mon CV afin de suivre son statut (`EN_ATTENTE`, `ACCEPTEE`, `REFUSEE`). |
| 5 | `Analyse et matching LLM anonymisé` | `Backlog` | `Back` | En tant que recruteur, je veux un score de matching via `AdaptateurLLM` avec anonymisation des données personnelles (emails/téléphones) afin d'évaluer rapidement les profils. |
| 6 | `Salons de discussion temps réel (WebSocket)` | `Backlog` | `Front`, `Back` | En tant qu'utilisateur, je veux échanger dans des salons de discussion en temps réel afin de réseauter avec la communauté IT. |
| 7 | `Configurer le dépôt Git et les branches` | `Terminé` | `DevOps` | En tant qu'équipe, nous voulons un dépôt avec les branches `feature/* → dev → qualification → prod` et une CI GitHub Actions afin de collaborer sans écraser le travail des autres. |
| 8 | `Rédiger le README et le guide d'installation` | `Terminé` | `Doc` | En tant que nouveau développeur, je veux un `README.md` et un guide Confluence clairs afin d'installer le projet en moins de 15 minutes. |

### Exemple complet d'une carte enrichie (`Se connecter (JWT)`)

À coller dans la **Description** :

```markdown
En tant qu'utilisateur inscrit, je veux me connecter afin d'accéder à mon espace selon mon rôle (`CANDIDAT`, `RESP_ENTREPRISE`, `ADMIN`).

# Critères d'acceptation
- Connexion via `/api/auth/login` avec e-mail et mot de passe chiffré (BCrypt)
- Retour d'un token JWT signé et expiration gérée
- Message d'erreur explicite si les identifiants sont invalides
- Contrôle d'accès RBAC respecté sur les routes protégées

# Documentation liée (Confluence)
- Exigences produit : [coller le lien Confluence ici]
```

- **Checklist** nommée `Définition de terminé` :
  - [ ] Code relu en pull request
  - [ ] Tests unitaires passent
  - [ ] Documentation mise à jour
- **Date d'échéance** : dans 7 jours (fin du sprint)
- **Commentaire** : `@[prénom] peux-tu valider les critères d'acceptation ?` puis `PR ouverte vers dev` lors du passage en `En revue`

> Pour les autres cartes, ajoutez au minimum : description + étiquettes + checklist `Définition de terminé`.

## 5. Règles d'automatisation (Butler)

Menu du tableau → **Automatisation → Règles → Créer une règle** :

1. **Règle 1 (obligatoire)**
   - **Déclencheur** : quand une carte est déplacée dans la liste `Terminé`
   - **Actions** :
     - marquer la date d'échéance comme terminée
     - cocher tous les éléments de la checklist
2. **Règle 2 (bonus)**
   - **Déclencheur** : quand une carte est ajoutée à la liste `En cours`
   - **Action** : ajouter le membre qui a déplacé la carte

## 6. Power-Ups à activer

- **Calendrier** : affiche les cartes à échéance sur un calendrier mensuel
- **GitHub** : relie les branches, commits et PR de `Doha-Elgarouaz/R-seau_IT`
- **Confluence** : attache les pages Confluence directement aux cartes

## 7. Carte de synthèse — Bug en production (Partie 4.1)

- **Titre** : `[BUG] Double candidature possible sur une offre fermée ou déjà postulée`
- **Liste** : en haut de `À faire (Sprint)` *(puis la faire avancer jusqu'à `Terminé` après liaison avec le post-mortem Confluence)*
- **Étiquette** : `Bug` (rouge)
- **Échéance** : **+48 heures**
- **Membre** : assigner à un développeur back-end
- **Description** :

```markdown
# Contexte
Un candidat peut soumettre plusieurs candidatures identiques sur la même offre ou sur une offre déjà clôturée.

# Étapes pour reproduire
1. Se connecter en tant que `candidat@itnet.ma`
2. Ouvrir une offre clôturée (ou déjà postulée)
3. Envoyer deux requêtes `POST /api/candidatures` successives

# Résultat attendu
La deuxième requête (ou la requête sur offre clôturée) est rejetée avec une erreur métier explicite (`BusinessException`, HTTP 400/409).

# Résultat obtenu
La candidature est enregistrée sans blocage.

# Lien Confluence
- Post-mortem : [coller le lien de la page Confluence ici]
```
