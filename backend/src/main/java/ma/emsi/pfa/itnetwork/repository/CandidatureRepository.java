package ma.emsi.pfa.itnetwork.repository;

import ma.emsi.pfa.itnetwork.domain.Candidature;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface CandidatureRepository extends JpaRepository<Candidature, Long> {
    boolean existsByOffreIdAndCandidatId(Long offreId, Long candidatId);
    List<Candidature> findByCandidatIdOrderByDateEnvoiDesc(Long candidatId);
    List<Candidature> findByOffreIdOrderByDateEnvoiDesc(Long offreId);
}
