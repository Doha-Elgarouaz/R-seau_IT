package ma.emsi.pfa.itnetwork.ai;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

import java.util.List;
import java.util.Map;

@Component
public class GeminiFournisseurLLM implements FournisseurLLM {

    private final String apiKey;
    private final String model;
    private final RestClient restClient;

    public GeminiFournisseurLLM(
            @Value("${app.llm.gemini.api-key:}") String apiKey,
            @Value("${app.llm.gemini.model:gemini-2.0-flash}") String model,
            @Value("${app.llm.timeout-ms:15000}") int timeoutMs) {
        this.apiKey = apiKey;
        this.model = model;
        SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(timeoutMs);
        factory.setReadTimeout(timeoutMs);
        this.restClient = RestClient.builder()
                .baseUrl("https://generativelanguage.googleapis.com")
                .requestFactory(factory)
                .build();
    }

    @Override
    public String nomFournisseur() {
        return "gemini";
    }

    @Override
    @SuppressWarnings("unchecked")
    public String genererReponse(String action, String themeSalon, List<String> contexteAnonymise, String promptUtilisateur) {
        if (apiKey == null || apiKey.isBlank()) {
            throw new IllegalStateException("Clé API Gemini non configurée.");
        }
        String instruction = buildPrompt(action, themeSalon, contexteAnonymise, promptUtilisateur);
        Map<String, Object> body = Map.of(
                "contents", List.of(Map.of("parts", List.of(Map.of("text", instruction))))
        );

        Map<String, Object> response = restClient.post()
                .uri("/v1beta/models/{model}:generateContent?key={key}", model, apiKey)
                .contentType(MediaType.APPLICATION_JSON)
                .body(body)
                .retrieve()
                .body(Map.class);

        if (response == null || !response.containsKey("candidates")) {
            throw new IllegalStateException("Réponse vide du service Gemini.");
        }
        List<Map<String, Object>> candidates = (List<Map<String, Object>>) response.get("candidates");
        Map<String, Object> content = (Map<String, Object>) candidates.get(0).get("content");
        List<Map<String, Object>> parts = (List<Map<String, Object>>) content.get("parts");
        return String.valueOf(parts.get(0).get("text"));
    }

    private String buildPrompt(String action, String themeSalon, List<String> contexte, String prompt) {
        String instructionAction = switch (action == null ? "" : action.toUpperCase()) {
            case "EXTRAIRE_QUESTIONS" -> "Extrais la liste des questions techniques importantes posées dans cette session.";
            case "GENERER_FAQ" -> "Génère une FAQ concise (Question / Réponse) à partir des échanges du salon.";
            case "COMPTE_RENDU" -> "Rédige un compte rendu structuré de la session (sujets abordés, décisions, actions).";
            case "MATCHING_CV" -> "Analyse l'adéquation candidat/offre et donne 2 conseils concrets d'amélioration.";
            default -> "Action demandée : " + action + ".";
        };
        return "Tu es un assistant technique IT expert (Spring Boot, React, Docker, PostgreSQL) dans un salon thématique (" + themeSalon + "). "
                + instructionAction + " Réponds en français de façon concise.\n"
                + "Contexte récent anonymisé :\n" + String.join("\n", contexte)
                + (prompt != null && !prompt.isBlank() ? "\nDemande utilisateur : " + prompt : "");
    }
}
