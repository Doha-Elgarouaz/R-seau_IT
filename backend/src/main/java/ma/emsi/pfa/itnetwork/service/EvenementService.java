package ma.emsi.pfa.itnetwork.service;

import lombok.RequiredArgsConstructor;
import ma.emsi.pfa.itnetwork.domain.Evenement;
import ma.emsi.pfa.itnetwork.domain.Utilisateur;
import ma.emsi.pfa.itnetwork.domain.enums.StatutContenu;
import ma.emsi.pfa.itnetwork.domain.enums.TypeEvenement;
import ma.emsi.pfa.itnetwork.dto.EvenementDtos.CreateEvenementRequest;
import ma.emsi.pfa.itnetwork.dto.EvenementDtos.EvenementResponse;
import ma.emsi.pfa.itnetwork.exception.BusinessException;
import ma.emsi.pfa.itnetwork.exception.ResourceNotFoundException;
import ma.emsi.pfa.itnetwork.repository.EvenementRepository;
import ma.emsi.pfa.itnetwork.repository.UtilisateurRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

@Service
@RequiredArgsConstructor
public class EvenementService {

    private final EvenementRepository evenementRepository;
    private final UtilisateurRepository utilisateurRepository;

    @Transactional(readOnly = true)
    public List<EvenementResponse> listerEvenements(TypeEvenement type, Long currentUserId) {
        List<Evenement> list = (type == null)
                ? evenementRepository.findByStatutNotOrderByDateEvenementAsc(StatutContenu.MASQUE)
                : evenementRepository.findByStatutNotAndTypeEvenementOrderByDateEvenementAsc(StatutContenu.MASQUE, type);
        return list.stream().map(e -> toResponse(e, currentUserId)).toList();
    }

    @Transactional
    public EvenementResponse creerEvenement(Long auteurId, CreateEvenementRequest request) {
        Utilisateur auteur = utilisateurRepository.findById(auteurId)
                .orElseThrow(() -> new ResourceNotFoundException("Utilisateur introuvable."));

        Evenement evenement = Evenement.builder()
                .auteur(auteur)
                .titre(request.titre().trim())
                .contenu(request.contenu().trim())
                .typeEvenement(request.typeEvenement())
                .dateEvenement(request.dateEvenement())
                .lieu(request.lieu().trim())
                .lienVisio(request.lienVisio() != null && !request.lienVisio().isBlank() ? request.lienVisio().trim() : null)
                .capaciteMax(request.capaciteMax())
                .datePublication(LocalDateTime.now())
                .statut(StatutContenu.PUBLIE)
                .build();
        evenement.getParticipants().add(auteur);
        return toResponse(evenementRepository.save(evenement), auteurId);
    }

    @Transactional
    public EvenementResponse participer(Long userId, Long evenementId) {
        Utilisateur user = utilisateurRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("Utilisateur introuvable."));
        Evenement ev = evenementRepository.findById(evenementId)
                .orElseThrow(() -> new ResourceNotFoundException("Événement introuvable."));

        if (!ev.getParticipants().contains(user)) {
            if (ev.getCapaciteMax() != null && ev.getParticipants().size() >= ev.getCapaciteMax()) {
                throw new BusinessException("Cet événement a atteint sa capacité maximale.");
            }
            ev.getParticipants().add(user);
            evenementRepository.save(ev);
        }
        return toResponse(ev, userId);
    }

    @Transactional
    public EvenementResponse annulerParticipation(Long userId, Long evenementId) {
        Utilisateur user = utilisateurRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("Utilisateur introuvable."));
        Evenement ev = evenementRepository.findById(evenementId)
                .orElseThrow(() -> new ResourceNotFoundException("Événement introuvable."));
        ev.getParticipants().remove(user);
        return toResponse(evenementRepository.save(ev), userId);
    }

    private EvenementResponse toResponse(Evenement ev, Long currentUserId) {
        boolean inscrit = currentUserId != null && ev.getParticipants().stream()
                .anyMatch(u -> u.getId().equals(currentUserId));
        return new EvenementResponse(
                ev.getId(),
                ev.getAuteur().getId(),
                ev.getAuteur().getNom(),
                ev.getTitre(),
                ev.getContenu(),
                ev.getTypeEvenement(),
                ev.getDateEvenement(),
                ev.getLieu(),
                ev.getLienVisio(),
                ev.getCapaciteMax(),
                ev.getParticipants().size(),
                inscrit,
                ev.getDatePublication(),
                ev.getStatut()
        );
    }
}
