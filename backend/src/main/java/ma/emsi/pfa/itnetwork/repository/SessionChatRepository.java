package ma.emsi.pfa.itnetwork.repository;

import ma.emsi.pfa.itnetwork.domain.SessionChat;
import ma.emsi.pfa.itnetwork.domain.enums.StatutSession;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface SessionChatRepository extends JpaRepository<SessionChat, Long> {
    List<SessionChat> findBySalonIdOrderByDateDebutDesc(Long salonId);
    Optional<SessionChat> findFirstBySalonIdAndStatutOrderByDateDebutDesc(Long salonId, StatutSession statut);
}
