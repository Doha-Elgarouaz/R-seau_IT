# TP Docker — Commandes de base et partage sur Docker Hub (IT-Network)

Guide pratique couvrant l'ensemble des exercices du TP **Docker : commandes de base et partage sur Docker Hub** (Pr. Imane Chlioui), appliqué au projet **IT-Network** (`R-seau_IT`).

---

## Partie 1 — Premiers pas (Exercices 1 & 2)

```powershell
# Vérifier le client ET le démon (Server)
docker version
docker info

# Premier conteneur de test (contact démon → pull → create/run → sortie)
docker run hello-world
```

---

## Partie 2 — Les images (Exercices 3 & 4)

```powershell
# Rechercher et télécharger
docker search nginx
docker pull nginx:1.27-alpine
docker pull nginx:latest

# Lister les images locales
docker images

# Inspecter les métadonnées (Cmd, ExposedPorts, Env) et les couches
docker image inspect nginx:1.27-alpine
docker history nginx:1.27-alpine

# Supprimer la variante inutile
docker rmi nginx:latest
```

---

## Partie 3 — Les conteneurs (Exercices 5 à 9)

```powershell
# Conteneur interactif supprimé à la sortie (-i interactif, -t terminal, --rm suppression)
docker run -it --rm ubuntu:24.04 bash

# Conteneur en arrière-plan avec mapping de port (hôte:conteneur)
docker run -d --name web -p 8080:80 nginx:1.27-alpine
docker ps

# Observer logs et ressources
docker logs -f web
docker stats

# Entrer dans un conteneur en cours d'exécution (docker exec ≠ docker run)
docker exec -it web sh
# Exemple : echo "<h1>Bonjour depuis IT-Network</h1>" > /usr/share/nginx/html/index.html

# Cycle de vie
docker stop web
docker ps -a
docker start web
docker rm -f web
```

---

## Partie 4 — Volumes et réseaux (Exercices 10 & 11)

```powershell
# Constater qu'un conteneur est éphémère
docker run --name essai alpine sh -c "echo important > /donnee.txt"
docker rm essai
docker run --rm alpine cat /donnee.txt   # No such file or directory

# Conserver les données avec un volume nommé
docker volume create donnees
docker run --rm -v donnees:/data alpine sh -c "echo important > /data/note.txt"
docker run --rm -v donnees:/data alpine cat /data/note.txt

docker volume ls
docker volume inspect donnees
```

Dans **IT-Network**, ce mécanisme est utilisé dans `docker-compose.yml` avec les volumes nommés `postgres_data` et `uploads_data` et le réseau bridge `itnetwork-net`.

---

## Partie 6 — Partager sur Docker Hub (Exercices 16, 17 & 19)

### Méthode automatisée (recommandée pour IT-Network)

Un script PowerShell prêt à l'emploi est fourni : [scripts/docker-hub-publish.ps1](../scripts/docker-hub-publish.ps1).

```powershell
# Prévisualiser les commandes sans exécuter (-DryRun)
.\scripts\docker-hub-publish.ps1 -DockerHubUser "<votre-id>" -Tag "1.0.0" -DryRun

# Construire, taguer et pousser les deux images du projet
.\scripts\docker-hub-publish.ps1 -DockerHubUser "<votre-id>" -Tag "1.0.0"
```

### Méthode manuelle (étapes du TP)

1. Créer un compte gratuit sur **hub.docker.com** et un **Personal access token** nommé `tp-devops` (*Read & Write*).
2. Se connecter avec le jeton en guise de mot de passe :
   ```powershell
   docker login -u <votre-id>
   ```
3. Construire, étiqueter et pousser les images :
   ```powershell
   docker build -t <votre-id>/itnetwork-backend:1.0.0 ./backend
   docker build -t <votre-id>/itnetwork-frontend:1.0.0 ./frontend
   docker push <votre-id>/itnetwork-backend:1.0.0
   docker push <votre-id>/itnetwork-frontend:1.0.0
   ```
4. Capturer un conteneur modifié (exercice 17) :
   ```powershell
   docker commit -m "Page personnalisée" web <votre-id>/nginx-perso:1.0
   docker push <votre-id>/nginx-perso:1.0
   ```
5. Récupérer l'image d'un binôme (exercice 19) :
   ```powershell
   docker rm -f voisin-web
   docker pull <id-binome>/itnetwork-frontend:1.0.0
   docker run -d --name voisin-web -p 8083:80 <id-binome>/itnetwork-frontend:1.0.0
   ```

---

## Partie 7 — Nettoyage (Exercice 20)

```powershell
docker ps -a
docker rm -f web voisin-web
docker volume rm donnees
docker system df
docker system prune
```

---

## Annexes — Erreurs fréquentes

| Message | Cause et solution |
| :--- | :--- |
| `Cannot connect to the Docker daemon` | Démarrer Docker Desktop (ou `sudo systemctl start docker` sous Linux). |
| `permission denied ... docker.sock` | Ajouter l'utilisateur au groupe `docker`, puis rouvrir la session. |
| `port is already allocated` | Le port hôte est occupé : changer le port gauche dans `-p H:C`. |
| `Conflict. The container name ... is already in use` | Supprimer le conteneur existant (`docker rm -f <nom>`) ou choisir un autre nom. |
| `toomanyrequests` | Limite anonyme Docker Hub atteinte : exécuter `docker login`. |
| `denied: requested access to the resource is denied` | Non connecté ou préfixe différent de votre identifiant Docker Hub. |
| Page inaccessible (connexion refusée) | Port non publié (`-p` oublié), ordre `hôte:conteneur` inversé ou service lié à `127.0.0.1`. |
