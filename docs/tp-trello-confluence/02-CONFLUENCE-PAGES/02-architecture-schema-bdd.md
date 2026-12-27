# Schéma de la base de données & Architecture

> **Dans Confluence :** créer cette page sous **Architecture**.

## Vue d'ensemble de la stack

- **Back-end** : Java 21, Spring Boot 3.3.4, Spring Data JPA, Spring Security (JWT + BCrypt + RBAC), Springdoc OpenAPI (Swagger UI)
- **Front-end** : React 18, TypeScript, Vite, Tailwind CSS
- **Base de données** : PostgreSQL 16 (production / Docker) & H2 (profil dev/test)
- **Temps réel** : WebSocket (`RealtimeWebSocketHandler`)
- **IA / LLM** : `FournisseurLLM` (`GeminiFournisseurLLM`, `OpenAiFournisseurLLM`, `LocalFallbackFournisseurLLM`) encapsulé par `AdaptateurLLM` (anonymisation PII)
- **Conteneurisation** : Docker / Docker Compose (`itnetwork-postgres`, `itnetwork-backend`, `itnetwork-frontend`)

## Principales entités du domaine (JPA)

| Entité | Rôle |
| :--- | :--- |
| `Compte` / `Utilisateur` | Identifiants, rôle (`RoleUtilisateur` : `CANDIDAT`, `RESP_ENTREPRISE`, `ADMIN`), profil |
| `Offre` | Offre de stage ou d'emploi (`TypeOffre`, méthode métier `estOuverte()`) |
| `Candidature` | Lien candidat ↔ offre, machine à états (`StatutCandidature`) |
| `Post` / `Commentaire` | Fil d'actualité et échanges professionnels |
| `Salon` / `AdhesionSalon` / `Message` / `ReceptionMessage` | Salons de discussion et messagerie WebSocket |
| `Evenement` | Événements de la communauté IT |
| `Notification` | Alertes déclenchées par `CandidatureSoumiseEvent` / `NotificationListener` (pattern *Observer*) |
