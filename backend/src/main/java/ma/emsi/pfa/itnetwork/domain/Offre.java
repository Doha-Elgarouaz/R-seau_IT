package ma.emsi.pfa.itnetwork.domain;

import jakarta.persistence.*;
import lombok.*;
import lombok.experimental.SuperBuilder;
import ma.emsi.pfa.itnetwork.domain.enums.TypeOffre;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "offre")
@PrimaryKeyJoinColumn(name = "id_post")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@SuperBuilder
public class Offre extends Post {

    @Column(nullable = false, length = 200)
    private String titre;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private TypeOffre type;

    @Column(name = "date_limite", nullable = false)
    private LocalDate dateLimite;

    @Column(length = 120)
    private String localisation;

    @Column(length = 80)
    private String duree;

    @Column(name = "competences_requises", length = 500)
    private String competencesRequises;

    @OneToMany(mappedBy = "offre", cascade = CascadeType.ALL, orphanRemoval = true)
    @Builder.Default
    private List<Candidature> candidatures = new ArrayList<>();

    /**
     * Pattern GRASP Expert en information :
     * Offre détient dateLimite et détermine si elle est encore ouverte aux candidatures.
     */
    public boolean estOuverte() {
        return dateLimite != null && !LocalDate.now().isAfter(dateLimite);
    }
}
