package ma.emsi.pfa.itnetwork.dto;

import java.time.LocalDateTime;
import java.util.List;

public final class ModerationDtos {
    private ModerationDtos() {}

    public record SignalementItem(
            String typeContenu, // POST, COMMENTAIRE, SALON
            Long id,
            String auteurNom,
            String extrait,
            LocalDateTime date,
            String statut
    ) {}

    public record ModerationQueueResponse(
            List<SignalementItem> posts,
            List<SignalementItem> commentaires,
            List<SignalementItem> salons
    ) {}
}
