package ma.emsi.pfa.itnetwork;

import com.fasterxml.jackson.databind.ObjectMapper;
import ma.emsi.pfa.itnetwork.ai.FournisseurLLM;
import ma.emsi.pfa.itnetwork.domain.Compte;
import ma.emsi.pfa.itnetwork.domain.Utilisateur;
import ma.emsi.pfa.itnetwork.domain.enums.RoleUtilisateur;
import ma.emsi.pfa.itnetwork.repository.SalonRepository;
import ma.emsi.pfa.itnetwork.repository.UtilisateurRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.time.LocalDateTime;
import java.util.List;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Test T8 : Assistant IA indisponible (service LLM coupé ou en erreur) ->
 * message d'information affiché et session de chat reste fonctionnelle.
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@TestPropertySource(properties = "app.llm.provider=failing")
class LlmDegradedModeTest {

    @TestConfiguration
    static class BrokenProviderConfig {
        @Bean
        FournisseurLLM failingProvider() {
            return new FournisseurLLM() {
                @Override
                public String nomFournisseur() {
                    return "failing";
                }

                @Override
                public String genererReponse(String action, String themeSalon, List<String> contexteAnonymise, String promptUtilisateur) {
                    throw new RuntimeException("LLM API unreachable");
                }
            };
        }
    }

    @Autowired private MockMvc mockMvc;
    @Autowired private ObjectMapper objectMapper;
    @Autowired private UtilisateurRepository utilisateurRepository;
    @Autowired private SalonRepository salonRepository;
    @Autowired private PasswordEncoder passwordEncoder;

    private String token;

    @BeforeEach
    void setUp() throws Exception {
        salonRepository.deleteAll();
        utilisateurRepository.deleteAll();

        Utilisateur u = Utilisateur.builder().nom("Membre T8").role(RoleUtilisateur.CANDIDAT).build();
        Compte c = Compte.builder()
                .utilisateur(u)
                .email("t8@test.ma")
                .motDePasseHash(passwordEncoder.encode("secret123"))
                .dateInscription(LocalDateTime.now())
                .build();
        u.setCompte(c);
        utilisateurRepository.save(u);

        MvcResult loginRes = mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"t8@test.ma\",\"motDePasse\":\"secret123\"}"))
                .andExpect(status().isOk())
                .andReturn();
        token = objectMapper.readTree(loginRes.getResponse().getContentAsString()).get("token").asText();
    }

    @Test
    void t8_assistantIndisponibleNeBloquePasLeChat() throws Exception {
        MvcResult salonRes = mockMvc.perform(post("/api/salons")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"nom\":\"Salon Résilience\",\"theme\":\"Cloud\",\"visibilite\":\"PUBLIC\"}"))
                .andExpect(status().isCreated())
                .andReturn();
        Long salonId = objectMapper.readTree(salonRes.getResponse().getContentAsString()).get("id").asLong();

        MvcResult sessionRes = mockMvc.perform(get("/api/salons/" + salonId + "/session-active")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andReturn();
        Long sessionId = objectMapper.readTree(sessionRes.getResponse().getContentAsString()).get("id").asLong();

        // L'appel à l'assistant IA en panne renvoie HTTP 200 avec disponible=false et avertissement
        mockMvc.perform(post("/api/salons/sessions/" + sessionId + "/assistant")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"action\":\"RESUMER\",\"prompt\":\"\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.disponible").value(false))
                .andExpect(jsonPath("$.avertissement").exists());

        // La session de chat reste pleinement fonctionnelle pour les humains
        mockMvc.perform(post("/api/salons/sessions/" + sessionId + "/messages")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"contenu\":\"Les échanges humains continuent sans blocage.\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.estGenereParIA").value(false));
    }
}
