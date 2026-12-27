package ma.emsi.pfa.itnetwork.domain;

import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "message")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Message {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_message")
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "id_session", nullable = false)
    private SessionChat session;

    /**
     * NULL autorisé si le message est généré par l'assistant LLM (estGenereParIA = true).
     */
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "id_emetteur")
    private Utilisateur emetteur;

    @Column(nullable = false, columnDefinition = "TEXT")
    private String contenu;

    @Column(name = "date_message", nullable = false)
    private LocalDateTime dateMessage;

    @Column(name = "est_genere_par_ia", nullable = false)
    private boolean estGenereParIA;

    @OneToMany(mappedBy = "message", cascade = CascadeType.ALL, orphanRemoval = true)
    @Builder.Default
    private List<ReceptionMessage> receptions = new ArrayList<>();
}
