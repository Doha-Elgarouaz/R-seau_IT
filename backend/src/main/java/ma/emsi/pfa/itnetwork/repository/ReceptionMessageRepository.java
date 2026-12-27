package ma.emsi.pfa.itnetwork.repository;

import ma.emsi.pfa.itnetwork.domain.ReceptionMessage;
import ma.emsi.pfa.itnetwork.domain.ReceptionMessageId;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ReceptionMessageRepository extends JpaRepository<ReceptionMessage, ReceptionMessageId> {
}
