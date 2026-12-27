package ma.emsi.pfa.itnetwork.service;

import lombok.RequiredArgsConstructor;
import ma.emsi.pfa.itnetwork.domain.Offre;
import ma.emsi.pfa.itnetwork.domain.Utilisateur;
import ma.emsi.pfa.itnetwork.domain.enums.RoleUtilisateur;
import ma.emsi.pfa.itnetwork.domain.enums.StatutContenu;
import ma.emsi.pfa.itnetwork.domain.enums.TypeOffre;
import ma.emsi.pfa.itnetwork.dto.OffreDtos.CreateOffreRequest;
import ma.emsi.pfa.itnetwork.dto.OffreDtos.OffreResponse;
import ma.emsi.pfa.itnetwork.exception.AccessDeniedBusinessException;
import ma.emsi.pfa.itnetwork.exception.ResourceNotFoundException;
import ma.emsi.pfa.itnetwork.repository.OffreRepository;
import ma.emsi.pfa.itnetwork.repository.UtilisateurRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

@Service
@RequiredArgsConstructor
public class OffreService {

    private final OffreRepository offreRepository;
    private final UtilisateurRepository utilisateurRepository;
    private final ModerationAutoService moderationAutoService;

    @Transactional(readOnly = true)
    public List<OffreResponse> listerOffres(TypeOffre type) {
        List<Offre> offres = (type == null)
                ? offreRepository.findByStatutNotOrderByDatePublicationDesc(StatutContenu.MASQUE)
                : offreRepository.findByStatutNotAndTypeOrderByDatePublicationDesc(StatutContenu.MASQUE, type);
        return offres.stream().map(this::toOffreResponse).toList();
    }

    @Transactional(readOnly = true)
    public List<OffreResponse> listerMesOffres(Long recruteurId) {
        return offreRepository.findByAuteurIdOrderByDatePublicationDesc(recruteurId)
                .stream()
                .map(this::toOffreResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public OffreResponse getOffre(Long offreId) {
        Offre offre = offreRepository.findById(offreId)
                .orElseThrow(() -> new ResourceNotFoundException("Offre introuvable."));
        return toOffreResponse(offre);
    }

    @Transactional
    public OffreResponse publierOffre(Long recruteurId, CreateOffreRequest request) {
        Utilisateur recruteur = utilisateurRepository.findById(recruteurId)
                .orElseThrow(() -> new ResourceNotFoundException("Utilisateur introuvable."));
        if (recruteur.getRole() != RoleUtilisateur.RESP_ENTREPRISE) {
            throw new AccessDeniedBusinessException("Seul un responsable d'entreprise peut publier une offre.");
        }

        ma.emsi.pfa.itnetwork.domain.enums.StatutContenu statutInitial =
                moderationAutoService.evaluerStatutInitial(request.titre() + " " + request.contenu());

        Offre offre = Offre.builder()
                .auteur(recruteur)
                .titre(request.titre().trim())
                .contenu(request.contenu().trim())
                .type(request.type())
                .dateLimite(request.dateLimite())
                .localisation(clean(request.localisation()))
                .duree(clean(request.duree()))
                .competencesRequises(clean(request.competencesRequises()))
                .datePublication(LocalDateTime.now())
                .statut(statutInitial)
                .build();

        return toOffreResponse(offreRepository.save(offre));
    }

    public OffreResponse toOffreResponse(Offre offre) {
        return new OffreResponse(
                offre.getId(),
                offre.getAuteur().getId(),
                offre.getAuteur().getNom(),
                offre.getTitre(),
                offre.getContenu(),
                offre.getType(),
                offre.getDateLimite(),
                offre.estOuverte(),
                offre.getDatePublication(),
                offre.getStatut(),
                offre.getCandidatures().size(),
                offre.getLocalisation(),
                offre.getDuree(),
                offre.getCompetencesRequises()
        );
    }

    private static String clean(String value) {
        if (value == null) return null;
        String t = value.trim();
        return t.isEmpty() ? null : t;
    }
}
