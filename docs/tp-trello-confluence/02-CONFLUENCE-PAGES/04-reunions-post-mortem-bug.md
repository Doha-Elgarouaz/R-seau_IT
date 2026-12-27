# Post-mortem — Double candidature sur une offre fermée

> **Dans Confluence :** créer cette page sous **Réunions** (exercice de synthèse Partie 4.1).
> **Lien Trello :** `[Coller le lien de la carte BUG ici]`

## Résumé de l'incident

Un utilisateur a signalé qu'il pouvait soumettre une seconde candidature sur une même offre (ou sur une offre déjà clôturée). Cette analyse est factuelle : l'objectif est d'identifier la cause technique et d'empêcher la récurrence.

## Chronologie

| Heure | Événement |
| :--- | :--- |
| T+00h | Signalement du bug par un testeur sur l'environnement `qualification`. |
| T+02h | Création de la carte `[BUG]` étiquetée rouge en haut de `À faire (Sprint)` avec échéance 48h. |
| T+06h | Reproduction locale via `POST /api/candidatures` et isolation de la cause. |
| T+18h | Ouverture de la PR sur une branche `fix/candidature-unicite` et passage en `En revue`. |
| T+24h | Validation en revue de code, fusion dans `dev`, ajout des tests automatisés et clôture. |

## Cause probable

1. Absence de contrainte unique en base de données sur le couple `(candidat_id, offre_id)`.
2. Vérification applicative de `Offre.estOuverte()` non doublée d'une transaction atomique / contrainte SQL face aux requêtes concurrentes.

## Correction apportée

- Validation systématique de `Offre.estOuverte()` dans `CandidatureService` avec levée de `BusinessException`.
- Ajout d'une contrainte d'unicité `(candidat_id, offre_id)` au niveau JPA / PostgreSQL.
- Gestion propre du code HTTP d'erreur dans `GlobalExceptionHandler`.

## Actions préventives

- [ ] Ajouter un test unitaire et d'intégration (MockMvc) vérifiant le rejet d'une double candidature et d'une candidature sur offre clôturée — `@DevBack` `//2026-12-30`
- [ ] Vérifier que la CI GitHub Actions exécute systématiquement ce test à chaque PR — `@DevOps` `//2026-12-30`
- [ ] Ajouter un point « Contraintes d'unicité et d'état » à la revue de code — `@ScrumMaster` `//2026-12-31`
