package ma.emsi.pfa.itnetwork.repository;

import ma.emsi.pfa.itnetwork.domain.Salon;
import ma.emsi.pfa.itnetwork.domain.enums.StatutSalon;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface SalonRepository extends JpaRepository<Salon, Long> {
    List<Salon> findByStatutNotOrderByDateCreationDesc(StatutSalon statut);
    List<Salon> findByStatutOrderByDateCreationDesc(StatutSalon statut);
}
