package ma.emsi.pfa.itnetwork.domain;

import jakarta.persistence.*;
import lombok.*;
import ma.emsi.pfa.itnetwork.domain.enums.RoleUtilisateur;

@Entity
@Table(name = "utilisateur")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Utilisateur {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_utilisateur")
    private Long id;

    @Column(nullable = false, length = 120)
    private String nom;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private RoleUtilisateur role;

    @Column(name = "titre_profil", length = 160)
    private String titreProfil;

    @Column(columnDefinition = "TEXT")
    private String bio;

    @Column(length = 600)
    private String competences;

    @Column(name = "github_url", length = 250)
    private String githubUrl;

    @Column(name = "linkedin_url", length = 250)
    private String linkedinUrl;

    @Column(columnDefinition = "TEXT")
    private String projets;

    @OneToOne(mappedBy = "utilisateur", cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.LAZY)
    private Compte compte;
}
