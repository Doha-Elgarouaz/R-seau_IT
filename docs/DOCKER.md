# Guide Docker & Docker Compose — IT-Network

Ce guide applique les bonnes pratiques de conteneurisation du cours **Docker** (Pr. Imane Chlioui) au projet **IT-Network** (`R-seau_IT`).

## 1. Architecture conteneurisée

```text
                réseau bridge : itnetwork-net
┌─────────────────────────────────────────────────────────────┐
│  itnetwork-frontend  ──►  itnetwork-backend  ──►  postgres  │
│  (nginx:1.27-alpine)      (eclipse-temurin:21)   (pg 16)    │
│  hôte 5173 → 80           hôte 8080 → 8080        5432      │
└─────────────────────────────────────────────────────────────┘
        │                            │                  │
        │                    volume: uploads_data   volume: postgres_data
```

- **Images multi-stage** : la compilation (Maven / Node) est séparée de l'image finale légère (`eclipse-temurin:21-jre-alpine`, `nginx:1.27-alpine`).
- **`.dockerignore`** : présent dans `backend/` et `frontend/` pour exclure `.git`, `target/`, `node_modules/`, `dist/` et les fichiers `.env`.
- **Sécurité** : le conteneur `backend` s'exécute avec un **utilisateur non root** (`appuser`).
- **Persistance** : volumes nommés `postgres_data` et `uploads_data`.
- **Réseau dédié** : `itnetwork-net` (DNS interne Docker : le back-end joint la base à `postgres:5432`).
- **Variables d'environnement** : modèle fourni dans `.env.example` (ne jamais committer `.env`).

## 2. Démarrer avec Docker Compose

```bash
# Optionnel : personnaliser la configuration locale
cp .env.example .env

# Construire et lancer en arrière-plan
docker compose up --build -d

# Vérifier l'état des services
docker compose ps

# Suivre les journaux
docker compose logs -f

# Arrêter et supprimer les conteneurs (les volumes sont conservés)
docker compose down
```

Accès locaux :
- Interface web : `http://localhost:5173`
- API : `http://localhost:8080`
- Swagger UI : `http://localhost:8080/swagger-ui.html`

## 3. Commandes Docker utiles au quotidien

| Action | Commande |
| :--- | :--- |
| Lister les conteneurs en cours (`-a` pour tous) | `docker ps` / `docker ps -a` |
| Voir les journaux d'un service | `docker logs -f itnetwork-backend` |
| Ouvrir un shell dans un conteneur | `docker exec -it itnetwork-backend sh` |
| Voir l'utilisation CPU / RAM | `docker stats` |
| Inspecter les couches d'une image | `docker history itnetwork-backend:ci` |
| Vérifier l'espace disque Docker | `docker system df` |
| Nettoyer les ressources inutilisées | `docker system prune` |

## 4. Partager les images sur Docker Hub

```bash
# 1. Se connecter (évite la limite anonyme de 100 pulls / 6h)
docker login

# 2. Construire et taguer avec son identifiant Docker Hub
docker build -t <votre-id>/itnetwork-backend:1.0.0 ./backend
docker build -t <votre-id>/itnetwork-frontend:1.0.0 ./frontend

# 3. Pousser sur le registre
docker push <votre-id>/itnetwork-backend:1.0.0
docker push <votre-id>/itnetwork-frontend:1.0.0

# 4. Récupérer sur une autre machine
docker pull <votre-id>/itnetwork-backend:1.0.0
docker pull <votre-id>/itnetwork-frontend:1.0.0
```

> **En production :** toujours utiliser un **tag précis** (ex. `:1.0.0`) plutôt que `:latest`, et ne jamais placer de secret dans une image.

Pour un script automatisé de publication et le pas-à-pas complet du TP (exercices 1 à 20 + tableau des erreurs fréquentes), voir [TP-DOCKER-HUB.md](TP-DOCKER-HUB.md) et [scripts/docker-hub-publish.ps1](../scripts/docker-hub-publish.ps1).
