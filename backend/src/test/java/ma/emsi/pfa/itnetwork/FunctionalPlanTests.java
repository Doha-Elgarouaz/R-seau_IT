package ma.emsi.pfa.itnetwork;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import ma.emsi.pfa.itnetwork.ai.FournisseurLLM;
import ma.emsi.pfa.itnetwork.domain.Compte;
import ma.emsi.pfa.itnetwork.domain.Offre;
import ma.emsi.pfa.itnetwork.domain.Utilisateur;
import ma.emsi.pfa.itnetwork.domain.enums.RoleUtilisateur;
import ma.emsi.pfa.itnetwork.domain.enums.StatutContenu;
import ma.emsi.pfa.itnetwork.domain.enums.TypeOffre;
import ma.emsi.pfa.itnetwork.repository.*;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/**
 * Validation bout-en-bout des 9 cas de tests fonctionnels (T1 à T9 - Tableau 18 du rapport PFA).
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class FunctionalPlanTests {

    @TestConfiguration
    static class FailingProviderConfig {
        @Bean
        FournisseurLLM failingLlmForTest() {
            return new FournisseurLLM() {
                @Override
                public String nomFournisseur() {
                    return "failing";
                }

                @Override
                public String genererReponse(String action, String themeSalon, List<String> contexteAnonymise, String promptUtilisateur) {
                    throw new RuntimeException("Service externe hors ligne");
                }
            };
        }
    }

    @Autowired private MockMvc mockMvc;
    @Autowired private ObjectMapper objectMapper;
    @Autowired private UtilisateurRepository utilisateurRepository;
    @Autowired private OffreRepository offreRepository;
    @Autowired private NotificationRepository notificationRepository;
    @Autowired private CandidatureRepository candidatureRepository;
    @Autowired private PostRepository postRepository;
    @Autowired private SalonRepository salonRepository;
    @Autowired private PasswordEncoder passwordEncoder;

    private String tokenCandidat;
    private String tokenRecruteur;
    private String tokenAdmin;
    private Utilisateur recruteur;

    @BeforeEach
    void setUp() throws Exception {
        candidatureRepository.deleteAll();
        notificationRepository.deleteAll();
        salonRepository.deleteAll();
        offreRepository.deleteAll();
        postRepository.deleteAll();
        utilisateurRepository.deleteAll();

        createUser("Candidat Test", "cand@test.ma", RoleUtilisateur.CANDIDAT);
        recruteur = createUser("Recruteur Test", "rec@test.ma", RoleUtilisateur.RESP_ENTREPRISE);
        createUser("Admin Test", "admin@test.ma", RoleUtilisateur.ADMIN);

        tokenCandidat = login("cand@test.ma");
        tokenRecruteur = login("rec@test.ma");
        tokenAdmin = login("admin@test.ma");
    }

    private Utilisateur createUser(String nom, String email, RoleUtilisateur role) {
        Utilisateur u = Utilisateur.builder().nom(nom).role(role).build();
        Compte c = Compte.builder()
                .utilisateur(u)
                .email(email)
                .motDePasseHash(passwordEncoder.encode("secret123"))
                .dateInscription(LocalDateTime.now())
                .build();
        u.setCompte(c);
        return utilisateurRepository.save(u);
    }

    private String login(String email) throws Exception {
        MvcResult result = mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"" + email + "\",\"motDePasse\":\"secret123\"}"))
                .andExpect(status().isOk())
                .andReturn();
        return objectMapper.readTree(result.getResponse().getContentAsString()).get("token").asText();
    }

    @Test
    void t1_publierPostValide_et_t2_publierPostVide() throws Exception {
        // T1 : Publier un post valide -> enregistré (PUBLIE) et affiché dans le fil
        mockMvc.perform(post("/api/posts")
                        .header("Authorization", "Bearer " + tokenCandidat)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"contenu\":\"Mon premier retour technique Java 21\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.statut").value("PUBLIE"))
                .andExpect(jsonPath("$.contenu").value("Mon premier retour technique Java 21"));

        mockMvc.perform(get("/api/posts"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1));

        // T2 : Publier un post vide -> rejet 400
        mockMvc.perform(post("/api/posts")
                        .header("Authorization", "Bearer " + tokenCandidat)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"contenu\":\"   \"}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void t3_postulerOffreOuverte_t4_doubleCandidature_t5_offreCloturee_t6_retirerCandidature() throws Exception {
        Offre offreOuverte = offreRepository.save(Offre.builder()
                .auteur(recruteur)
                .titre("Stage Spring Boot")
                .contenu("Stage PFE 6 mois")
                .type(TypeOffre.STAGE)
                .dateLimite(LocalDate.now().plusDays(10))
                .datePublication(LocalDateTime.now())
                .statut(StatutContenu.PUBLIE)
                .build());

        Offre offreCloturee = offreRepository.save(Offre.builder()
                .auteur(recruteur)
                .titre("Offre expirée")
                .contenu("Clôturée")
                .type(TypeOffre.EMPLOI)
                .dateLimite(LocalDate.now().minusDays(2))
                .datePublication(LocalDateTime.now().minusDays(10))
                .statut(StatutContenu.PUBLIE)
                .build());

        MockMultipartFile cv = new MockMultipartFile("cv", "mon_cv.pdf", "application/pdf", "%PDF-1.4 demo".getBytes());

        // T3 : Postuler à une offre ouverte -> EN_ATTENTE + notification recruteur
        MvcResult postuleRes = mockMvc.perform(multipart("/api/candidatures/offres/" + offreOuverte.getId())
                        .file(cv)
                        .param("message", "Motivé pour le stage")
                        .header("Authorization", "Bearer " + tokenCandidat))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.statut").value("EN_ATTENTE"))
                .andReturn();

        Long candidatureId = objectMapper.readTree(postuleRes.getResponse().getContentAsString()).get("id").asLong();
        assertThat(notificationRepository.findByDestinataireIdOrderByDateCreationDesc(recruteur.getId())).hasSize(1);

        // T4 : Double candidature -> refus 400
        mockMvc.perform(multipart("/api/candidatures/offres/" + offreOuverte.getId())
                        .file(cv)
                        .param("message", "Deuxième essai")
                        .header("Authorization", "Bearer " + tokenCandidat))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Vous avez déjà postulé à cette offre."));

        // T5 : Postuler à une offre clôturée -> refus 400 (E1)
        mockMvc.perform(multipart("/api/candidatures/offres/" + offreCloturee.getId())
                        .file(cv)
                        .param("message", "Trop tard")
                        .header("Authorization", "Bearer " + tokenCandidat))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Offre clôturée : la date limite de candidature est dépassée."));

        // T6 : Retirer une candidature avant examen -> RETIREE
        mockMvc.perform(patch("/api/candidatures/" + candidatureId + "/retirer")
                        .header("Authorization", "Bearer " + tokenCandidat))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.statut").value("RETIREE"));
    }

    @Test
    void t7_rejoindreSalonPrive_et_t8_assistantFonctionnelEtSessionChat() throws Exception {
        // Création d'un salon privé par le recruteur
        MvcResult salonRes = mockMvc.perform(post("/api/salons")
                        .header("Authorization", "Bearer " + tokenRecruteur)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"nom\":\"Salon Privé Architecture\",\"theme\":\"Microservices\",\"visibilite\":\"PRIVE\"}"))
                .andExpect(status().isCreated())
                .andReturn();
        Long salonPriveId = objectMapper.readTree(salonRes.getResponse().getContentAsString()).get("id").asLong();

        // T7 : Rejoindre un salon privé -> statut EN_ATTENTE
        mockMvc.perform(post("/api/salons/" + salonPriveId + "/rejoindre")
                        .header("Authorization", "Bearer " + tokenCandidat))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.statut").value("EN_ATTENTE"));

        // Création d'un salon public pour tester session + assistant IA
        MvcResult publicRes = mockMvc.perform(post("/api/salons")
                        .header("Authorization", "Bearer " + tokenCandidat)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"nom\":\"Entraide Java\",\"theme\":\"Spring Boot\",\"visibilite\":\"PUBLIC\"}"))
                .andExpect(status().isCreated())
                .andReturn();
        Long salonPublicId = objectMapper.readTree(publicRes.getResponse().getContentAsString()).get("id").asLong();

        MvcResult sessionRes = mockMvc.perform(get("/api/salons/" + salonPublicId + "/session-active")
                        .header("Authorization", "Bearer " + tokenCandidat))
                .andExpect(status().isOk())
                .andReturn();
        Long sessionId = objectMapper.readTree(sessionRes.getResponse().getContentAsString()).get("id").asLong();

        mockMvc.perform(post("/api/salons/sessions/" + sessionId + "/messages")
                        .header("Authorization", "Bearer " + tokenCandidat)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"contenu\":\"Comment sécuriser une API REST avec JWT ?\"}"))
                .andExpect(status().isCreated());

        // Assistant IA (mode local) génère un message IA
        mockMvc.perform(post("/api/salons/sessions/" + sessionId + "/assistant")
                        .header("Authorization", "Bearer " + tokenCandidat)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"action\":\"RESUMER\",\"prompt\":\"\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.disponible").value(true))
                .andExpect(jsonPath("$.messageIA.estGenereParIA").value(true));
    }

    @Test
    void t9_controleAccesModeration() throws Exception {
        // T9 : CANDIDAT ou RESP_ENTREPRISE -> 403 Forbidden
        mockMvc.perform(get("/api/moderation/signalements")
                        .header("Authorization", "Bearer " + tokenCandidat))
                .andExpect(status().isForbidden());

        mockMvc.perform(get("/api/moderation/signalements")
                        .header("Authorization", "Bearer " + tokenRecruteur))
                .andExpect(status().isForbidden());

        // ADMIN -> 200 OK
        MvcResult adminRes = mockMvc.perform(get("/api/moderation/signalements")
                        .header("Authorization", "Bearer " + tokenAdmin))
                .andExpect(status().isOk())
                .andReturn();
        JsonNode root = objectMapper.readTree(adminRes.getResponse().getContentAsString());
        assertThat(root.has("posts")).isTrue();
    }
}
