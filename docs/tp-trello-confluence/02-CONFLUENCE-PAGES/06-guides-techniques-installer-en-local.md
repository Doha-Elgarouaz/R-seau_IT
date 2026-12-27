# Installer le projet en local

> **Dans Confluence :** créer cette page sous **Guides techniques**.
> **Éléments Confluence à insérer :**
> - En haut : macro `/sommaire` (Table of contents)
> - Prérequis : panneau `/info`
> - Commandes : blocs `/code` (langage `Bash`)
> - Secrets : panneau `/avertissement`
> - Erreurs courantes : bloc dépliable `/développer` (`Expand`)

---

## Prérequis *(panneau `/info`)*

- **Git** 2.40+
- **Docker** et **Docker Compose** (recommandé pour lancer toute la stack avec PostgreSQL 16)
- *Optionnel (hors Docker)* : **Java 21**, **Node.js 20+**

## 1. Cloner le dépôt

```bash
git clone https://github.com/Doha-Elgarouaz/R-seau_IT.git
cd R-seau_IT
```

## 2. Configurer les variables d'environnement *(optionnel en local)*

Si vous souhaitez activer un fournisseur LLM externe (Gemini ou OpenAI), définissez les variables dans un fichier `.env` local (par défaut, le mode `local` fonctionne sans clé API) :

```bash
LLM_PROVIDER=local
JWT_SECRET=votre-cle-secrete-longue
```

> **Avertissement *(panneau `/avertissement`)* :** Ne jamais committer le fichier `.env` ni aucune clé API (`GEMINI_API_KEY`, `OPENAI_API_KEY`, `JWT_SECRET`). Ils sont ignorés par `.gitignore`.

## 3. Lancer toute l'application avec Docker Compose

```bash
docker compose up --build -d
```

## 4. Vérifier que les services fonctionnent

- **Interface web (React)** : `http://localhost:5173`
- **API (Spring Boot)** : `http://localhost:8080`
- **Swagger UI** : `http://localhost:8080/swagger-ui.html`

Comptes de démonstration (`DataSeeder`) :
- `candidat@itnet.ma` / `password123` (`CANDIDAT`)
- `recruteur@itnet.ma` / `password123` (`RESP_ENTREPRISE`)
- `admin@itnet.ma` / `password123` (`ADMIN`)

## 5. Lancer les tests back-end

```bash
cd backend
./mvnw test
```

*(Sous Windows PowerShell : `.\mvnw.cmd test`)*

## Problèmes fréquents *(bloc dépliable `/développer`)*

- **Le port `5432`, `8080` ou `5173` est déjà utilisé** : arrêtez le processus local qui occupe le port ou modifiez le mapping dans `docker-compose.yml`.
- **PostgreSQL n'est pas prêt au démarrage du back-end** : vérifiez l'état du conteneur avec `docker compose ps` et attendez le statut `healthy` de `itnetwork-postgres`.
- **Erreur `JAVA_HOME` en lancement hors Docker (Windows)** : exécutez `$env:JAVA_HOME="C:\Program Files\Java\jdk-21"` avant `.\mvnw.cmd spring-boot:run`.
