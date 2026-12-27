package ma.emsi.pfa.itnetwork.domain;

import jakarta.persistence.*;
import lombok.*;
import ma.emsi.pfa.itnetwork.domain.enums.StatutCandidature;

import java.time.LocalDateTime;

@Entity
@Table(
    name = "candidature",
    uniqueConstraints = @UniqueConstraint(name = "uq_candidature_offre_utilisateur", columnNames = {"id_offre", "id_utilisateur"})
)
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Candidature {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_candidature")
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "id_offre", nullable = false)
    private Offre offre;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "id_utilisateur", nullable = false)
    private Utilisateur candidat;

    @Column(name = "date_envoi", nullable = false)
    private LocalDateTime dateEnvoi;

    @Column(nullable = false, length = 500)
    private String cv;

    @Column(columnDefinition = "TEXT")
    private String message;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private StatutCandidature statut;

    @Column(name = "date_entretien")
    private LocalDateTime dateEntretien;

    @Column(name = "note_recruteur", length = 500)
    private String noteRecruteur;

    public void consulterParRecruteur() {
        if (this.statut == StatutCandidature.EN_ATTENTE) {
            this.statut = StatutCandidature.EN_COURS_EXAMEN;
        }
    }

    public void retirerParCandidat() {
        if (this.statut != StatutCandidature.EN_ATTENTE) {
            throw new IllegalStateException("Une candidature ne peut être retirée qu'au statut EN_ATTENTE.");
        }
        this.statut = StatutCandidature.RETIREE;
    }

    public void preselectionner() {
        if (isFinalState()) {
            throw new IllegalStateException("Transition vers PRESELECTIONNEE invalide depuis l'état " + this.statut);
        }
        this.statut = StatutCandidature.PRESELECTIONNEE;
    }

    public void planifierEntretien(LocalDateTime dateEntretien, String note) {
        if (isFinalState()) {
            throw new IllegalStateException("Transition vers ENTRETIEN invalide depuis l'état " + this.statut);
        }
        this.statut = StatutCandidature.ENTRETIEN;
        this.dateEntretien = dateEntretien;
        this.noteRecruteur = note;
    }

    public void accepter() {
        if (isFinalState()) {
            throw new IllegalStateException("Transition vers ACCEPTEE invalide depuis l'état " + this.statut);
        }
        this.statut = StatutCandidature.ACCEPTEE;
    }

    public void refuser() {
        if (isFinalState()) {
            throw new IllegalStateException("Transition vers REFUSEE invalide depuis l'état " + this.statut);
        }
        this.statut = StatutCandidature.REFUSEE;
    }

    private boolean isFinalState() {
        return this.statut == StatutCandidature.ACCEPTEE
                || this.statut == StatutCandidature.REFUSEE
                || this.statut == StatutCandidature.RETIREE;
    }
}
