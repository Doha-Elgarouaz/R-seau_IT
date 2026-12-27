package ma.emsi.pfa.itnetwork.event;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import ma.emsi.pfa.itnetwork.domain.Candidature;
import ma.emsi.pfa.itnetwork.domain.Notification;
import ma.emsi.pfa.itnetwork.dto.OffreDtos.NotificationResponse;
import ma.emsi.pfa.itnetwork.repository.NotificationRepository;
import ma.emsi.pfa.itnetwork.websocket.RealtimeWebSocketHandler;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;

/**
 * Pattern Observer (Tableau 14 du rapport PFA) :
 * Découple l'enregistrement d'une candidature de la notification du responsable entreprise.
 */
@Component
@RequiredArgsConstructor
@Slf4j
public class NotificationListener {

    private final NotificationRepository notificationRepository;
    private final RealtimeWebSocketHandler webSocketHandler;

    @EventListener
    public void onCandidatureSoumise(CandidatureSoumiseEvent event) {
        Candidature candidature = event.candidature();
        String texte = String.format(
                "Nouvelle candidature de %s pour l'offre « %s ».",
                candidature.getCandidat().getNom(),
                candidature.getOffre().getTitre()
        );
        Notification notification = Notification.builder()
                .destinataire(candidature.getOffre().getAuteur())
                .contenu(texte)
                .lue(false)
                .dateCreation(LocalDateTime.now())
                .build();
        Notification saved = notificationRepository.save(notification);
        webSocketHandler.sendNotification(
                candidature.getOffre().getAuteur().getId(),
                new NotificationResponse(saved.getId(), saved.getContenu(), saved.isLue(), saved.getDateCreation())
        );
        log.info("Notification envoyée à {} : {}", candidature.getOffre().getAuteur().getNom(), texte);
    }
}
