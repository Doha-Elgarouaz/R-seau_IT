package ma.emsi.pfa.itnetwork.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;
import lombok.*;

import java.io.Serializable;

@Embeddable
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@EqualsAndHashCode
public class ReceptionMessageId implements Serializable {

    @Column(name = "id_message")
    private Long idMessage;

    @Column(name = "id_utilisateur")
    private Long idUtilisateur;
}
