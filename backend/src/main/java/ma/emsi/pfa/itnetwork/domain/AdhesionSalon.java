package ma.emsi.pfa.itnetwork.domain;

import jakarta.persistence.*;
import lombok.*;
import ma.emsi.pfa.itnetwork.domain.enums.StatutAdhesion;

import java.time.LocalDateTime;

@Entity
@Table(name = "adhesion_salon")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class AdhesionSalon {

    @EmbeddedId
    private AdhesionSalonId id;

    @ManyToOne(fetch = FetchType.LAZY)
    @MapsId("idUtilisateur")
    @JoinColumn(name = "id_utilisateur")
    private Utilisateur utilisateur;

    @ManyToOne(fetch = FetchType.LAZY)
    @MapsId("idSalon")
    @JoinColumn(name = "id_salon")
    private Salon salon;

    @Column(name = "date_adhesion", nullable = false)
    private LocalDateTime dateAdhesion;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private StatutAdhesion statut;
}
