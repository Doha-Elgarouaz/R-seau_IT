package ma.emsi.pfa.itnetwork.service;

import lombok.RequiredArgsConstructor;
import ma.emsi.pfa.itnetwork.domain.Commentaire;
import ma.emsi.pfa.itnetwork.domain.Evenement;
import ma.emsi.pfa.itnetwork.domain.Offre;
import ma.emsi.pfa.itnetwork.domain.Post;
import ma.emsi.pfa.itnetwork.domain.Utilisateur;
import ma.emsi.pfa.itnetwork.domain.enums.StatutContenu;
import ma.emsi.pfa.itnetwork.dto.PostDtos.*;
import ma.emsi.pfa.itnetwork.exception.BusinessException;
import ma.emsi.pfa.itnetwork.exception.ResourceNotFoundException;
import ma.emsi.pfa.itnetwork.repository.CommentaireRepository;
import ma.emsi.pfa.itnetwork.repository.PostRepository;
import ma.emsi.pfa.itnetwork.repository.UtilisateurRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

@Service
@RequiredArgsConstructor
public class PostService {

    private final PostRepository postRepository;
    private final CommentaireRepository commentaireRepository;
    private final UtilisateurRepository utilisateurRepository;
    private final ModerationAutoService moderationAutoService;

    @Transactional(readOnly = true)
    public List<PostResponse> listerPostsPublics() {
        return postRepository.findByStatutNotOrderByDatePublicationDesc(StatutContenu.MASQUE)
                .stream()
                .filter(p -> !(p instanceof Offre) && !(p instanceof Evenement))
                .map(this::toPostResponse)
                .toList();
    }

    /**
     * Contrat de l'opération publierPost(contenu) (Tableau 11 du rapport PFA).
     */
    @Transactional
    public PostResponse publierPost(Long auteurId, String contenu) {
        if (contenu == null || contenu.trim().isEmpty()) {
            throw new BusinessException("Le contenu du post ne peut pas être vide.");
        }
        Utilisateur auteur = utilisateurRepository.findById(auteurId)
                .orElseThrow(() -> new ResourceNotFoundException("Auteur introuvable."));

        StatutContenu statutInitial = moderationAutoService.evaluerStatutInitial(contenu);

        Post post = Post.builder()
                .auteur(auteur)
                .contenu(contenu.trim())
                .datePublication(LocalDateTime.now())
                .statut(statutInitial)
                .build();

        return toPostResponse(postRepository.save(post));
    }

    @Transactional
    public CommentResponse ajouterCommentaire(Long auteurId, Long postId, String texte) {
        if (texte == null || texte.trim().isEmpty()) {
            throw new BusinessException("Le commentaire ne peut pas être vide.");
        }
        Utilisateur auteur = utilisateurRepository.findById(auteurId)
                .orElseThrow(() -> new ResourceNotFoundException("Auteur introuvable."));
        Post post = postRepository.findById(postId)
                .orElseThrow(() -> new ResourceNotFoundException("Post introuvable."));
        if (post.getStatut() == StatutContenu.MASQUE) {
            throw new BusinessException("Impossible de commenter un post masqué.");
        }

        StatutContenu statutComment = moderationAutoService.evaluerStatutInitial(texte);

        Commentaire commentaire = Commentaire.builder()
                .post(post)
                .auteur(auteur)
                .texte(texte.trim())
                .dateCommentaire(LocalDateTime.now())
                .statut(statutComment)
                .build();

        return toCommentResponse(commentaireRepository.save(commentaire));
    }

    @Transactional(readOnly = true)
    public List<CommentResponse> listerCommentaires(Long postId) {
        return commentaireRepository.findByPostIdAndStatutNotOrderByDateCommentaireAsc(postId, StatutContenu.MASQUE)
                .stream()
                .map(this::toCommentResponse)
                .toList();
    }

    @Transactional
    public void signalerPost(Long postId) {
        Post post = postRepository.findById(postId)
                .orElseThrow(() -> new ResourceNotFoundException("Post introuvable."));
        post.setStatut(StatutContenu.SIGNALE);
        postRepository.save(post);
    }

    @Transactional
    public void signalerCommentaire(Long commentId) {
        Commentaire commentaire = commentaireRepository.findById(commentId)
                .orElseThrow(() -> new ResourceNotFoundException("Commentaire introuvable."));
        commentaire.setStatut(StatutContenu.SIGNALE);
        commentaireRepository.save(commentaire);
    }

    private PostResponse toPostResponse(Post post) {
        List<CommentResponse> commentaires = commentaireRepository
                .findByPostIdAndStatutNotOrderByDateCommentaireAsc(post.getId(), StatutContenu.MASQUE)
                .stream()
                .map(this::toCommentResponse)
                .toList();
        return new PostResponse(
                post.getId(),
                post.getAuteur().getId(),
                post.getAuteur().getNom(),
                post.getAuteur().getRole(),
                post.getContenu(),
                post.getDatePublication(),
                post.getStatut(),
                post instanceof Offre,
                commentaires
        );
    }

    private CommentResponse toCommentResponse(Commentaire c) {
        return new CommentResponse(
                c.getId(),
                c.getPost().getId(),
                c.getAuteur().getId(),
                c.getAuteur().getNom(),
                c.getAuteur().getRole(),
                c.getTexte(),
                c.getDateCommentaire(),
                c.getStatut()
        );
    }
}
