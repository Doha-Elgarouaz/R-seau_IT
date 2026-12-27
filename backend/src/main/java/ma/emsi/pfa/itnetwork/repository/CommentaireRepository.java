package ma.emsi.pfa.itnetwork.repository;

import ma.emsi.pfa.itnetwork.domain.Commentaire;
import ma.emsi.pfa.itnetwork.domain.enums.StatutContenu;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface CommentaireRepository extends JpaRepository<Commentaire, Long> {
    List<Commentaire> findByPostIdAndStatutNotOrderByDateCommentaireAsc(Long postId, StatutContenu statut);
    List<Commentaire> findByStatutOrderByDateCommentaireDesc(StatutContenu statut);
}
