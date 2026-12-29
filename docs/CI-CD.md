# Guide CI/CD, Maven & Azure Pipelines — IT-Network

Ce guide relie les concepts du cours **Automatisation du pipeline CI/CD** (Pr. Imane Chlioui) à l'implémentation réelle du projet **IT-Network** (`R-seau_IT`).

## 1. Coordonnées Maven du back-end (`backend/pom.xml`)

- **`groupId`** : `ma.emsi.pfa`
- **`artifactId`** : `it-network-backend`
- **`version`** : `1.0.0` (artefact produit : `backend/target/it-network-backend-1.0.0.jar`)
- **Java** : `21` (parent `spring-boot-starter-parent:3.3.4`)
- **Maven Wrapper** : `backend/mvnw` / `backend/mvnw.cmd` (garantit la même version de Maven partout)

### Cycle de vie Maven & commandes

```powershell
cd backend
.\mvnw.cmd -B -ntp clean verify    # En CI : mode batch, sans barre de téléchargement
.\mvnw.cmd test                    # Compile + tests unitaires (Surefire)
.\mvnw.cmd package                 # Produit le JAR dans target/
.\mvnw.cmd dependency:tree         # Visualiser les dépendances transitives
```

## 2. Front-end (`frontend/package.json`)

```powershell
cd frontend
npm ci           # En CI : installe exactement les versions de package-lock.json
npm run build    # Vérification TypeScript + build Vite dans dist/
```

## 3. Pipelines intégrés dans le dépôt

| Plateforme | Fichier | Contenu |
| :--- | :--- | :--- |
| **GitHub Actions** | [.github/workflows/ci.yml](../.github/workflows/ci.yml) | `./mvnw -B -ntp clean verify` + publication des rapports JUnit & JAR ; `npm ci && npm run build` + artefact `dist` ; build Docker & `docker compose config -q`. |
| **Azure Pipelines** | [azure-pipelines.yml](../azure-pipelines.yml) | Multi-stages : `Build` (`Cache@2`, `Maven@4`, `publishJUnitResults`, `PublishPipelineArtifact@1`, `NodeTool@0`), `Docker` (build + validation Compose + bloc `Docker@2` prêt pour Docker Hub), `DeployQualification` et `DeployProduction` (jobs `deployment` avec `environment` et `condition` sur `Build.SourceBranch`). |

## 4. Comparaison rapide des plateformes

- **GitHub Actions** : `.github/workflows/ci.yml` (`on` → `jobs` → `steps`, `uses: actions/setup-java@v4`).
- **Azure Pipelines** : `azure-pipelines.yml` (`trigger`/`pr` → `stages` → `jobs` → `steps`, `task: Maven@4`, `Cache@2`, `PublishPipelineArtifact@1`).
- **GitLab CI** : `.gitlab-ci.yml` (`stages` → jobs dans une image Docker, `artifacts:reports:junit`).
- **Jenkins** : `Jenkinsfile` (syntaxe Groovy déclarative, serveur auto-hébergé).

## 5. Règles d'or CI/CD respectées

1. **Mode batch** : `-B -ntp` sur Maven.
2. **Cache du dépôt local** : `~/.m2/repository` (`cache: maven` / `Cache@2`).
3. **`verify` plutôt que `install`** en CI.
4. **Build reproductible** : `mvnw` et `npm ci` (`package-lock.json`).
5. **Artefacts publiés** : rapports Surefire XML, JAR unique, `dist/`.
6. **Déploiement protégé** : condition sur `Build.SourceBranch` (jamais sur une PR) et zéro secret en clair.
