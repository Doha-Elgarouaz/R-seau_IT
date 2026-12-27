package ma.emsi.pfa.itnetwork;

import ma.emsi.pfa.itnetwork.ai.AdaptateurLLM;
import ma.emsi.pfa.itnetwork.ai.FournisseurLLM;
import ma.emsi.pfa.itnetwork.domain.Candidature;
import ma.emsi.pfa.itnetwork.domain.Offre;
import ma.emsi.pfa.itnetwork.domain.enums.StatutCandidature;
import ma.emsi.pfa.itnetwork.domain.enums.TypeOffre;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class DomainUnitTest {

    @Test
    void offreEstOuverteRespecteDateLimite() {
        Offre ouverte = Offre.builder()
                .titre("Stage Java")
                .type(TypeOffre.STAGE)
                .dateLimite(LocalDate.now().plusDays(5))
                .build();
        Offre cloturee = Offre.builder()
                .titre("Stage expiré")
                .type(TypeOffre.STAGE)
                .dateLimite(LocalDate.now().minusDays(1))
                .build();

        assertThat(ouverte.estOuverte()).isTrue();
        assertThat(cloturee.estOuverte()).isFalse();
    }

    @Test
    void candidatureTransitionsSuiventDiagrammeEtats() {
        Candidature c = Candidature.builder()
                .statut(StatutCandidature.EN_ATTENTE)
                .build();

        c.consulterParRecruteur();
        assertThat(c.getStatut()).isEqualTo(StatutCandidature.EN_COURS_EXAMEN);

        assertThatThrownBy(c::retirerParCandidat)
                .isInstanceOf(IllegalStateException.class);

        c.preselectionner();
        assertThat(c.getStatut()).isEqualTo(StatutCandidature.PRESELECTIONNEE);

        c.planifierEntretien(java.time.LocalDateTime.now().plusDays(2), "Entretien technique");
        assertThat(c.getStatut()).isEqualTo(StatutCandidature.ENTRETIEN);

        c.accepter();
        assertThat(c.getStatut()).isEqualTo(StatutCandidature.ACCEPTEE);

        assertThatThrownBy(c::refuser)
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    void adaptateurLLMAnonymiseEtGereModeDegrade() {
        FournisseurLLM brokenProvider = new FournisseurLLM() {
            @Override
            public String nomFournisseur() {
                return "broken";
            }

            @Override
            public String genererReponse(String action, String themeSalon, List<String> contexteAnonymise, String promptUtilisateur) {
                throw new RuntimeException("Timeout API externe");
            }
        };

        AdaptateurLLM adaptateur = new AdaptateurLLM(List.of(brokenProvider), "broken");
        AdaptateurLLM.ResultatLLM res = adaptateur.solliciter(
                "RESUMER",
                "Java",
                List.of("Contactez moi sur test@emsi.ma ou 0612345678"),
                "Résumé ?"
        );

        assertThat(res.disponible()).isFalse();
        assertThat(res.avertissement()).contains("indisponible");

        FournisseurLLM echoProvider = new FournisseurLLM() {
            @Override
            public String nomFournisseur() {
                return "echo";
            }

            @Override
            public String genererReponse(String action, String themeSalon, List<String> contexteAnonymise, String promptUtilisateur) {
                return String.join("|", contexteAnonymise);
            }
        };
        AdaptateurLLM adaptateurOk = new AdaptateurLLM(List.of(echoProvider), "echo");
        AdaptateurLLM.ResultatLLM resOk = adaptateurOk.solliciter(
                "RESUMER",
                "Java",
                List.of("Email: doha@emsi.ma Tel: 0612345678"),
                ""
        );
        assertThat(resOk.disponible()).isTrue();
        assertThat(resOk.contenu()).contains("[EMAIL_MASQUE]").doesNotContain("doha@emsi.ma");
        assertThat(resOk.contenu()).contains("[TEL_MASQUE]").doesNotContain("0612345678");
    }

    @Test
    void pdfTextExtractorDetecteCompetencesIT() {
        ma.emsi.pfa.itnetwork.service.PdfTextExtractor extractor = new ma.emsi.pfa.itnetwork.service.PdfTextExtractor();
        byte[] fakePdf = "%PDF-1.4\nDeveloppeur Java Spring Boot React Docker PostgreSQL\n%%EOF"
                .getBytes(java.nio.charset.StandardCharsets.ISO_8859_1);
        List<String> skills = extractor.extractSkills(fakePdf);
        assertThat(skills).contains("Java", "Spring Boot", "React", "Docker", "PostgreSQL");
    }
}
