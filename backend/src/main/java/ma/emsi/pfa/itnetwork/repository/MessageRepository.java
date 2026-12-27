package ma.emsi.pfa.itnetwork.repository;

import ma.emsi.pfa.itnetwork.domain.Message;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface MessageRepository extends JpaRepository<Message, Long> {
    List<Message> findBySessionIdOrderByDateMessageAsc(Long sessionId);
}
