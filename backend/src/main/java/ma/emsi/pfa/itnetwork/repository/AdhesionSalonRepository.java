package ma.emsi.pfa.itnetwork.repository;

import ma.emsi.pfa.itnetwork.domain.AdhesionSalon;
import ma.emsi.pfa.itnetwork.domain.AdhesionSalonId;
import ma.emsi.pfa.itnetwork.domain.enums.StatutAdhesion;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface AdhesionSalonRepository extends JpaRepository<AdhesionSalon, AdhesionSalonId> {
    List<AdhesionSalon> findBySalonId(Long salonId);
    List<AdhesionSalon> findBySalonIdAndStatut(Long salonId, StatutAdhesion statut);
    List<AdhesionSalon> findByUtilisateurId(Long utilisateurId);
}
