package ma.emsi.pfa.itnetwork.service;

import lombok.RequiredArgsConstructor;
import ma.emsi.pfa.itnetwork.domain.Commentaire;
import ma.emsi.pfa.itnetwork.domain.Post;
import ma.emsi.pfa.itnetwork.domain.Salon;
import ma.emsi.pfa.itnetwork.domain.enums.StatutContenu;
import ma.emsi.pfa.itnetwork.domain.enums.StatutSalon;
import ma.emsi.pfa.itnetwork.dto.ModerationDtos.ModerationQueueResponse;
import ma.emsi.pfa.itnetwork.dto.ModerationDtos.SignalementItem;
import ma.emsi.pfa.itnetwork.exception.BusinessException;
import ma.emsi.pfa.itnetwork.exception.ResourceNotFoundException;
import ma.emsi.pfa.itnetwork.repository.CommentaireRepository;
import ma.emsi.pfa.itnetwork.repository.PostRepository;
import ma.emsi.pfa.itnetwork.repository.SalonRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
public class ModerationService {

    private final PostRepository postRepository;
    private final CommentaireRepository commentaireRepository;
    private final SalonRepository salonRepository;

    @Transactional(readOnly = true)
    public ModerationQueueResponse listerContenusSignales() {
        List<SignalementItem> posts = postRepository.findByStatutOrderByDatePublicationDesc(StatutContenu.SIGNALE)
                .stream()
                .map(p -> new SignalementItem("POST", p.getId(), p.getAuteur().getNom(), p.getContenu(), p.getDatePublication(), p.getStatut().name()))
                .toList();

        List<SignalementItem> commentaires = commentaireRepository.findByStatutOrderByDateCommentaireDesc(StatutContenu.SIGNALE)
                .stream()
                .map(c -> new SignalementItem("COMMENTAIRE", c.getId(), c.getAuteur().getNom(), c.getTexte(), c.getDateCommentaire(), c.getStatut().name()))
                .toList();

        List<SignalementItem> salons = salonRepository.findByStatutOrderByDateCreationDesc(StatutSalon.SIGNALE)
                .stream()
                .map(s -> new SignalementItem("SALON", s.getId(), s.getCreateur().getNom(), s.getNom() + " — " + s.getTheme(), s.getDateCreation(), s.getStatut().name()))
                .toList();

        return new ModerationQueueResponse(posts, commentaires, salons);
    }

    @Transactional
    public void modererPost(Long postId, String action) {
        Post post = postRepository.findById(postId)
                .orElseThrow(() -> new ResourceNotFoundException("Post introuvable."));
        switch (action.toUpperCase()) {
            case "VALIDER" -> {
                post.setStatut(StatutContenu.PUBLIE);
                postRepository.save(post);
            }
            case "MASQUER" -> {
                post.setStatut(StatutContenu.MASQUE);
                postRepository.save(post);
            }
            case "SUPPRIMER" -> postRepository.delete(post);
            default -> throw new BusinessException("Action de modération invalide : " + action);
        }
    }

    @Transactional
    public void modererCommentaire(Long commentId, String action) {
        Commentaire commentaire = commentaireRepository.findById(commentId)
                .orElseThrow(() -> new ResourceNotFoundException("Commentaire introuvable."));
        switch (action.toUpperCase()) {
            case "VALIDER" -> {
                commentaire.setStatut(StatutContenu.PUBLIE);
                commentaireRepository.save(commentaire);
            }
            case "MASQUER" -> {
                commentaire.setStatut(StatutContenu.MASQUE);
                commentaireRepository.save(commentaire);
            }
            case "SUPPRIMER" -> commentaireRepository.delete(commentaire);
            default -> throw new BusinessException("Action de modération invalide : " + action);
        }
    }

    @Transactional
    public void modererSalon(Long salonId, String action) {
        Salon salon = salonRepository.findById(salonId)
                .orElseThrow(() -> new ResourceNotFoundException("Salon introuvable."));
        switch (action.toUpperCase()) {
            case "VALIDER" -> {
                salon.setStatut(StatutSalon.ACTIF);
                salonRepository.save(salon);
            }
            case "MASQUER" -> {
                salon.setStatut(StatutSalon.MASQUE);
                salonRepository.save(salon);
            }
            case "SUPPRIMER" -> salonRepository.delete(salon);
            default -> throw new BusinessException("Action de modération invalide : " + action);
        }
    }
}
