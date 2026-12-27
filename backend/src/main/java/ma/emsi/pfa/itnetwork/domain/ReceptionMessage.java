package ma.emsi.pfa.itnetwork.domain;

import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDateTime;

@Entity
@Table(name = "reception_message")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ReceptionMessage {

    @EmbeddedId
    private ReceptionMessageId id;

    @ManyToOne(fetch = FetchType.LAZY)
    @MapsId("idMessage")
    @JoinColumn(name = "id_message")
    private Message message;

    @ManyToOne(fetch = FetchType.LAZY)
    @MapsId("idUtilisateur")
    @JoinColumn(name = "id_utilisateur")
    private Utilisateur recepteur;

    @Column(name = "date_lecture")
    private LocalDateTime dateLecture;
}
