package ma.emsi.pfa.itnetwork.ai;

import org.springframework.stereotype.Component;

import java.util.List;
import java.util.stream.Collectors;

/**
 * Implémentation locale / démonstration du fournisseur LLM.
 * Supporte : RESUMER, EXTRAIRE_QUESTIONS, GENERER_FAQ, COMPTE_RENDU, REFORMULER, MATCHING_CV, ASSISTER.
 */
@Component
public class LocalFallbackFournisseurLLM implements FournisseurLLM {

    @Override
    public String nomFournisseur() {
        return "local";
    }

    @Override
    public String genererReponse(String action, String themeSalon, List<String> contexteAnonymise, String promptUtilisateur) {
        String normalizedAction = action == null ? "ASSISTER" : action.trim().toUpperCase();
        List<String> messages = contexteAnonymise == null ? List.of() : contexteAnonymise;

        return switch (normalizedAction) {
            case "RESUMER" -> {
                if (messages.isEmpty()) {
                    yield "[Assistant IA - " + themeSalon + "] Aucun échange récent à résumer dans cette session.";
                }
                String points = messages.stream()
                        .limit(5)
                        .map(m -> "• " + truncate(m, 115))
                        .collect(Collectors.joining("\n"));
                yield "Synthèse de la session (« " + themeSalon + " ») sur " + messages.size() + " message(s) :\n" + points;
            }
            case "EXTRAIRE_QUESTIONS" -> {
                List<String> questions = messages.stream()
                        .filter(m -> m.contains("?") || m.toLowerCase().startsWith("comment") || m.toLowerCase().startsWith("pourquoi"))
                        .map(m -> "• " + truncate(m, 120))
                        .toList();
                if (questions.isEmpty()) {
                    yield "Aucune question explicite détectée dans cette session (« " + themeSalon + " »).";
                }
                yield "Questions clés extraites de la discussion :\n" + String.join("\n", questions);
            }
            case "GENERER_FAQ" -> {
                if (messages.isEmpty()) {
                    yield "FAQ (« " + themeSalon + " ») : démarrez des échanges techniques pour générer automatiquement des paires Question/Réponse.";
                }
                StringBuilder faq = new StringBuilder("FAQ générée à partir du salon « " + themeSalon + " » :\n");
                int idx = 1;
                for (String m : messages) {
                    if (m.contains("?") || idx == 1) {
                        faq.append("Q").append(idx).append(" : ").append(truncate(m, 100)).append("\n");
                        faq.append("R").append(idx).append(" : Vérifiez l'architecture en couches, la configuration Spring/Docker et les tests associés.\n");
                        idx++;
                        if (idx > 3) break;
                    }
                }
                yield faq.toString().trim();
            }
            case "COMPTE_RENDU" -> {
                yield "Compte rendu — Salon « " + themeSalon + " »\n"
                        + "• Volume d'échanges : " + messages.size() + " message(s) analysé(s)\n"
                        + "• Thématique principale : " + themeSalon + "\n"
                        + "• Points clés : " + (messages.isEmpty() ? "Session ouverte sans messages." : truncate(messages.get(0), 120)) + "\n"
                        + "• Prochaine étape recommandée : valider les choix techniques et documenter les décisions dans le dépôt.";
            }
            case "REFORMULER" -> {
                String source = (promptUtilisateur != null && !promptUtilisateur.isBlank())
                        ? promptUtilisateur.trim()
                        : (messages.isEmpty() ? "" : messages.get(messages.size() - 1));
                if (source.isBlank()) {
                    yield "Veuillez saisir un message à reformuler.";
                }
                yield "Proposition de reformulation technique :\n« Bonjour à tous, concernant " + themeSalon
                        + ", voici ma question de manière structurée : " + source + " »";
            }
            case "MATCHING_CV" -> {
                String ctx = messages.isEmpty() ? "" : messages.get(0);
                yield "Analyse IA — " + ctx + " Mettez en avant vos réalisations concrètes et projets GitHub correspondant à ces technologies.";
            }
            default -> {
                String question = (promptUtilisateur == null || promptUtilisateur.isBlank())
                        ? "Demande d'assistance technique"
                        : promptUtilisateur.trim();
                String lower = question.toLowerCase();
                if (lower.contains("spring")) {
                    yield "Assistant Technique (Spring Boot) pour « " + question + " » :\n"
                            + "• Vérifiez la séparation Controller / Service / Repository et les annotations `@Transactional`.\n"
                            + "• Pour la sécurité JWT, assurez-vous que `SecurityConfig` déclare un `AuthenticationEntryPoint` (401) et un `AccessDeniedHandler` (403).\n"
                            + "• Validez les DTOs avec `@Valid` et testez avec `MockMvc`.";
                }
                if (lower.contains("react")) {
                    yield "Assistant Technique (React / TypeScript) pour « " + question + " » :\n"
                            + "• Centralisez les appels REST et la gestion des erreurs HTTP (`401`/`403`) dans un module `api.ts`.\n"
                            + "• Typage strict avec des interfaces TS alignées sur les DTOs Java.\n"
                            + "• Utilisez `useMemo` pour le filtrage instantané des flux et listes.";
                }
                if (lower.contains("docker")) {
                    yield "Assistant Technique (Docker) pour « " + question + " » :\n"
                            + "• Utilisez un build multi-stage (Maven/Node puis JRE Alpine/Nginx) pour réduire la taille des images.\n"
                            + "• Ajoutez un `healthcheck` sur PostgreSQL avec `depends_on: condition: service_healthy`.";
                }
                yield "Suggestion de l'assistant IA (" + themeSalon + ") pour « " + question + " » :\n"
                        + "1) Précisez le contexte technique (stack, version, message d'erreur).\n"
                        + "2) Isolez les étapes de reproduction et vérifiez les journaux applicatifs.\n"
                        + "3) Partagez les extraits de code anonymisés pour faciliter l'entraide dans le salon.";
            }
        };
    }

    private static String truncate(String s, int max) {
        if (s == null) return "";
        return s.length() > max ? s.substring(0, max) + "..." : s;
    }
}
