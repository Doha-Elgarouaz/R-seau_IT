# TP « Écrire de bons Dockerfiles » — Appliqué à IT-Network

Ce document montre comment chaque bonne pratique du TP **Écrire de bons Dockerfiles** (Pr. Imane Chlioui) est appliquée dans [backend/Dockerfile](../backend/Dockerfile) et [frontend/Dockerfile](../frontend/Dockerfile).

## 1. Instructions clés intégrées

| Bonne pratique du TP | `backend/Dockerfile` | `frontend/Dockerfile` |
| :--- | :--- | :--- |
| **Multi-stage build** | `maven:3.9-eclipse-temurin-21` → `eclipse-temurin:21-jre-alpine` | `node:20-alpine` → `nginx:1.27-alpine` |
| **`ARG`** (construction) | `JAVA_VERSION=21`, `APP_VERSION=1.0.0` | `NODE_VERSION=20-alpine`, `NGINX_VERSION=1.27-alpine`, `APP_VERSION=1.0.0` |
| **`ENV`** (exécution) | `SPRING_PROFILES_ACTIVE=prod`, `JAVA_OPTS=""` | Hérité de `nginx:1.27-alpine` |
| **`LABEL`** (métadonnées OCI) | `title`, `description`, `version`, `source` | `title`, `description`, `version`, `source` |
| **Ordre des instructions (cache)** | `pom.xml` + `mvn dependency:go-offline` avant `COPY src` | `package*.json` + `npm ci` avant `COPY . .` |
| **Un seul `RUN` combiné** | `addgroup && adduser && mkdir && chown` | — |
| **`.dockerignore` complet** | Exclut `.git`, `target/`, `uploads/`, `logs/`, `.env*`, `Dockerfile*`, `.dockerignore` | Exclut `.git`, `node_modules/`, `dist/`, `logs/`, `.env*`, `Dockerfile*`, `.dockerignore` |
| **`USER` non root** | `USER appuser` | — |
| **`HEALTHCHECK`** | `wget -qO- http://localhost:8080/actuator/health` | `wget -qO- http://localhost:80/` |
| **Forme exec (JSON)** | `ENTRYPOINT ["sh", "-c", "exec java $JAVA_OPTS -jar app.jar"]` | `CMD ["nginx", "-g", "daemon off;"]` |

> **Vérifier les métadonnées (`LABEL`) :**
> ```powershell
> docker build --build-arg APP_VERSION=1.0.0 -t itnetwork-frontend:1.0.0 ./frontend
> docker image inspect --format "{{.Config.Labels}}" itnetwork-frontend:1.0.0
> ```

## 2. Réponses aux questions du TP (Exercice 1, page 2)

1. **Pourquoi le conteneur `nginx` démarre-t-il même sans `CMD` ni `ENTRYPOINT` dans un Dockerfile dérivé ?**
   Parce qu'il **hérite** du `CMD` et de l'`ENTRYPOINT` définis dans l'image parente `nginx:alpine` (visible avec `docker history nginx:alpine` ou `docker image inspect`).
2. **Si l'on supprime `EXPOSE 80` et qu'on lance avec `-p 8080:80`, le site reste-t-il accessible ? Quel est le rôle d'`EXPOSE` ?**
   **Oui**, le site reste accessible. `EXPOSE` est uniquement **documentaire** : il indique le port écouté par l'application dans le conteneur mais ne publie rien sur la machine hôte. C'est l'option `-p hôte:conteneur` du `docker run` (ou `ports:` dans `docker-compose.yml`) qui expose réellement le port.

## 3. Différence rapide : `ARG` vs `ENV` et `CMD` vs `ENTRYPOINT`

- **`ARG`** : disponible **uniquement pendant `docker build`** (`--build-arg`). Ex. : `APP_VERSION`, `JAVA_VERSION`.
- **`ENV`** : conservée dans l'image et **disponible dans le conteneur** (`docker run -e`). Ex. : `SPRING_PROFILES_ACTIVE`.
- **`CMD` seul** : remplacé entièrement si on passe un argument après le nom de l'image.
- **`ENTRYPOINT` + `CMD`** : les arguments au `docker run` remplacent `CMD` et s'ajoutent à `ENTRYPOINT`.
- **Forme exec (`["cmd", "arg"]`)** : évite le wrapper `/bin/sh -c`, ce qui permet au processus principal de recevoir `SIGTERM` directement lors d'un `docker stop`.
