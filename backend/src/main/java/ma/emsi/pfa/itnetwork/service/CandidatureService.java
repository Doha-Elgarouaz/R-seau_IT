package ma.emsi.pfa.itnetwork.service;

import lombok.RequiredArgsConstructor;
import ma.emsi.pfa.itnetwork.domain.Candidature;
import ma.emsi.pfa.itnetwork.domain.Notification;
import ma.emsi.pfa.itnetwork.domain.Offre;
import ma.emsi.pfa.itnetwork.domain.Utilisateur;
import ma.emsi.pfa.itnetwork.domain.enums.RoleUtilisateur;
import ma.emsi.pfa.itnetwork.domain.enums.StatutCandidature;
import ma.emsi.pfa.itnetwork.dto.OffreDtos.CandidatureResponse;
import ma.emsi.pfa.itnetwork.dto.OffreDtos.NotificationResponse;
import ma.emsi.pfa.itnetwork.dto.OffreDtos.PlanifierEntretienRequest;
import ma.emsi.pfa.itnetwork.event.CandidatureSoumiseEvent;
import ma.emsi.pfa.itnetwork.exception.AccessDeniedBusinessException;
import ma.emsi.pfa.itnetwork.exception.BusinessException;
import ma.emsi.pfa.itnetwork.exception.ResourceNotFoundException;
import ma.emsi.pfa.itnetwork.repository.CandidatureRepository;
import ma.emsi.pfa.itnetwork.repository.NotificationRepository;
import ma.emsi.pfa.itnetwork.repository.OffreRepository;
import ma.emsi.pfa.itnetwork.repository.UtilisateurRepository;
import ma.emsi.pfa.itnetwork.websocket.RealtimeWebSocketHandler;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.core.io.Resource;
import org.springframework.core.io.UrlResource;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.io.InputStream;
import java.net.MalformedURLException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class CandidatureService {

    private static final long MAX_CV_SIZE_BYTES = 5L * 1024 * 1024;

    private final CandidatureRepository candidatureRepository;
    private final OffreRepository offreRepository;
    private final UtilisateurRepository utilisateurRepository;
    private final NotificationRepository notificationRepository;
    private final ApplicationEventPublisher eventPublisher;
    private final RealtimeWebSocketHandler webSocketHandler;

    @Value("${app.uploads.cv-dir:uploads/cv}")
    private String cvDir;

    /**
     * Contrat de l'opération soumettreCandidature(idOffre, cv, message) (Tableau 12 du rapport PFA).
     */
    @Transactional
    public CandidatureResponse soumettreCandidature(Long candidatId, Long offreId, MultipartFile cvFile, String message) {
        Utilisateur candidat = utilisateurRepository.findById(candidatId)
                .orElseThrow(() -> new ResourceNotFoundException("Candidat introuvable."));
        if (candidat.getRole() != RoleUtilisateur.CANDIDAT) {
            throw new AccessDeniedBusinessException("Seul un candidat peut postuler à une offre.");
        }

        Offre offre = offreRepository.findById(offreId)
                .orElseThrow(() -> new ResourceNotFoundException("Offre introuvable."));

        if (!offre.estOuverte()) {
            throw new BusinessException("Offre clôturée : la date limite de candidature est dépassée.");
        }

        if (candidatureRepository.existsByOffreIdAndCandidatId(offreId, candidatId)) {
            throw new BusinessException("Vous avez déjà postulé à cette offre.");
        }

        String cheminCv = enregistrerCv(cvFile);

        Candidature candidature = Candidature.builder()
                .offre(offre)
                .candidat(candidat)
                .dateEnvoi(LocalDateTime.now())
                .cv(cheminCv)
                .message(message != null ? message.trim() : "")
                .statut(StatutCandidature.EN_ATTENTE)
                .build();

        Candidature saved = candidatureRepository.save(candidature);
        eventPublisher.publishEvent(new CandidatureSoumiseEvent(saved));
        return toResponse(saved);
    }

    @Transactional
    public CandidatureResponse retirerCandidature(Long candidatId, Long candidatureId) {
        Candidature candidature = candidatureRepository.findById(candidatureId)
                .orElseThrow(() -> new ResourceNotFoundException("Candidature introuvable."));
        if (!candidature.getCandidat().getId().equals(candidatId)) {
            throw new AccessDeniedBusinessException("Vous ne pouvez retirer que vos propres candidatures.");
        }
        candidature.retirerParCandidat();
        return toResponse(candidatureRepository.save(candidature));
    }

    @Transactional(readOnly = true)
    public List<CandidatureResponse> listerMesCandidatures(Long candidatId) {
        return candidatureRepository.findByCandidatIdOrderByDateEnvoiDesc(candidatId)
                .stream()
                .map(this::toResponse)
                .toList();
    }

    @Transactional
    public List<CandidatureResponse> listerCandidaturesOffre(Long recruteurId, Long offreId) {
        Offre offre = offreRepository.findById(offreId)
                .orElseThrow(() -> new ResourceNotFoundException("Offre introuvable."));
        if (!offre.getAuteur().getId().equals(recruteurId)) {
            throw new AccessDeniedBusinessException("Accès refusé aux candidatures d'une autre entreprise.");
        }
        List<Candidature> candidatures = candidatureRepository.findByOffreIdOrderByDateEnvoiDesc(offreId);
        // Transition d'état Figure 7 : consulter() par resp. entreprise -> EN_COURS_EXAMEN
        for (Candidature c : candidatures) {
            if (c.getStatut() == StatutCandidature.EN_ATTENTE) {
                c.consulterParRecruteur();
                candidatureRepository.save(c);
            }
        }
        return candidatures.stream().map(this::toResponse).toList();
    }

    @Transactional
    public CandidatureResponse preselectionnerCandidature(Long recruteurId, Long candidatureId) {
        Candidature candidature = verifierProprietaireOffre(recruteurId, candidatureId);
        candidature.preselectionner();
        Candidature saved = candidatureRepository.save(candidature);
        notifierCandidat(candidature, "Votre candidature pour « " + candidature.getOffre().getTitre() + " » a été présélectionnée !");
        return toResponse(saved);
    }

    @Transactional
    public CandidatureResponse planifierEntretien(Long recruteurId, Long candidatureId, PlanifierEntretienRequest request) {
        Candidature candidature = verifierProprietaireOffre(recruteurId, candidatureId);
        String note = request.noteRecruteur() != null ? request.noteRecruteur().trim() : null;
        candidature.planifierEntretien(request.dateEntretien(), note);
        Candidature saved = candidatureRepository.save(candidature);
        String dateFmt = request.dateEntretien().format(DateTimeFormatter.ofPattern("dd/MM/yyyy à HH:mm"));
        notifierCandidat(candidature, "Entretien planifié le " + dateFmt + " pour l'offre « " + candidature.getOffre().getTitre() + " ».");
        return toResponse(saved);
    }

    @Transactional
    public CandidatureResponse traiterCandidature(Long recruteurId, Long candidatureId, boolean accepter) {
        Candidature candidature = verifierProprietaireOffre(recruteurId, candidatureId);
        if (accepter) {
            candidature.accepter();
        } else {
            candidature.refuser();
        }
        Candidature saved = candidatureRepository.save(candidature);
        notifierCandidat(candidature, "Votre candidature pour « " + candidature.getOffre().getTitre()
                + " » a été " + (accepter ? "acceptée." : "refusée."));
        return toResponse(saved);
    }

    @Transactional(readOnly = true)
    public Resource chargerCv(Long userId, Long candidatureId) {
        Candidature candidature = candidatureRepository.findById(candidatureId)
                .orElseThrow(() -> new ResourceNotFoundException("Candidature introuvable."));
        boolean isCandidat = candidature.getCandidat().getId().equals(userId);
        boolean isRecruteur = candidature.getOffre().getAuteur().getId().equals(userId);
        if (!isCandidat && !isRecruteur) {
            throw new AccessDeniedBusinessException("Accès non autorisé à ce CV.");
        }
        try {
            Path path = Paths.get(cvDir).resolve(candidature.getCv()).normalize();
            Resource resource = new UrlResource(path.toUri());
            if (!resource.exists()) {
                throw new ResourceNotFoundException("Fichier CV introuvable sur le serveur.");
            }
            return resource;
        } catch (MalformedURLException e) {
            throw new ResourceNotFoundException("Chemin de CV invalide.");
        }
    }

    @Transactional(readOnly = true)
    public List<NotificationResponse> listerNotifications(Long userId) {
        return notificationRepository.findByDestinataireIdOrderByDateCreationDesc(userId)
                .stream()
                .map(n -> new NotificationResponse(n.getId(), n.getContenu(), n.isLue(), n.getDateCreation()))
                .toList();
    }

    @Transactional
    public void marquerNotificationsLues(Long userId) {
        List<Notification> notifications = notificationRepository.findByDestinataireIdOrderByDateCreationDesc(userId);
        for (Notification n : notifications) {
            n.setLue(true);
        }
        notificationRepository.saveAll(notifications);
    }

    private Candidature verifierProprietaireOffre(Long recruteurId, Long candidatureId) {
        Candidature candidature = candidatureRepository.findById(candidatureId)
                .orElseThrow(() -> new ResourceNotFoundException("Candidature introuvable."));
        if (!candidature.getOffre().getAuteur().getId().equals(recruteurId)) {
            throw new AccessDeniedBusinessException("Vous ne pouvez traiter que les candidatures de vos offres.");
        }
        return candidature;
    }

    private void notifierCandidat(Candidature candidature, String message) {
        Notification notif = Notification.builder()
                .destinataire(candidature.getCandidat())
                .contenu(message)
                .lue(false)
                .dateCreation(LocalDateTime.now())
                .build();
        Notification saved = notificationRepository.save(notif);
        webSocketHandler.sendNotification(
                candidature.getCandidat().getId(),
                new NotificationResponse(saved.getId(), saved.getContenu(), saved.isLue(), saved.getDateCreation())
        );
    }

    @Transactional(readOnly = true)
    public String exportCandidaturesCsv(Long recruteurId, Long offreId) {
        Offre offre = offreRepository.findById(offreId)
                .orElseThrow(() -> new ResourceNotFoundException("Offre introuvable."));
        if (!offre.getAuteur().getId().equals(recruteurId)) {
            throw new AccessDeniedBusinessException("Accès refusé aux candidatures d'une autre entreprise.");
        }
        List<Candidature> candidatures = candidatureRepository.findByOffreIdOrderByDateEnvoiDesc(offreId);
        StringBuilder csv = new StringBuilder("ID;Candidat;TitreProfil;Competences;Statut;DateEnvoi;DateEntretien;Message\n");
        for (Candidature c : candidatures) {
            Utilisateur u = c.getCandidat();
            csv.append(c.getId()).append(';')
                    .append(csvEscape(u.getNom())).append(';')
                    .append(csvEscape(u.getTitreProfil())).append(';')
                    .append(csvEscape(u.getCompetences())).append(';')
                    .append(c.getStatut()).append(';')
                    .append(c.getDateEnvoi()).append(';')
                    .append(c.getDateEntretien() != null ? c.getDateEntretien() : "").append(';')
                    .append(csvEscape(c.getMessage())).append('\n');
        }
        return csv.toString();
    }

    private static String csvEscape(String value) {
        if (value == null) return "";
        return "\"" + value.replace("\"", "\"\"").replace('\n', ' ').replace('\r', ' ') + "\"";
    }

    private String enregistrerCv(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new BusinessException("Le dépôt d'un fichier CV est obligatoire.");
        }
        if (file.getSize() > MAX_CV_SIZE_BYTES) {
            throw new BusinessException("La taille du CV ne doit pas dépasser 5 Mo.");
        }
        String original = file.getOriginalFilename() != null ? file.getOriginalFilename() : "cv.pdf";
        if (!original.toLowerCase().endsWith(".pdf")) {
            throw new BusinessException("Le CV doit être au format PDF.");
        }
        String contentType = file.getContentType();
        if (contentType != null && !contentType.equalsIgnoreCase("application/pdf")
                && !contentType.equalsIgnoreCase("application/octet-stream")) {
            throw new BusinessException("Type MIME invalide : un fichier PDF est requis.");
        }
        try (InputStream is = file.getInputStream()) {
            byte[] header = is.readNBytes(5);
            String magic = new String(header, StandardCharsets.US_ASCII);
            if (!magic.startsWith("%PDF-")) {
                throw new BusinessException("Le fichier fourni n'est pas un document PDF valide.");
            }
        } catch (IOException e) {
            throw new BusinessException("Impossible de lire le fichier CV.");
        }

        String safeName = UUID.randomUUID() + "_" + Paths.get(original).getFileName().toString().replaceAll("[^a-zA-Z0-9._-]", "_");
        try {
            Path uploadPath = Paths.get(cvDir).toAbsolutePath().normalize();
            Files.createDirectories(uploadPath);
            Files.copy(file.getInputStream(), uploadPath.resolve(safeName), StandardCopyOption.REPLACE_EXISTING);
            return safeName;
        } catch (IOException e) {
            throw new BusinessException("Erreur lors de l'enregistrement du CV : " + e.getMessage());
        }
    }

    private CandidatureResponse toResponse(Candidature c) {
        Utilisateur cand = c.getCandidat();
        return new CandidatureResponse(
                c.getId(),
                c.getOffre().getId(),
                c.getOffre().getTitre(),
                c.getOffre().getType(),
                cand.getId(),
                cand.getNom(),
                cand.getTitreProfil(),
                cand.getCompetences(),
                cand.getGithubUrl(),
                cand.getLinkedinUrl(),
                c.getDateEnvoi(),
                c.getCv(),
                c.getMessage(),
                c.getStatut(),
                c.getDateEntretien(),
                c.getNoteRecruteur()
        );
    }
}
