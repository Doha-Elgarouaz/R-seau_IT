package ma.emsi.pfa.itnetwork.domain;

import jakarta.persistence.*;
import lombok.*;
import lombok.experimental.SuperBuilder;
import ma.emsi.pfa.itnetwork.domain.enums.TypeEvenement;

import java.time.LocalDateTime;
import java.util.HashSet;
import java.util.Set;

/**
 * Perspective d'évolution du rapport PFA (p. 20 & p. 33) :
 * Spécialisation Événement héritant de Post pour hackathons, conférences et meetups IT.
 */
@Entity
@Table(name = "evenement")
@PrimaryKeyJoinColumn(name = "id_post")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@SuperBuilder
public class Evenement extends Post {

    @Column(nullable = false, length = 200)
    private String titre;

    @Enumerated(EnumType.STRING)
    @Column(name = "type_evenement", nullable = false, length = 30)
    private TypeEvenement typeEvenement;

    @Column(name = "date_evenement", nullable = false)
    private LocalDateTime dateEvenement;

    @Column(nullable = false, length = 150)
    private String lieu;

    @Column(name = "lien_visio", length = 250)
    private String lienVisio;

    @Column(name = "capacite_max")
    private Integer capaciteMax;

    @ManyToMany
    @JoinTable(
            name = "inscription_evenement",
            joinColumns = @JoinColumn(name = "id_evenement"),
            inverseJoinColumns = @JoinColumn(name = "id_utilisateur")
    )
    @Builder.Default
    private Set<Utilisateur> participants = new HashSet<>();
}
