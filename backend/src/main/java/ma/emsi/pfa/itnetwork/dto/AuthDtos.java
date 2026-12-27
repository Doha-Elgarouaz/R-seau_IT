package ma.emsi.pfa.itnetwork.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import ma.emsi.pfa.itnetwork.domain.enums.RoleUtilisateur;

import java.time.LocalDateTime;

public final class AuthDtos {
    private AuthDtos() {}

    public record RegisterRequest(
            @NotBlank(message = "Le nom est obligatoire.") String nom,
            @NotBlank(message = "L'email est obligatoire.") @Email(message = "Format email invalide.") String email,
            @NotBlank(message = "Le mot de passe est obligatoire.") @Size(min = 6, message = "Le mot de passe doit contenir au moins 6 caractères.") String motDePasse,
            @NotNull(message = "Le rôle est obligatoire.") RoleUtilisateur role
    ) {}

    public record LoginRequest(
            @NotBlank(message = "L'email est obligatoire.") @Email String email,
            @NotBlank(message = "Le mot de passe est obligatoire.") String motDePasse
    ) {}

    public record UpdateProfileRequest(
            @NotBlank(message = "Le nom est obligatoire.") String nom,
            String titreProfil,
            String bio,
            String competences,
            String githubUrl,
            String linkedinUrl,
            String projets
    ) {}

    public record AuthResponse(
            String token,
            Long userId,
            String nom,
            String email,
            RoleUtilisateur role
    ) {}

    public record UserProfileResponse(
            Long id,
            String nom,
            String email,
            RoleUtilisateur role,
            LocalDateTime dateInscription,
            String titreProfil,
            String bio,
            String competences,
            String githubUrl,
            String linkedinUrl,
            String projets
    ) {}

    public record TalentProfileResponse(
            Long id,
            String nom,
            String titreProfil,
            String bio,
            String competences,
            String githubUrl,
            String linkedinUrl,
            String projets
    ) {}
}
