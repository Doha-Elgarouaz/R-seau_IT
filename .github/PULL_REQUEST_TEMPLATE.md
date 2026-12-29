## Description
<!-- Expliquez brièvement le changement et le pourquoi -->

## Type de modification
- [ ] Nouvelle fonctionnalité (`feature/*`)
- [ ] Correction de bug (`fix/*`)
- [ ] Documentation / Configuration / CI

## Flux de branches
- [ ] `feature/*` → `dev`
- [ ] `dev` → `qualification`
- [ ] `qualification` → `prod` (ou `main`)

## Bonnes pratiques vérifiées
- [ ] Commits atomiques avec messages clairs à l'impératif
- [ ] Aucun secret ni fichier généré inclus (`.env`, `target/`, `node_modules/`, etc.)
- [ ] Pipeline CI vert (tests back-end + build front-end)
- [ ] Branche de fonctionnalité supprimée après la fusion (`git branch -d`)
