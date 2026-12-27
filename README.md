# IT-Network — Plateforme de Réseau Professionnel Dédiée à l'IT (PFA 5DSIM)

Application web full-stack réalisée dans le cadre du Projet de Fin d'Année (EMSI Maarif — 5DSIM G3).

## Architecture & Technologies (Tableau 16)

- **Back-end :** Java 21, Spring Boot 3.3.4, Spring Web, Spring Data JPA, Spring Security (JWT + BCrypt + RBAC), Springdoc OpenAPI (Swagger UI)
- **Front-end :** React 18, TypeScript, Vite, Tailwind CSS, Lucide Icons
- **Base de données :** PostgreSQL 16 (production / Docker) & H2 (profil dev/test rapide)
- **Service LLM :** Architecture découplée via l'interface `FournisseurLLM` (pattern *Strategy*) et `AdaptateurLLM` (anonymisation PII + mode dégradé), compatible **Gemini API**, **OpenAI API** et fournisseur **local**
- **Conteneurisation & Tests :** Docker / Docker Compose, JUnit 5, Spring MockMvc

## Patterns GRASP & GoF implémentés

- **Contrôleur** : `AuthController`, `PostController`, `OffreController`, `CandidatureController`, `SalonController`, `ModerationController`
- **Expert en information** : `Offre.estOuverte()`, machine à états dans `Candidature` (`EN_ATTENTE` → `EN_COURS_EXAMEN` → `ACCEPTEE` / `REFUSEE` / `RETIREE`)
- **Repository (DAO)** : Interfaces Spring Data JPA (`PostRepository`, `OffreRepository`, `CandidatureRepository`, `SalonRepository`, etc.)
- **Strategy** : `FournisseurLLM` (`GeminiFournisseurLLM`, `OpenAiFournisseurLLM`, `LocalFallbackFournisseurLLM`)
- **Indirection / Fabrication pure** : `AdaptateurLLM` (filtrage/anonymisation des emails & téléphones + tolérance aux pannes)
- **Observer** : `CandidatureSoumiseEvent` + `NotificationListener`

## Démarrage rapide

### 1. Back-end (profil H2 prêt à l'emploi)
```powershell
cd backend
$env:JAVA_HOME="C:\Program Files\Java\jdk-21"
.\mvnw.cmd spring-boot:run
```
- API : http://localhost:8080
- Swagger UI : http://localhost:8080/swagger-ui.html

### 2. Front-end
```powershell
cd frontend
npm install
npm run dev
```
- Interface web : http://localhost:5173

### 3. Lancer la suite de tests (T1 à T9 du Tableau 18)
```powershell
cd backend
.\mvnw.cmd test
```

### 4. Déploiement complet avec PostgreSQL via Docker Compose
```powershell
docker compose up --build
```

## Comptes de démonstration (DataSeeder)

| Rôle | Email | Mot de passe |
| :--- | :--- | :--- |
| `CANDIDAT` | `candidat@itnet.ma` | `password123` |
| `RESP_ENTREPRISE` | `recruteur@itnet.ma` | `password123` |
| `ADMIN` | `admin@itnet.ma` | `password123` |

## Workflow Git & CI/CD

Le projet suit un flux par branches d'environnement : `feature/*` → `dev` → `qualification` → `prod` (`main`).
Chaque modification passe par une branche dédiée, une Pull Request et la CI GitHub Actions (`.github/workflows/ci.yml`), puis la branche de fonctionnalité est supprimée après fusion.

Voir [CONTRIBUTING.md](CONTRIBUTING.md) pour le détail des commandes et bonnes pratiques.
Voir [docs/DOCKER.md](docs/DOCKER.md) pour l'architecture Docker, les bonnes pratiques appliquées (`.dockerignore`, utilisateur non root, réseau `itnetwork-net`, `.env.example`) et le partage sur Docker Hub.
