package ma.emsi.pfa.itnetwork.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import ma.emsi.pfa.itnetwork.domain.enums.StatutAdhesion;
import ma.emsi.pfa.itnetwork.domain.enums.StatutSalon;
import ma.emsi.pfa.itnetwork.domain.enums.StatutSession;
import ma.emsi.pfa.itnetwork.domain.enums.VisibiliteSalon;

import java.time.LocalDateTime;

public final class SalonDtos {
    private SalonDtos() {}

    public record CreateSalonRequest(
            @NotBlank(message = "Le nom du salon est obligatoire.") String nom,
            @NotBlank(message = "Le thème du salon est obligatoire.") String theme,
            @NotNull(message = "La visibilité est obligatoire.") VisibiliteSalon visibilite
    ) {}

    public record SendMessageRequest(
            @NotBlank(message = "Le message ne peut pas être vide.") String contenu
    ) {}

    public record AssistantRequest(
            @NotBlank(message = "L'action IA est obligatoire.") String action,
            String prompt
    ) {}

    public record SalonResponse(
            Long id,
            Long createurId,
            String createurNom,
            String nom,
            String theme,
            VisibiliteSalon visibilite,
            LocalDateTime dateCreation,
            StatutSalon statut,
            StatutAdhesion monStatutAdhesion,
            int nombreMembres,
            int nombreMessages,
            LocalDateTime derniereActivite
    ) {}

    public record AdhesionResponse(
            Long utilisateurId,
            String utilisateurNom,
            Long salonId,
            LocalDateTime dateAdhesion,
            StatutAdhesion statut
    ) {}

    public record SessionChatResponse(
            Long id,
            Long salonId,
            LocalDateTime dateDebut,
            LocalDateTime dateFin,
            StatutSession statut
    ) {}

    public record MessageResponse(
            Long id,
            Long sessionId,
            Long emetteurId,
            String emetteurNom,
            String contenu,
            LocalDateTime dateMessage,
            boolean estGenereParIA
    ) {}

    public record AssistantResponse(
            boolean disponible,
            String fournisseur,
            String avertissement,
            MessageResponse messageIA
    ) {}
}
