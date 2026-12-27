package ma.emsi.pfa.itnetwork.repository;

import ma.emsi.pfa.itnetwork.domain.Post;
import ma.emsi.pfa.itnetwork.domain.enums.StatutContenu;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface PostRepository extends JpaRepository<Post, Long> {
    List<Post> findByStatutNotOrderByDatePublicationDesc(StatutContenu statut);
    List<Post> findByStatutOrderByDatePublicationDesc(StatutContenu statut);
}
