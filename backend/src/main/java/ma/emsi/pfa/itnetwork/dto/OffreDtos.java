package ma.emsi.pfa.itnetwork.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import ma.emsi.pfa.itnetwork.domain.enums.StatutCandidature;
import ma.emsi.pfa.itnetwork.domain.enums.StatutContenu;
import ma.emsi.pfa.itnetwork.domain.enums.TypeOffre;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

public final class OffreDtos {
    private OffreDtos() {}

    public record CreateOffreRequest(
            @NotBlank(message = "Le titre de l'offre est obligatoire.") String titre,
            @NotBlank(message = "La description de l'offre est obligatoire.") String contenu,
            @NotNull(message = "Le type d'offre est obligatoire.") TypeOffre type,
            @NotNull(message = "La date limite est obligatoire.") LocalDate dateLimite,
            String localisation,
            String duree,
            String competencesRequises
    ) {}

    public record OffreResponse(
            Long id,
            Long auteurId,
            String auteurNom,
            String titre,
            String contenu,
            TypeOffre type,
            LocalDate dateLimite,
            boolean ouverte,
            LocalDateTime datePublication,
            StatutContenu statut,
            int nombreCandidatures,
            String localisation,
            String duree,
            String competencesRequises
    ) {}

    public record CandidatureResponse(
            Long id,
            Long offreId,
            String offreTitre,
            TypeOffre offreType,
            Long candidatId,
            String candidatNom,
            String candidatTitreProfil,
            String candidatCompetences,
            String candidatGithubUrl,
            String candidatLinkedinUrl,
            LocalDateTime dateEnvoi,
            String cv,
            String message,
            StatutCandidature statut,
            LocalDateTime dateEntretien,
            String noteRecruteur
    ) {}

    public record PlanifierEntretienRequest(
            @NotNull(message = "La date d'entretien est obligatoire.") LocalDateTime dateEntretien,
            String noteRecruteur
    ) {}

    public record MatchAnalysisResponse(
            Long offreId,
            String offreTitre,
            int score,
            List<String> competencesCorrespondantes,
            List<String> competencesManquantes,
            List<String> pointsForts,
            String conseilIA
    ) {}

    public record OffreRecommandationResponse(
            OffreResponse offre,
            MatchAnalysisResponse matching
    ) {}

    public record NotificationResponse(
            Long id,
            String contenu,
            boolean lue,
            LocalDateTime dateCreation
    ) {}
}
