package ma.emsi.pfa.itnetwork.service;

import lombok.RequiredArgsConstructor;
import ma.emsi.pfa.itnetwork.ai.AdaptateurLLM;
import ma.emsi.pfa.itnetwork.domain.*;
import ma.emsi.pfa.itnetwork.domain.enums.StatutAdhesion;
import ma.emsi.pfa.itnetwork.domain.enums.StatutSalon;
import ma.emsi.pfa.itnetwork.domain.enums.StatutSession;
import ma.emsi.pfa.itnetwork.domain.enums.VisibiliteSalon;
import ma.emsi.pfa.itnetwork.dto.SalonDtos.*;
import ma.emsi.pfa.itnetwork.exception.AccessDeniedBusinessException;
import ma.emsi.pfa.itnetwork.exception.BusinessException;
import ma.emsi.pfa.itnetwork.exception.ResourceNotFoundException;
import ma.emsi.pfa.itnetwork.repository.*;
import ma.emsi.pfa.itnetwork.websocket.RealtimeWebSocketHandler;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Service
@RequiredArgsConstructor
public class SalonService {

    private final SalonRepository salonRepository;
    private final AdhesionSalonRepository adhesionSalonRepository;
    private final SessionChatRepository sessionChatRepository;
    private final MessageRepository messageRepository;
    private final ReceptionMessageRepository receptionMessageRepository;
    private final UtilisateurRepository utilisateurRepository;
    private final AdaptateurLLM adaptateurLLM;
    private final RealtimeWebSocketHandler webSocketHandler;

    @Transactional(readOnly = true)
    public List<SalonResponse> listerSalons(Long userId) {
        return salonRepository.findByStatutNotOrderByDateCreationDesc(StatutSalon.MASQUE)
                .stream()
                .map(salon -> toSalonResponse(salon, userId))
                .toList();
    }

    @Transactional
    public SalonResponse creerSalon(Long userId, CreateSalonRequest request) {
        Utilisateur createur = utilisateurRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("Utilisateur introuvable."));

        Salon salon = Salon.builder()
                .createur(createur)
                .nom(request.nom().trim())
                .theme(request.theme().trim())
                .visibilite(request.visibilite())
                .dateCreation(LocalDateTime.now())
                .statut(StatutSalon.ACTIF)
                .build();
        Salon savedSalon = salonRepository.save(salon);

        AdhesionSalon adhesionCreateur = AdhesionSalon.builder()
                .id(new AdhesionSalonId(createur.getId(), savedSalon.getId()))
                .utilisateur(createur)
                .salon(savedSalon)
                .dateAdhesion(LocalDateTime.now())
                .statut(StatutAdhesion.APPROUVEE)
                .build();
        adhesionSalonRepository.save(adhesionCreateur);

        SessionChat sessionInitiale = SessionChat.builder()
                .salon(savedSalon)
                .dateDebut(LocalDateTime.now())
                .statut(StatutSession.ACTIVE)
                .build();
        sessionChatRepository.save(sessionInitiale);

