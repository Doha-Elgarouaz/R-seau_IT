package ma.emsi.pfa.itnetwork.domain;

import jakarta.persistence.*;
import lombok.*;
import ma.emsi.pfa.itnetwork.domain.enums.StatutSalon;
import ma.emsi.pfa.itnetwork.domain.enums.VisibiliteSalon;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "salon")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Salon {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_salon")
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "id_createur", nullable = false)
    private Utilisateur createur;

    @Column(nullable = false, length = 120)
    private String nom;

    @Column(nullable = false, length = 150)
    private String theme;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private VisibiliteSalon visibilite;

    @Column(name = "date_creation", nullable = false)
    private LocalDateTime dateCreation;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private StatutSalon statut;

    @OneToMany(mappedBy = "salon", cascade = CascadeType.ALL, orphanRemoval = true)
    @Builder.Default
    private List<SessionChat> sessions = new ArrayList<>();

    @OneToMany(mappedBy = "salon", cascade = CascadeType.ALL, orphanRemoval = true)
    @Builder.Default
    private List<AdhesionSalon> adhesions = new ArrayList<>();
}
