package ma.emsi.pfa.itnetwork.repository;

import ma.emsi.pfa.itnetwork.domain.Offre;
import ma.emsi.pfa.itnetwork.domain.enums.StatutContenu;
import ma.emsi.pfa.itnetwork.domain.enums.TypeOffre;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface OffreRepository extends JpaRepository<Offre, Long> {
    List<Offre> findByStatutNotOrderByDatePublicationDesc(StatutContenu statut);
    List<Offre> findByStatutNotAndTypeOrderByDatePublicationDesc(StatutContenu statut, TypeOffre type);
    List<Offre> findByAuteurIdOrderByDatePublicationDesc(Long auteurId);
}
