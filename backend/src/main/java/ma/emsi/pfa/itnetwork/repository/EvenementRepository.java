package ma.emsi.pfa.itnetwork.repository;

import ma.emsi.pfa.itnetwork.domain.Evenement;
import ma.emsi.pfa.itnetwork.domain.enums.StatutContenu;
import ma.emsi.pfa.itnetwork.domain.enums.TypeEvenement;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface EvenementRepository extends JpaRepository<Evenement, Long> {
    List<Evenement> findByStatutNotOrderByDateEvenementAsc(StatutContenu statut);
    List<Evenement> findByStatutNotAndTypeEvenementOrderByDateEvenementAsc(StatutContenu statut, TypeEvenement type);
}
