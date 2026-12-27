package ma.emsi.pfa.itnetwork;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import ma.emsi.pfa.itnetwork.domain.Compte;
import ma.emsi.pfa.itnetwork.domain.Utilisateur;
import ma.emsi.pfa.itnetwork.domain.enums.RoleUtilisateur;
import ma.emsi.pfa.itnetwork.repository.*;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.time.LocalDate;
import java.time.LocalDateTime;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/**
 * Couverture complète de bout en bout des 12 besoins fonctionnels (BF1 à BF12),
 * des contrôles RBAC, du matching IA, du pipeline candidat/recruteur et des salons intelligents.
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class FullApplicationE2ETest {

    @Autowired private MockMvc mockMvc;
    @Autowired private ObjectMapper objectMapper;
    @Autowired private UtilisateurRepository utilisateurRepository;
    @Autowired private OffreRepository offreRepository;
    @Autowired private CandidatureRepository candidatureRepository;
    @Autowired private NotificationRepository notificationRepository;
    @Autowired private SalonRepository salonRepository;
    @Autowired private PostRepository postRepository;
    @Autowired private PasswordEncoder passwordEncoder;

    private String tokenAdmin;

    @BeforeEach
    void cleanDatabase() throws Exception {
        candidatureRepository.deleteAll();
        notificationRepository.deleteAll();
        salonRepository.deleteAll();
        offreRepository.deleteAll();
        postRepository.deleteAll();
        utilisateurRepository.deleteAll();

        Utilisateur admin = Utilisateur.builder().nom("Admin Système").role(RoleUtilisateur.ADMIN).build();
        Compte compteAdmin = Compte.builder()
                .utilisateur(admin)
                .email("admin.e2e@itnet.ma")
                .motDePasseHash(passwordEncoder.encode("admin123"))
                .dateInscription(LocalDateTime.now())
                .build();
        admin.setCompte(compteAdmin);
        utilisateurRepository.save(admin);

        MvcResult adminLogin = mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"admin.e2e@itnet.ma\",\"motDePasse\":\"admin123\"}"))
                .andExpect(status().isOk())
                .andReturn();
        tokenAdmin = objectMapper.readTree(adminLogin.getResponse().getContentAsString()).get("token").asText();
    }

    @Test
    void parcoursCompletBF1aBF12() throws Exception {
        // --- BF1 : Inscription, sécurité rôle ADMIN interdit, profil développeur enrichi ---
        mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"nom\":\"Intrus\",\"email\":\"intrus@itnet.ma\",\"motDePasse\":\"secret123\",\"role\":\"ADMIN\"}"))
                .andExpect(status().isBadRequest());

        MvcResult regCand = mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"nom\":\"Salma Dev\",\"email\":\"salma@itnet.ma\",\"motDePasse\":\"secret123\",\"role\":\"CANDIDAT\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.role").value("CANDIDAT"))
                .andReturn();
        String tokenCandidat = objectMapper.readTree(regCand.getResponse().getContentAsString()).get("token").asText();

        MvcResult regRec = mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"nom\":\"Atlas Tech RH\",\"email\":\"rh@atlastech.ma\",\"motDePasse\":\"secret123\",\"role\":\"RESP_ENTREPRISE\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.role").value("RESP_ENTREPRISE"))
                .andReturn();
        String tokenRecruteur = objectMapper.readTree(regRec.getResponse().getContentAsString()).get("token").asText();

        // Mise à jour profil développeur enrichi
        mockMvc.perform(put("/api/auth/me")
                        .header("Authorization", "Bearer " + tokenCandidat)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"nom\":\"Salma Benali\",\"titreProfil\":\"Ingénieure Java / React\",\"competences\":\"Java, Spring Boot, React\",\"githubUrl\":\"https://github.com/salma\",\"projets\":\"IT-Network PFA\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.nom").value("Salma Benali"))
                .andExpect(jsonPath("$.competences").value("Java, Spring Boot, React"));

        // Recherche de talents côté recruteur (et 403 côté candidat)
        mockMvc.perform(get("/api/talents?tech=Spring")
                        .header("Authorization", "Bearer " + tokenCandidat))
                .andExpect(status().isForbidden());

        mockMvc.perform(get("/api/talents?tech=Spring")
                        .header("Authorization", "Bearer " + tokenRecruteur))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].nom").value("Salma Benali"));

        // Mauvais mot de passe -> 401
        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"salma@itnet.ma\",\"motDePasse\":\"mauvais\"}"))
                .andExpect(status().isUnauthorized());

        // --- BF2, BF3, BF4 : Posts, commentaires ---
        MvcResult postRes = mockMvc.perform(post("/api/posts")
                        .header("Authorization", "Bearer " + tokenCandidat)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"contenu\":\"Guide Spring Security JWT + React\"}"))
                .andExpect(status().isCreated())
                .andReturn();
        Long postId = objectMapper.readTree(postRes.getResponse().getContentAsString()).get("id").asLong();

        MvcResult commentRes = mockMvc.perform(post("/api/posts/" + postId + "/commentaires")
                        .header("Authorization", "Bearer " + tokenRecruteur)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"texte\":\"Excellent partage technique !\"}"))
                .andExpect(status().isCreated())
                .andReturn();
        Long commentId = objectMapper.readTree(commentRes.getResponse().getContentAsString()).get("id").asLong();

        mockMvc.perform(get("/api/posts"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].commentaires.length()").value(1));

        // --- BF5, BF6, BF7 : Offres enrichies, Matching IA, validation PDF stricte, pipeline complet ---
        String dateLimite = LocalDate.now().plusDays(20).toString();
        mockMvc.perform(post("/api/offres")
                        .header("Authorization", "Bearer " + tokenCandidat)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"titre\":\"Test\",\"contenu\":\"Desc\",\"type\":\"STAGE\",\"dateLimite\":\"" + dateLimite + "\"}"))
                .andExpect(status().isForbidden());

        MvcResult offreRes = mockMvc.perform(post("/api/offres")
                        .header("Authorization", "Bearer " + tokenRecruteur)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"titre\":\"Ingénieur Java 21\",\"contenu\":\"Backend microservices\",\"type\":\"EMPLOI\",\"dateLimite\":\"" + dateLimite + "\",\"localisation\":\"Casablanca\",\"duree\":\"CDI\",\"competencesRequises\":\"Java, Spring Boot, Docker\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.localisation").value("Casablanca"))
                .andReturn();
        Long offreId = objectMapper.readTree(offreRes.getResponse().getContentAsString()).get("id").asLong();

        // Matching IA candidat <-> offre + recommandations
        mockMvc.perform(get("/api/offres/" + offreId + "/matching")
                        .header("Authorization", "Bearer " + tokenCandidat))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.score").isNumber())
                .andExpect(jsonPath("$.competencesCorrespondantes.length()").value(2))
                .andExpect(jsonPath("$.competencesManquantes[0]").value("Docker"));

        mockMvc.perform(get("/api/offres/recommandations")
                        .header("Authorization", "Bearer " + tokenCandidat))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1));

        // Faux PDF (mauvais magic header) rejeté
        MockMultipartFile fakePdf = new MockMultipartFile("cv", "fake.pdf", "application/pdf", "NOT_A_PDF".getBytes());
        mockMvc.perform(multipart("/api/candidatures/offres/" + offreId)
                        .file(fakePdf)
                        .param("message", "Bonjour")
                        .header("Authorization", "Bearer " + tokenCandidat))
                .andExpect(status().isBadRequest());

        // PDF valide accepté
        MockMultipartFile pdfCv = new MockMultipartFile("cv", "cv_salma.pdf", "application/pdf", "%PDF-1.4 content".getBytes());
        MvcResult candRes = mockMvc.perform(multipart("/api/candidatures/offres/" + offreId)
                        .file(pdfCv)
                        .param("message", "Très motivée")
                        .header("Authorization", "Bearer " + tokenCandidat))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.statut").value("EN_ATTENTE"))
                .andReturn();
        Long candId = objectMapper.readTree(candRes.getResponse().getContentAsString()).get("id").asLong();

        // Examen -> EN_COURS_EXAMEN -> PRESELECTIONNEE -> ENTRETIEN -> ACCEPTEE
        mockMvc.perform(get("/api/candidatures/offres/" + offreId)
                        .header("Authorization", "Bearer " + tokenRecruteur))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].statut").value("EN_COURS_EXAMEN"));

        mockMvc.perform(patch("/api/candidatures/" + candId + "/preselectionner")
                        .header("Authorization", "Bearer " + tokenRecruteur))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.statut").value("PRESELECTIONNEE"));

        String dateEntretien = LocalDateTime.now().plusDays(3).withNano(0).toString();
        mockMvc.perform(patch("/api/candidatures/" + candId + "/entretien")
                        .header("Authorization", "Bearer " + tokenRecruteur)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"dateEntretien\":\"" + dateEntretien + "\",\"noteRecruteur\":\"Entretien technique visio\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.statut").value("ENTRETIEN"));

        mockMvc.perform(get("/api/candidatures/" + candId + "/cv")
                        .header("Authorization", "Bearer " + tokenRecruteur))
                .andExpect(status().isOk())
                .andExpect(content().contentType(MediaType.APPLICATION_PDF));

        mockMvc.perform(patch("/api/candidatures/" + candId + "/accepter")
                        .header("Authorization", "Bearer " + tokenRecruteur))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.statut").value("ACCEPTEE"));

        // --- BF8, BF9, BF10 : Salon privé, approbation, session de chat, actions IA intelligentes ---
        MvcResult salonPriveRes = mockMvc.perform(post("/api/salons")
                        .header("Authorization", "Bearer " + tokenRecruteur)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"nom\":\"Architecture Cloud\",\"theme\":\"Kubernetes & Docker\",\"visibilite\":\"PRIVE\"}"))
                .andExpect(status().isCreated())
                .andReturn();
        Long salonPriveId = objectMapper.readTree(salonPriveRes.getResponse().getContentAsString()).get("id").asLong();

        MvcResult adhRes = mockMvc.perform(post("/api/salons/" + salonPriveId + "/rejoindre")
                        .header("Authorization", "Bearer " + tokenCandidat))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.statut").value("EN_ATTENTE"))
                .andReturn();
        Long candidatUserId = objectMapper.readTree(adhRes.getResponse().getContentAsString()).get("utilisateurId").asLong();

        mockMvc.perform(patch("/api/salons/" + salonPriveId + "/adhesions/" + candidatUserId + "/approuver")
                        .header("Authorization", "Bearer " + tokenRecruteur))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.statut").value("APPROUVEE"));

        MvcResult sessRes = mockMvc.perform(get("/api/salons/" + salonPriveId + "/session-active")
                        .header("Authorization", "Bearer " + tokenCandidat))
                .andExpect(status().isOk())
                .andReturn();
        Long sessionId = objectMapper.readTree(sessRes.getResponse().getContentAsString()).get("id").asLong();

        mockMvc.perform(post("/api/salons/sessions/" + sessionId + "/messages")
                        .header("Authorization", "Bearer " + tokenCandidat)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"contenu\":\"Comment configurer les probes readiness sur Docker et Spring Boot ?\"}"))
                .andExpect(status().isCreated());

        for (String action : new String[]{"EXTRAIRE_QUESTIONS", "GENERER_FAQ", "COMPTE_RENDU"}) {
            mockMvc.perform(post("/api/salons/sessions/" + sessionId + "/assistant")
                            .header("Authorization", "Bearer " + tokenCandidat)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("{\"action\":\"" + action + "\",\"prompt\":\"\"}"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.disponible").value(true))
                    .andExpect(jsonPath("$.messageIA.estGenereParIA").value(true));
        }

        // --- BF11 & BF12 : Signalement et modération ADMIN ---
        mockMvc.perform(post("/api/posts/" + postId + "/signaler")
                        .header("Authorization", "Bearer " + tokenRecruteur))
                .andExpect(status().isNoContent());
        mockMvc.perform(post("/api/posts/commentaires/" + commentId + "/signaler")
                        .header("Authorization", "Bearer " + tokenCandidat))
                .andExpect(status().isNoContent());
        mockMvc.perform(post("/api/salons/" + salonPriveId + "/signaler")
                        .header("Authorization", "Bearer " + tokenCandidat))
                .andExpect(status().isNoContent());

        MvcResult queueRes = mockMvc.perform(get("/api/moderation/signalements")
                        .header("Authorization", "Bearer " + tokenAdmin))
                .andExpect(status().isOk())
                .andReturn();
        JsonNode queue = objectMapper.readTree(queueRes.getResponse().getContentAsString());
        assertThat(queue.get("posts").size()).isEqualTo(1);
        assertThat(queue.get("commentaires").size()).isEqualTo(1);
        assertThat(queue.get("salons").size()).isEqualTo(1);

        mockMvc.perform(patch("/api/moderation/posts/" + postId + "?action=MASQUER")
                        .header("Authorization", "Bearer " + tokenAdmin))
                .andExpect(status().isNoContent());
    }
}