        return toSalonResponse(savedSalon, userId);
    }

    @Transactional
    public AdhesionResponse rejoindreSalon(Long userId, Long salonId) {
        Utilisateur utilisateur = utilisateurRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("Utilisateur introuvable."));
        Salon salon = salonRepository.findById(salonId)
                .orElseThrow(() -> new ResourceNotFoundException("Salon introuvable."));
        if (salon.getStatut() == StatutSalon.MASQUE) {
            throw new BusinessException("Ce salon a été masqué par la modération.");
        }

        AdhesionSalonId id = new AdhesionSalonId(userId, salonId);
        Optional<AdhesionSalon> existing = adhesionSalonRepository.findById(id);
        if (existing.isPresent()) {
            return toAdhesionResponse(existing.get());
        }

        StatutAdhesion statut = (salon.getVisibilite() == VisibiliteSalon.PUBLIC)
                ? StatutAdhesion.APPROUVEE
                : StatutAdhesion.EN_ATTENTE;

        AdhesionSalon adhesion = AdhesionSalon.builder()
                .id(id)
                .utilisateur(utilisateur)
                .salon(salon)
                .dateAdhesion(LocalDateTime.now())
                .statut(statut)
                .build();

        return toAdhesionResponse(adhesionSalonRepository.save(adhesion));
    }

    @Transactional(readOnly = true)
    public List<AdhesionResponse> listerAdhesionsEnAttente(Long createurId, Long salonId) {
        Salon salon = salonRepository.findById(salonId)
                .orElseThrow(() -> new ResourceNotFoundException("Salon introuvable."));
        if (!salon.getCreateur().getId().equals(createurId)) {
            throw new AccessDeniedBusinessException("Seul le créateur du salon peut gérer les demandes d'adhésion.");
        }
        return adhesionSalonRepository.findBySalonIdAndStatut(salonId, StatutAdhesion.EN_ATTENTE)
                .stream()
                .map(this::toAdhesionResponse)
                .toList();
    }

    @Transactional
    public AdhesionResponse traiterAdhesion(Long createurId, Long salonId, Long membreId, boolean approuver) {
        Salon salon = salonRepository.findById(salonId)
                .orElseThrow(() -> new ResourceNotFoundException("Salon introuvable."));
        if (!salon.getCreateur().getId().equals(createurId)) {
            throw new AccessDeniedBusinessException("Seul le créateur du salon peut approuver ou refuser une adhésion.");
        }
        AdhesionSalon adhesion = adhesionSalonRepository.findById(new AdhesionSalonId(membreId, salonId))
                .orElseThrow(() -> new ResourceNotFoundException("Demande d'adhésion introuvable."));
        adhesion.setStatut(approuver ? StatutAdhesion.APPROUVEE : StatutAdhesion.REFUSEE);
        return toAdhesionResponse(adhesionSalonRepository.save(adhesion));
    }

    @Transactional
    public SessionChatResponse obtenirOuOuvrirSessionActive(Long userId, Long salonId) {
        verifierMembreApprouve(userId, salonId);
        Salon salon = salonRepository.findById(salonId)
                .orElseThrow(() -> new ResourceNotFoundException("Salon introuvable."));

        SessionChat session = sessionChatRepository
                .findFirstBySalonIdAndStatutOrderByDateDebutDesc(salonId, StatutSession.ACTIVE)
                .orElseGet(() -> sessionChatRepository.save(SessionChat.builder()
                        .salon(salon)
                        .dateDebut(LocalDateTime.now())
                        .statut(StatutSession.ACTIVE)
                        .build()));

        return toSessionResponse(session);
    }

    @Transactional(readOnly = true)
    public List<SessionChatResponse> listerSessions(Long userId, Long salonId) {
        verifierMembreApprouve(userId, salonId);
        return sessionChatRepository.findBySalonIdOrderByDateDebutDesc(salonId)
                .stream()
                .map(this::toSessionResponse)
                .toList();
    }

    @Transactional
    public SessionChatResponse cloturerEtNouvelleSession(Long userId, Long salonId) {
        Salon salon = salonRepository.findById(salonId)
                .orElseThrow(() -> new ResourceNotFoundException("Salon introuvable."));
        if (!salon.getCreateur().getId().equals(userId)) {
            throw new AccessDeniedBusinessException("Seul le créateur du salon peut clôturer une session.");
        }
        sessionChatRepository.findFirstBySalonIdAndStatutOrderByDateDebutDesc(salonId, StatutSession.ACTIVE)
                .ifPresent(active -> {
                    active.setStatut(StatutSession.CLOTUREE);
                    active.setDateFin(LocalDateTime.now());
                    sessionChatRepository.save(active);
                });
        SessionChat nouvelle = sessionChatRepository.save(SessionChat.builder()
                .salon(salon)
                .dateDebut(LocalDateTime.now())
                .statut(StatutSession.ACTIVE)
                .build());
        return toSessionResponse(nouvelle);
    }

    @Transactional
    public List<MessageResponse> listerMessages(Long userId, Long sessionId) {
        SessionChat session = sessionChatRepository.findById(sessionId)
                .orElseThrow(() -> new ResourceNotFoundException("Session introuvable."));
        verifierMembreApprouve(userId, session.getSalon().getId());

        List<Message> messages = messageRepository.findBySessionIdOrderByDateMessageAsc(sessionId);
        for (Message msg : messages) {
            ReceptionMessageId recId = new ReceptionMessageId(msg.getId(), userId);
            receptionMessageRepository.findById(recId).ifPresent(rec -> {
                if (rec.getDateLecture() == null) {
                    rec.setDateLecture(LocalDateTime.now());
                    receptionMessageRepository.save(rec);
                }
            });
        }
        return messages.stream().map(this::toMessageResponse).toList();
    }

    @Transactional
    public MessageResponse envoyerMessage(Long userId, Long sessionId, String contenu) {
        if (contenu == null || contenu.trim().isEmpty()) {
            throw new BusinessException("Le message ne peut pas être vide.");
        }
        SessionChat session = sessionChatRepository.findById(sessionId)
                .orElseThrow(() -> new ResourceNotFoundException("Session introuvable."));
        if (session.getStatut() != StatutSession.ACTIVE) {
            throw new BusinessException("Cette session de chat est clôturée.");
        }
        verifierMembreApprouve(userId, session.getSalon().getId());
        Utilisateur emetteur = utilisateurRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("Utilisateur introuvable."));

        Message message = Message.builder()
                .session(session)
                .emetteur(emetteur)
                .contenu(contenu.trim())
                .dateMessage(LocalDateTime.now())
                .estGenereParIA(false)
                .build();
        Message saved = messageRepository.save(message);
        creerReceptionsPourMembres(saved, session.getSalon().getId(), userId);
        MessageResponse response = toMessageResponse(saved);
        webSocketHandler.broadcastChatMessage(sessionId, response);
        return response;
    }

    @Transactional
    public AssistantResponse solliciterAssistantIA(Long userId, Long sessionId, AssistantRequest request) {
        SessionChat session = sessionChatRepository.findById(sessionId)
                .orElseThrow(() -> new ResourceNotFoundException("Session introuvable."));
        if (session.getStatut() != StatutSession.ACTIVE) {
            throw new BusinessException("Impossible de solliciter l'assistant sur une session clôturée.");
        }
        verifierMembreApprouve(userId, session.getSalon().getId());

        List<String> contexte = messageRepository.findBySessionIdOrderByDateMessageAsc(sessionId)
                .stream()
                .map(Message::getContenu)
                .toList();

        AdaptateurLLM.ResultatLLM resultat = adaptateurLLM.solliciter(
                request.action(),
                session.getSalon().getTheme(),
                contexte,
                request.prompt()
        );

        if (!resultat.disponible()) {
            return new AssistantResponse(false, resultat.fournisseur(), resultat.avertissement(), null);
        }

        Message messageIA = Message.builder()
                .session(session)
                .emetteur(null) // NULL autorisé si message généré par IA (Tableau 15)
                .contenu(resultat.contenu())
                .dateMessage(LocalDateTime.now())
                .estGenereParIA(true)
                .build();
        Message saved = messageRepository.save(messageIA);
        creerReceptionsPourMembres(saved, session.getSalon().getId(), null);
        MessageResponse aiResponse = toMessageResponse(saved);
        webSocketHandler.broadcastChatMessage(sessionId, aiResponse);

        return new AssistantResponse(true, resultat.fournisseur(), null, aiResponse);
    }

    @Transactional
    public void signalerSalon(Long salonId) {
        Salon salon = salonRepository.findById(salonId)
                .orElseThrow(() -> new ResourceNotFoundException("Salon introuvable."));
        salon.setStatut(StatutSalon.SIGNALE);
        salonRepository.save(salon);
    }

    private void creerReceptionsPourMembres(Message message, Long salonId, Long excludeUserId) {
        List<AdhesionSalon> membres = adhesionSalonRepository.findBySalonIdAndStatut(salonId, StatutAdhesion.APPROUVEE);
        for (AdhesionSalon adhesion : membres) {
            Long uid = adhesion.getUtilisateur().getId();
            if (excludeUserId != null && excludeUserId.equals(uid)) {
                continue;
            }
            ReceptionMessage rec = ReceptionMessage.builder()
                    .id(new ReceptionMessageId(message.getId(), uid))
                    .message(message)
                    .recepteur(adhesion.getUtilisateur())
                    .dateLecture(null)
                    .build();
            receptionMessageRepository.save(rec);
        }
    }

    private void verifierMembreApprouve(Long userId, Long salonId) {
        AdhesionSalon adhesion = adhesionSalonRepository.findById(new AdhesionSalonId(userId, salonId))
                .orElseThrow(() -> new AccessDeniedBusinessException("Vous devez d'abord rejoindre ce salon."));
        if (adhesion.getStatut() != StatutAdhesion.APPROUVEE) {
            throw new AccessDeniedBusinessException("Votre adhésion à ce salon est au statut : " + adhesion.getStatut());
        }
    }

    private SalonResponse toSalonResponse(Salon s, Long userId) {
        StatutAdhesion monStatut = null;
        if (userId != null) {
            monStatut = adhesionSalonRepository.findById(new AdhesionSalonId(userId, s.getId()))
                    .map(AdhesionSalon::getStatut)
                    .orElse(null);
        }
        int nbMembres = adhesionSalonRepository.findBySalonIdAndStatut(s.getId(), StatutAdhesion.APPROUVEE).size();
        int nbMessages = 0;
        LocalDateTime derniereActivite = s.getDateCreation();
        for (SessionChat sc : sessionChatRepository.findBySalonIdOrderByDateDebutDesc(s.getId())) {
            List<Message> msgs = messageRepository.findBySessionIdOrderByDateMessageAsc(sc.getId());
            nbMessages += msgs.size();
            if (!msgs.isEmpty()) {
                LocalDateTime lastMsg = msgs.get(msgs.size() - 1).getDateMessage();
                if (lastMsg.isAfter(derniereActivite)) {
                    derniereActivite = lastMsg;
                }
            }
        }
        return new SalonResponse(
                s.getId(),
                s.getCreateur().getId(),
                s.getCreateur().getNom(),
                s.getNom(),
                s.getTheme(),
                s.getVisibilite(),
                s.getDateCreation(),
                s.getStatut(),
                monStatut,
                nbMembres,
                nbMessages,
                derniereActivite
        );
    }

    private AdhesionResponse toAdhesionResponse(AdhesionSalon a) {
        return new AdhesionResponse(
                a.getUtilisateur().getId(),
                a.getUtilisateur().getNom(),
                a.getSalon().getId(),
                a.getDateAdhesion(),
                a.getStatut()
        );
    }

    private SessionChatResponse toSessionResponse(SessionChat sc) {
        return new SessionChatResponse(sc.getId(), sc.getSalon().getId(), sc.getDateDebut(), sc.getDateFin(), sc.getStatut());
    }

    private MessageResponse toMessageResponse(Message m) {
        return new MessageResponse(
                m.getId(),
                m.getSession().getId(),
                m.getEmetteur() != null ? m.getEmetteur().getId() : null,
                m.getEmetteur() != null ? m.getEmetteur().getNom() : "Assistant LLM",
                m.getContenu(),
                m.getDateMessage(),
                m.isEstGenereParIA()
        );
    }
}
