package ma.emsi.pfa.itnetwork.ai;

import java.util.List;

/**
 * Pattern Strategy (Tableau 13 & Tableau 14 du rapport PFA) :
 * Interface commune des fournisseurs LLM interchangeables sans modifier le métier.
 */
public interface FournisseurLLM {
    String nomFournisseur();
    String genererReponse(String action, String themeSalon, List<String> contexteAnonymise, String promptUtilisateur);
}
