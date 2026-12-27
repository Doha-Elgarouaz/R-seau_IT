package ma.emsi.pfa.itnetwork.service;

import lombok.RequiredArgsConstructor;
import ma.emsi.pfa.itnetwork.domain.Compte;
import ma.emsi.pfa.itnetwork.domain.Utilisateur;
import ma.emsi.pfa.itnetwork.domain.enums.RoleUtilisateur;
import ma.emsi.pfa.itnetwork.dto.AuthDtos.*;
import ma.emsi.pfa.itnetwork.exception.BusinessException;
import ma.emsi.pfa.itnetwork.exception.ResourceNotFoundException;
import ma.emsi.pfa.itnetwork.repository.CompteRepository;
import ma.emsi.pfa.itnetwork.repository.UtilisateurRepository;
import ma.emsi.pfa.itnetwork.security.JwtService;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

@Service
@RequiredArgsConstructor
public class AuthService {

    private final UtilisateurRepository utilisateurRepository;
    private final CompteRepository compteRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;
    private final AuthenticationManager authenticationManager;

    @Transactional
    public AuthResponse register(RegisterRequest request) {
        String normalizedEmail = request.email().trim().toLowerCase();
        if (compteRepository.existsByEmail(normalizedEmail)) {
            throw new BusinessException("Un compte existe déjà avec cet email.");
        }
        if (request.role() == RoleUtilisateur.ADMIN) {
            throw new BusinessException("Le rôle ADMIN ne peut pas être choisi lors de l'inscription publique.");
        }

        Utilisateur utilisateur = Utilisateur.builder()
                .nom(request.nom().trim())
                .role(request.role())
                .build();

        Compte compte = Compte.builder()
                .utilisateur(utilisateur)
                .email(normalizedEmail)
                .motDePasseHash(passwordEncoder.encode(request.motDePasse()))
                .dateInscription(LocalDateTime.now())
                .build();
        utilisateur.setCompte(compte);

        Utilisateur saved = utilisateurRepository.save(utilisateur);
        String token = jwtService.generateToken(compte.getEmail(), saved.getId(), saved.getRole().name());
        return new AuthResponse(token, saved.getId(), saved.getNom(), compte.getEmail(), saved.getRole());
    }

    @Transactional(readOnly = true)
    public AuthResponse login(LoginRequest request) {
        String normalizedEmail = request.email().trim().toLowerCase();
        authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(normalizedEmail, request.motDePasse())
        );

        Compte compte = compteRepository.findByEmail(normalizedEmail)
                .orElseThrow(() -> new ResourceNotFoundException("Compte introuvable."));
        Utilisateur utilisateur = compte.getUtilisateur();

        String token = jwtService.generateToken(compte.getEmail(), utilisateur.getId(), utilisateur.getRole().name());
        return new AuthResponse(token, utilisateur.getId(), utilisateur.getNom(), compte.getEmail(), utilisateur.getRole());
    }

    @Transactional(readOnly = true)
    public UserProfileResponse getProfile(Long userId) {
        Compte compte = compteRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("Profil introuvable."));
        Utilisateur u = compte.getUtilisateur();
        return toProfileResponse(u, compte);
    }

    @Transactional
    public UserProfileResponse updateProfile(Long userId, UpdateProfileRequest request) {
        Compte compte = compteRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("Profil introuvable."));
        Utilisateur u = compte.getUtilisateur();
        u.setNom(request.nom().trim());
        if (request.titreProfil() != null) u.setTitreProfil(cleanNullable(request.titreProfil()));
        if (request.bio() != null) u.setBio(cleanNullable(request.bio()));
        if (request.competences() != null) u.setCompetences(cleanNullable(request.competences()));
        if (request.githubUrl() != null) u.setGithubUrl(cleanNullable(request.githubUrl()));
        if (request.linkedinUrl() != null) u.setLinkedinUrl(cleanNullable(request.linkedinUrl()));
        if (request.projets() != null) u.setProjets(cleanNullable(request.projets()));
        utilisateurRepository.save(u);
        return toProfileResponse(u, compte);
    }

    @Transactional(readOnly = true)
    public List<TalentProfileResponse> rechercherTalents(String tech) {
        String query = tech == null ? "" : tech.trim().toLowerCase();
        return utilisateurRepository.findByRole(RoleUtilisateur.CANDIDAT)
                .stream()
                .filter(u -> {
                    if (query.isEmpty()) return true;
                    String haystack = String.join(" ",
                            safe(u.getNom()),
                            safe(u.getTitreProfil()),
                            safe(u.getCompetences()),
                            safe(u.getProjets()),
                            safe(u.getBio())
                    ).toLowerCase();
                    return haystack.contains(query);
                })
                .map(u -> new TalentProfileResponse(
                        u.getId(),
                        u.getNom(),
                        u.getTitreProfil(),
                        u.getBio(),
                        u.getCompetences(),
                        u.getGithubUrl(),
                        u.getLinkedinUrl(),
                        u.getProjets()
                ))
                .toList();
    }

    private UserProfileResponse toProfileResponse(Utilisateur u, Compte compte) {
        return new UserProfileResponse(
                u.getId(),
                u.getNom(),
                compte.getEmail(),
                u.getRole(),
                compte.getDateInscription(),
                u.getTitreProfil(),
                u.getBio(),
                u.getCompetences(),
                u.getGithubUrl(),
                u.getLinkedinUrl(),
                u.getProjets()
        );
    }

    private static String cleanNullable(String s) {
        String trimmed = s.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }

    private static String safe(String s) {
        return s == null ? "" : s;
    }
}
