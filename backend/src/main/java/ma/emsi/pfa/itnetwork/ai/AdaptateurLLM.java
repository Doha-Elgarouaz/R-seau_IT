package ma.emsi.pfa.itnetwork.ai;

import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

/**
 * Patterns GRASP Indirection & Fabrication pure (Tableau 13 & Section 3.8) :
 * - Sélectionne la stratégie FournisseurLLM active ;
 * - Filtre et anonymise les données personnelles avant envoi ;
 * - Garantit un mode dégradé sans bloquer les échanges humains si le LLM est indisponible (Test T8).
 */
@Component
@Slf4j
public class AdaptateurLLM {

    private static final Pattern EMAIL_PATTERN = Pattern.compile("[a-zA-Z0-9._%+-]+@[a-zA-Z0-9.-]+\\.[a-zA-Z]{2,}");
    private static final Pattern PHONE_PATTERN = Pattern.compile("(?:\\+?\\d{1,3}[\\s.-]?)?(?:\\d[\\s.-]?){8,12}");

    private final Map<String, FournisseurLLM> fournisseurs;
    private final String activeProvider;

    public AdaptateurLLM(
            List<FournisseurLLM> fournisseursList,
            @Value("${app.llm.provider:local}") String activeProvider) {
        this.fournisseurs = fournisseursList.stream()
                .collect(Collectors.toMap(f -> f.nomFournisseur().toLowerCase(), Function.identity()));
        this.activeProvider = activeProvider == null ? "local" : activeProvider.toLowerCase();
    }

    public ResultatLLM solliciter(String action, String themeSalon, List<String> messagesBruts, String promptUtilisateur) {
        FournisseurLLM fournisseur = fournisseurs.getOrDefault(activeProvider, fournisseurs.get("local"));
        if (fournisseur == null) {
            return ResultatLLM.indisponible(activeProvider, "Service LLM indisponible : aucun fournisseur configuré.");
        }

        List<String> contexteAnonymise = messagesBruts.stream()
                .map(this::anonymiser)
                .toList();
        String promptAnonymise = anonymiser(promptUtilisateur);

        try {
            String reponse = fournisseur.genererReponse(action, themeSalon, contexteAnonymise, promptAnonymise);
            return new ResultatLLM(true, fournisseur.nomFournisseur(), reponse, null);
        } catch (Exception ex) {
            log.warn("Service LLM ({}) indisponible : {}", fournisseur.nomFournisseur(), ex.getMessage());
            return ResultatLLM.indisponible(
                    fournisseur.nomFournisseur(),
                    "Le service assistant IA est momentanément indisponible. Vous pouvez poursuivre vos échanges dans le salon."
            );
        }
    }

    String anonymiser(String texte) {
        if (texte == null) {
            return "";
        }
        String sansEmail = EMAIL_PATTERN.matcher(texte).replaceAll("[EMAIL_MASQUE]");
        return PHONE_PATTERN.matcher(sansEmail).replaceAll("[TEL_MASQUE]");
    }

    public record ResultatLLM(
            boolean disponible,
            String fournisseur,
            String contenu,
            String avertissement
    ) {
        public static ResultatLLM indisponible(String fournisseur, String avertissement) {
            return new ResultatLLM(false, fournisseur, null, avertissement);
        }
    }
}
