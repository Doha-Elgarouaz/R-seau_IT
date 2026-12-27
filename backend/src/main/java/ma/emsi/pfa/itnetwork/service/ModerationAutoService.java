package ma.emsi.pfa.itnetwork.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import ma.emsi.pfa.itnetwork.ai.AdaptateurLLM;
import ma.emsi.pfa.itnetwork.domain.enums.StatutContenu;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.regex.Pattern;

/**
 * Perspective d'évolution du rapport PFA (p. 33) :
 * Modération semi-automatisée assistée par IA pour la pré-détection des spams ou fausses offres.
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class ModerationAutoService {

    private static final List<String> SPAM_KEYWORDS = List.of(
            "gagner de l'argent facile",
            "crypto gratuit",
            "arnaque",
            "cliquez ici vite",
            "visa garanti sans",
            "casino en ligne",
            "spam"
    );
    private static final Pattern MULTI_URL_PATTERN = Pattern.compile("(https?://\\S+.*){3,}", Pattern.CASE_INSENSITIVE);

    private final AdaptateurLLM adaptateurLLM;

    @Value("${app.llm.provider:local}")
    private String activeProvider;

    public StatutContenu evaluerStatutInitial(String texte) {
        if (texte == null || texte.isBlank()) {
            return StatutContenu.PUBLIE;
        }
        String lower = texte.toLowerCase();
        for (String kw : SPAM_KEYWORDS) {
            if (lower.contains(kw)) {
                log.info("Contenu pré-signalé automatiquement (mot-clé suspect : {}).", kw);
                return StatutContenu.SIGNALE;
            }
        }
        if (MULTI_URL_PATTERN.matcher(lower).find()) {
            log.info("Contenu pré-signalé automatiquement (accumulation de liens suspects).");
            return StatutContenu.SIGNALE;
        }

        if (!"local".equalsIgnoreCase(activeProvider)) {
            AdaptateurLLM.ResultatLLM res = adaptateurLLM.solliciter(
                    "MODERER",
                    "Sécurité IT-Network",
                    List.of(texte),
                    "Réponds uniquement par OK ou SPAM si ce texte est une arnaque, du spam ou inapproprié."
            );
            if (res.disponible() && res.contenu() != null && res.contenu().trim().toUpperCase().startsWith("SPAM")) {
                log.info("Contenu pré-signalé automatiquement par le fournisseur LLM ({}).", res.fournisseur());
                return StatutContenu.SIGNALE;
            }
        }
        return StatutContenu.PUBLIE;
    }
}
