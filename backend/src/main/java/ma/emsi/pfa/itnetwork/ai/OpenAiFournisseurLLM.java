package ma.emsi.pfa.itnetwork.ai;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

import java.util.List;
import java.util.Map;

@Component
public class OpenAiFournisseurLLM implements FournisseurLLM {

    private final String apiKey;
    private final String model;
    private final RestClient restClient;

    public OpenAiFournisseurLLM(
            @Value("${app.llm.openai.api-key:}") String apiKey,
            @Value("${app.llm.openai.model:gpt-4o-mini}") String model,
            @Value("${app.llm.timeout-ms:15000}") int timeoutMs) {
        this.apiKey = apiKey;
        this.model = model;
        SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(timeoutMs);
        factory.setReadTimeout(timeoutMs);
        this.restClient = RestClient.builder()
                .baseUrl("https://api.openai.com")
                .requestFactory(factory)
                .build();
    }

    @Override
    public String nomFournisseur() {
        return "openai";
    }

    @Override
    @SuppressWarnings("unchecked")
    public String genererReponse(String action, String themeSalon, List<String> contexteAnonymise, String promptUtilisateur) {
        if (apiKey == null || apiKey.isBlank()) {
            throw new IllegalStateException("Clé API OpenAI non configurée.");
        }
        String userContent = "Action : " + action + " (RESUMER, EXTRAIRE_QUESTIONS, GENERER_FAQ, COMPTE_RENDU, REFORMULER, MATCHING_CV, ASSISTER) | Thème : " + themeSalon + "\nContexte :\n"
                + String.join("\n", contexteAnonymise)
                + (promptUtilisateur != null && !promptUtilisateur.isBlank() ? "\nMessage : " + promptUtilisateur : "");

        Map<String, Object> body = Map.of(
                "model", model,
                "messages", List.of(
                        Map.of("role", "system", "content", "Tu es un assistant IT concis répondant en français."),
                        Map.of("role", "user", "content", userContent)
                )
        );

        Map<String, Object> response = restClient.post()
                .uri("/v1/chat/completions")
                .header("Authorization", "Bearer " + apiKey)
                .contentType(MediaType.APPLICATION_JSON)
                .body(body)
                .retrieve()
                .body(Map.class);

        if (response == null || !response.containsKey("choices")) {
            throw new IllegalStateException("Réponse vide du service OpenAI.");
        }
        List<Map<String, Object>> choices = (List<Map<String, Object>>) response.get("choices");
        Map<String, Object> message = (Map<String, Object>) choices.get(0).get("message");
        return String.valueOf(message.get("content"));
    }
}
