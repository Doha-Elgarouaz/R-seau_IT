package ma.emsi.pfa.itnetwork.service;

import lombok.RequiredArgsConstructor;
import ma.emsi.pfa.itnetwork.domain.*;
import ma.emsi.pfa.itnetwork.domain.enums.*;
import ma.emsi.pfa.itnetwork.repository.*;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;

@Component
@Profile("!test")
@RequiredArgsConstructor
public class DataSeeder implements CommandLineRunner {

    private final UtilisateurRepository utilisateurRepository;
    private final CompteRepository compteRepository;
    private final PostRepository postRepository;
    private final OffreRepository offreRepository;
    private final CommentaireRepository commentaireRepository;
    private final SalonRepository salonRepository;
    private final AdhesionSalonRepository adhesionSalonRepository;
    private final SessionChatRepository sessionChatRepository;
    private final MessageRepository messageRepository;
    private final EvenementRepository evenementRepository;
    private final PasswordEncoder passwordEncoder;

    @Override
    @Transactional
    public void run(String... args) {
        if (compteRepository.count() > 0) {
            return;
        }

        Utilisateur candidat = creerUtilisateur(
                "Doha El-Garouaz",
                "candidat@itnet.ma",
                RoleUtilisateur.CANDIDAT,
                "Élève-ingénieure Full-Stack Java & React",
                "Passionnée par les architectures microservices, le Cloud et l'intégration d'assistants LLM.",
                "Java, Spring Boot, React, TypeScript, PostgreSQL, Docker, Git",
                "https://github.com/Doha-Elgarouaz",
                "https://www.linkedin.com/in/doha-el-garouaz",
                "IT-Network (Spring Boot 3 + React + LLM), eBank Microservices, ShopFlow"
        );
        Utilisateur recruteur = creerUtilisateur(
                "TechMorocco RH",
                "recruteur@itnet.ma",
                RoleUtilisateur.RESP_ENTREPRISE,
                "Talent Acquisition IT",
                "Équipe de recrutement technique dédiée aux stages PFE et postes d'ingénieurs.",
                "Recrutement IT, Architecture Java, Cloud, DevOps",
                null,
                "https://www.linkedin.com/company/techmorocco",
                null
        );
        Utilisateur admin = creerUtilisateur(
                "Soukaina Admin",
                "admin@itnet.ma",
                RoleUtilisateur.ADMIN,
                "Administratrice Plateforme",
                "Modération et supervision de la communauté IT-Network.",
                "Sécurité, Modération, Gouvernance",
                null,
                null,
                null
        );

        Post post1 = postRepository.save(Post.builder()
                .auteur(candidat)
                .contenu("Retour d'expérience sur notre architecture Spring Boot 3 + React pour le PFA 5DSIM : le pattern Strategy sur FournisseurLLM facilite grandement les tests sans dépendre d'une API externe !")
                .datePublication(LocalDateTime.now().minusHours(5))
                .statut(StatutContenu.PUBLIE)
                .build());

        commentaireRepository.save(Commentaire.builder()
                .post(post1)
                .auteur(recruteur)
                .texte("Très bonne approche architecturale ! L'isolation via AdaptateurLLM est exactement ce que nous recherchons en entreprise.")
                .dateCommentaire(LocalDateTime.now().minusHours(3))
                .statut(StatutContenu.PUBLIE)
                .build());

        postRepository.save(Post.builder()
                .auteur(admin)
                .contenu("Bienvenue sur IT-Network ! N'hésitez pas à compléter votre profil technique (compétences, GitHub, projets) pour activer le matching IA avec les offres.")
                .datePublication(LocalDateTime.now().minusDays(1))
                .statut(StatutContenu.PUBLIE)
                .build());

        offreRepository.save(Offre.builder()
                .auteur(recruteur)
                .titre("Stage PFE — Développeur Full-Stack Java / React")
                .contenu("Rejoignez notre équipe Cloud à Casablanca pour concevoir une plateforme microservices Spring Boot 3, PostgreSQL et React TypeScript.")
                .type(TypeOffre.STAGE)
                .dateLimite(LocalDate.now().plusDays(30))
                .localisation("Casablanca (Hybride)")
                .duree("6 mois")
                .competencesRequises("Java, Spring Boot, React, TypeScript, PostgreSQL, Docker")
                .datePublication(LocalDateTime.now().minusHours(8))
                .statut(StatutContenu.PUBLIE)
                .build());

        offreRepository.save(Offre.builder()
                .auteur(recruteur)
                .titre("Ingénieur DevOps & Kubernetes (CDI)")
                .contenu("Automatisation CI/CD GitHub Actions, conteneurisation Docker, observabilité Prometheus/Grafana et déploiement sur clusters Kubernetes.")
                .type(TypeOffre.EMPLOI)
                .dateLimite(LocalDate.now().plusDays(45))
                .localisation("Rabat / Remote")
                .duree("CDI")
                .competencesRequises("Docker, Kubernetes, CI/CD, Linux, Git, AWS")
                .datePublication(LocalDateTime.now().minusDays(2))
                .statut(StatutContenu.PUBLIE)
                .build());

        Salon salonPublic = salonRepository.save(Salon.builder()
                .createur(candidat)
                .nom("Architecture Java & Spring Boot")
                .theme("Spring Boot, JPA, Sécurité JWT & Patterns GRASP")
                .visibilite(VisibiliteSalon.PUBLIC)
                .dateCreation(LocalDateTime.now().minusDays(1))
                .statut(StatutSalon.ACTIF)
                .build());

        adhesionSalonRepository.save(AdhesionSalon.builder()
                .id(new AdhesionSalonId(candidat.getId(), salonPublic.getId()))
                .utilisateur(candidat)
                .salon(salonPublic)
                .dateAdhesion(LocalDateTime.now().minusDays(1))
                .statut(StatutAdhesion.APPROUVEE)
                .build());

        SessionChat session = sessionChatRepository.save(SessionChat.builder()
                .salon(salonPublic)
                .dateDebut(LocalDateTime.now().minusHours(2))
                .statut(StatutSession.ACTIVE)
                .build());

        messageRepository.save(Message.builder()
                .session(session)
                .emetteur(candidat)
                .contenu("Bonjour ! Comment gérez-vous la relation 1-1 Utilisateur/Compte avec clé primaire partagée en JPA ?")
                .dateMessage(LocalDateTime.now().minusHours(1))
                .estGenereParIA(false)
                .build());

        messageRepository.save(Message.builder()
                .session(session)
                .emetteur(recruteur)
                .contenu("Avec @MapsId sur l'entité Compte, JPA réutilise exactement l'identifiant d'Utilisateur sans colonne redondante.")
                .dateMessage(LocalDateTime.now().minusMinutes(40))
                .estGenereParIA(false)
                .build());

        Salon salonPrive = salonRepository.save(Salon.builder()
                .createur(recruteur)
                .nom("Club Recruteurs & Mentors IT")
                .theme("Entretiens techniques et revues de projets PFE")
                .visibilite(VisibiliteSalon.PRIVE)
                .dateCreation(LocalDateTime.now().minusDays(1))
                .statut(StatutSalon.ACTIF)
                .build());

        adhesionSalonRepository.save(AdhesionSalon.builder()
                .id(new AdhesionSalonId(recruteur.getId(), salonPrive.getId()))
                .utilisateur(recruteur)
                .salon(salonPrive)
                .dateAdhesion(LocalDateTime.now().minusDays(1))
                .statut(StatutAdhesion.APPROUVEE)
                .build());

        sessionChatRepository.save(SessionChat.builder()
                .salon(salonPrive)
                .dateDebut(LocalDateTime.now().minusHours(4))
                .statut(StatutSession.ACTIVE)
                .build());

        Evenement ev1 = Evenement.builder()
                .auteur(admin)
                .titre("Hackathon IA & Cloud EMSI 2027")
                .contenu("48h pour concevoir une solution innovante combinant Spring Boot, React et LLM.")
                .typeEvenement(TypeEvenement.HACKATHON)
                .dateEvenement(LocalDateTime.now().plusDays(14).withHour(9).withMinute(0).withSecond(0).withNano(0))
                .lieu("EMSI Maarif — Casablanca")
                .capaciteMax(80)
                .datePublication(LocalDateTime.now().minusHours(6))
                .statut(StatutContenu.PUBLIE)
                .build();
        ev1.getParticipants().add(admin);
        ev1.getParticipants().add(candidat);
        evenementRepository.save(ev1);

        Evenement ev2 = Evenement.builder()
                .auteur(recruteur)
                .titre("Meetup Architecture Microservices & Docker")
                .contenu("Retour d'expérience en production sur Kubernetes, CI/CD GitHub Actions et observabilité.")
                .typeEvenement(TypeEvenement.MEETUP)
                .dateEvenement(LocalDateTime.now().plusDays(7).withHour(18).withMinute(30).withSecond(0).withNano(0))
                .lieu("En ligne (Google Meet)")
                .lienVisio("https://meet.google.com/demo-it-network")
                .capaciteMax(50)
                .datePublication(LocalDateTime.now().minusHours(3))
                .statut(StatutContenu.PUBLIE)
                .build();
        ev2.getParticipants().add(recruteur);
        evenementRepository.save(ev2);
    }

    private Utilisateur creerUtilisateur(
            String nom,
            String email,
            RoleUtilisateur role,
            String titreProfil,
            String bio,
            String competences,
            String githubUrl,
            String linkedinUrl,
            String projets) {
        Utilisateur u = Utilisateur.builder()
                .nom(nom)
                .role(role)
                .titreProfil(titreProfil)
                .bio(bio)
                .competences(competences)
                .githubUrl(githubUrl)
                .linkedinUrl(linkedinUrl)
                .projets(projets)
                .build();
        Compte c = Compte.builder()
                .utilisateur(u)
                .email(email)
                .motDePasseHash(passwordEncoder.encode("password123"))
                .dateInscription(LocalDateTime.now())
                .build();
        u.setCompte(c);
        return utilisateurRepository.save(u);
    }
}
