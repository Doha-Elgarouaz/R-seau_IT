# Workflow Git & Collaboration — IT-Network

Ce guide formalise la stratégie de gestion de versions du projet **IT-Network** selon les bonnes pratiques Git : *une branche par fonctionnalité, et on supprime après le merge !*

## 1. Branches d'environnement

```text
feature/*  ──►  dev  ──►  qualification  ──►  prod (main)
```

| Branche | Rôle |
| :--- | :--- |
| `feature/<nom>` | Développement isolé d'une fonctionnalité ou d'un correctif (créée depuis `dev`) |
| `dev` | Intégration continue des fonctionnalités validées |
| `qualification` | Recette, tests de validation avant mise en production |
| `prod` / `main` | Version stable prête pour la production (aucun push direct) |

## 2. Cycle de travail d'une fonctionnalité

```bash
# 1. Partir d'un dev à jour
git switch dev
git pull origin dev

# 2. Créer une branche dédiée
git switch -c feature/nom-fonctionnalite

# 3. Développer et faire des commits atomiques
git status
git add <fichiers>
git commit -m "Ajoute <fonctionnalité>"

# 4. Pousser la branche
git push -u origin feature/nom-fonctionnalite

# 5. Ouvrir une Pull Request vers dev (revue + CI verte)

# 6. Après fusion, nettoyer la branche locale et distante
git switch dev
git pull origin dev
git branch -d feature/nom-fonctionnalite
```

> Utiliser `git branch -D <branche>` uniquement pour forcer la suppression d'une branche non fusionnée.

## 3. Commandes utiles

| Action | Commande |
| :--- | :--- |
| Lister les branches | `git branch` |
| Changer de branche | `git switch <branche>` (ou `git checkout <branche>`) |
| Créer et basculer | `git switch -c <branche>` (ou `git checkout -b <branche>`) |
| Récupérer sans fusionner | `git fetch` |
| Fusionner une branche | `git merge <branche>` |
| Rebase (uniquement sur branche locale non partagée) | `git rebase <branche>` |
| Voir l'historique graphique | `git log --oneline --graph --all` |
| Annuler un commit déjà partagé | `git revert <hash>` |
| Abandonner une fusion en conflit | `git merge --abort` |

## 4. Résoudre un conflit de fusion

1. Identifier les fichiers en conflit avec `git status`.
2. Ouvrir chaque fichier, arbitrer entre `<<<<<<< HEAD` et `>>>>>>> <branche>`, puis supprimer les marqueurs.
3. Marquer comme résolu : `git add <fichier>`.
4. Finaliser la fusion : `git commit`.

## 5. Règles d'or

- **Commits atomiques** : un commit = une modification cohérente.
- **Messages explicites** : titre court à l'impératif (ex. `Corrige la validation des candidatures`).
- **Ne jamais réécrire l'historique partagé** : pas de `--amend`, `reset` ou `rebase` sur des commits déjà poussés.
- **Rien de secret ni de généré** : tout passe par `.gitignore` (`.env`, `backend/target/`, `frontend/node_modules/`, etc.).
- **Protéger `main` et `prod`** : toute modification passe par une Pull Request et un pipeline CI vert.
