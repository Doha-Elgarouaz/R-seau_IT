package ma.emsi.pfa.itnetwork.service;

import lombok.RequiredArgsConstructor;
import ma.emsi.pfa.itnetwork.ai.AdaptateurLLM;
import ma.emsi.pfa.itnetwork.domain.Offre;
import ma.emsi.pfa.itnetwork.domain.Utilisateur;
import ma.emsi.pfa.itnetwork.domain.enums.StatutContenu;
import ma.emsi.pfa.itnetwork.dto.OffreDtos.MatchAnalysisResponse;
import ma.emsi.pfa.itnetwork.dto.OffreDtos.OffreRecommandationResponse;
import ma.emsi.pfa.itnetwork.exception.ResourceNotFoundException;
import ma.emsi.pfa.itnetwork.repository.OffreRepository;
import ma.emsi.pfa.itnetwork.repository.UtilisateurRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.*;

@Service
@RequiredArgsConstructor
public class MatchingService {

    private static final List<String> KNOWN_TECHS = List.of(
            "Java", "Spring Boot", "Spring Security", "React", "TypeScript", "JavaScript",
            "Angular", "Vue", "Node.js", "Python", "Django", "FastAPI",
            "PostgreSQL", "MySQL", "MongoDB", "Docker", "Kubernetes",
            "CI/CD", "Git", "REST", "Microservices", "AWS", "Linux", "LLM", "IA"
    );

    private final OffreRepository offreRepository;
    private final UtilisateurRepository utilisateurRepository;
    private final OffreService offreService;
    private final AdaptateurLLM adaptateurLLM;

    @Transactional(readOnly = true)
    public MatchAnalysisResponse analyserMatching(Long candidatId, Long offreId) {
        Utilisateur candidat = utilisateurRepository.findById(candidatId)
                .orElseThrow(() -> new ResourceNotFoundException("Candidat introuvable."));
        Offre offre = offreRepository.findById(offreId)
                .orElseThrow(() -> new ResourceNotFoundException("Offre introuvable."));
        return computeMatch(candidat, offre, true);
    }

    @Transactional(readOnly = true)
    public List<OffreRecommandationResponse> recommanderOffres(Long candidatId) {
        Utilisateur candidat = utilisateurRepository.findById(candidatId)
                .orElseThrow(() -> new ResourceNotFoundException("Candidat introuvable."));

        return offreRepository.findByStatutNotOrderByDatePublicationDesc(StatutContenu.MASQUE)
                .stream()
                .filter(Offre::estOuverte)
                .map(offre -> new OffreRecommandationResponse(
                        offreService.toOffreResponse(offre),
                        computeMatch(candidat, offre, false)
                ))
                .sorted((a, b) -> Integer.compare(b.matching().score(), a.matching().score()))
                .toList();
    }

    private MatchAnalysisResponse computeMatch(Utilisateur candidat, Offre offre, boolean enrichWithLlm) {
        List<String> requises = extractOfferSkills(offre);
        String profilText = String.join(" ",
                safe(candidat.getTitreProfil()),
                safe(candidat.getCompetences()),
                safe(candidat.getProjets()),
                safe(candidat.getBio())
        ).toLowerCase();

        List<String> correspondantes = new ArrayList<>();
        List<String> manquantes = new ArrayList<>();

        for (String skill : requises) {
            if (profilText.contains(skill.toLowerCase())) {
                correspondantes.add(skill);
            } else {
                manquantes.add(skill);
            }
        }

        int score;
        if (requises.isEmpty()) {
            score = profilText.isBlank() ? 45 : 75;
        } else {
            double ratio = (double) correspondantes.size() / requises.size();
            int bonusProfil = 0;
            if (candidat.getGithubUrl() != null && !candidat.getGithubUrl().isBlank()) bonusProfil += 5;
            if (candidat.getProjets() != null && !candidat.getProjets().isBlank()) bonusProfil += 5;
            score = (int) Math.min(100, Math.round(ratio * 90) + bonusProfil);
        }

        List<String> pointsForts = new ArrayList<>();
        if (!correspondantes.isEmpty()) {
            pointsForts.add("Maîtrise directe de " + String.join(", ", correspondantes));
        }
        if (candidat.getProjets() != null && !candidat.getProjets().isBlank()) {
            pointsForts.add("Expérience concrète démontrée via vos projets réalisés");
        }
        if (candidat.getGithubUrl() != null && !candidat.getGithubUrl().isBlank()) {
            pointsForts.add("Portfolio GitHub renseigné pour la vérification technique");
        }
        if (pointsForts.isEmpty()) {
            pointsForts.add("Complétez vos compétences et projets dans votre profil pour améliorer le score");
        }

        String conseil = buildAdvice(offre, correspondantes, manquantes, score, enrichWithLlm);

        return new MatchAnalysisResponse(
                offre.getId(),
                offre.getTitre(),
                score,
                correspondantes,
                manquantes,
                pointsForts,
                conseil
        );
    }

    private String buildAdvice(Offre offre, List<String> matched, List<String> missing, int score, boolean enrichWithLlm) {
        if (enrichWithLlm) {
            String summary = "Offre: " + offre.getTitre() + " | Score: " + score + "% | Acquises: "
                    + String.join(", ", matched) + " | Manquantes: " + String.join(", ", missing);
            AdaptateurLLM.ResultatLLM llmRes = adaptateurLLM.solliciter(
                    "MATCHING_CV",
                    offre.getTitre(),
                    List.of(summary),
                    "Donne un conseil ciblé en 2 phrases pour optimiser la candidature."
            );
            if (llmRes.disponible() && llmRes.contenu() != null && !llmRes.contenu().isBlank()) {
                return llmRes.contenu();
            }
        }
        if (missing.isEmpty()) {
            return "Profil très aligné (" + score + "%) : mettez en avant vos projets concrets sur "
                    + String.join(", ", matched) + " dans votre message d'accompagnement.";
        }
        return "Compatibilité de " + score + "% : valorisez "
                + (matched.isEmpty() ? "vos réalisations techniques" : String.join(", ", matched))
                + " et montrez votre capacité à monter rapidement en compétence sur " + String.join(", ", missing) + ".";
    }

    private List<String> extractOfferSkills(Offre offre) {
        LinkedHashSet<String> skills = new LinkedHashSet<>();
        if (offre.getCompetencesRequises() != null && !offre.getCompetencesRequises().isBlank()) {
            for (String token : offre.getCompetencesRequises().split("[,;/|]")) {
                String cleaned = token.trim();
                if (!cleaned.isEmpty()) {
                    skills.add(cleaned);
                }
            }
        }
        String text = (safe(offre.getTitre()) + " " + safe(offre.getContenu())).toLowerCase();
        for (String tech : KNOWN_TECHS) {
            if (text.contains(tech.toLowerCase())) {
                skills.add(tech);
            }
        }
        return new ArrayList<>(skills);
    }

    private static String safe(String s) {
        return s == null ? "" : s;
    }
}
