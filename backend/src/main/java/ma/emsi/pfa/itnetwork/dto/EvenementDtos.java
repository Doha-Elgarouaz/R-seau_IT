package ma.emsi.pfa.itnetwork.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import ma.emsi.pfa.itnetwork.domain.enums.StatutContenu;
import ma.emsi.pfa.itnetwork.domain.enums.TypeEvenement;

import java.time.LocalDateTime;

public final class EvenementDtos {
    private EvenementDtos() {}

    public record CreateEvenementRequest(
            @NotBlank(message = "Le titre est obligatoire.") String titre,
            @NotBlank(message = "La description est obligatoire.") String contenu,
            @NotNull(message = "Le type d'événement est obligatoire.") TypeEvenement typeEvenement,
            @NotNull(message = "La date de l'événement est obligatoire.") LocalDateTime dateEvenement,
            @NotBlank(message = "Le lieu est obligatoire.") String lieu,
            String lienVisio,
            Integer capaciteMax
    ) {}

    public record EvenementResponse(
            Long id,
            Long auteurId,
            String auteurNom,
            String titre,
            String contenu,
            TypeEvenement typeEvenement,
            LocalDateTime dateEvenement,
            String lieu,
            String lienVisio,
            Integer capaciteMax,
            int nombreParticipants,
            boolean inscrit,
            LocalDateTime datePublication,
            StatutContenu statut
    ) {}
}
