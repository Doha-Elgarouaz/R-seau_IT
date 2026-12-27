package ma.emsi.pfa.itnetwork.domain;

import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDateTime;

@Entity
@Table(name = "notification")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Notification {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "id_destinataire", nullable = false)
    private Utilisateur destinataire;

    @Column(nullable = false, length = 500)
    private String contenu;

    @Column(nullable = false)
    private boolean lue;

    @Column(name = "date_creation", nullable = false)
    private LocalDateTime dateCreation;
}
