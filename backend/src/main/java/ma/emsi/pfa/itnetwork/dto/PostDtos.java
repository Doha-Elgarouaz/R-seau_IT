package ma.emsi.pfa.itnetwork.dto;

import jakarta.validation.constraints.NotBlank;
import ma.emsi.pfa.itnetwork.domain.enums.RoleUtilisateur;
import ma.emsi.pfa.itnetwork.domain.enums.StatutContenu;

import java.time.LocalDateTime;
import java.util.List;

public final class PostDtos {
    private PostDtos() {}

    public record CreatePostRequest(
            @NotBlank(message = "Le contenu du post ne peut pas être vide.") String contenu
    ) {}

    public record CreateCommentRequest(
            @NotBlank(message = "Le commentaire ne peut pas être vide.") String texte
    ) {}

    public record CommentResponse(
            Long id,
            Long postId,
            Long auteurId,
            String auteurNom,
            RoleUtilisateur auteurRole,
            String texte,
            LocalDateTime dateCommentaire,
            StatutContenu statut
    ) {}

    public record PostResponse(
            Long id,
            Long auteurId,
            String auteurNom,
            RoleUtilisateur auteurRole,
            String contenu,
            LocalDateTime datePublication,
            StatutContenu statut,
            boolean estOffre,
            List<CommentResponse> commentaires
    ) {}
}
