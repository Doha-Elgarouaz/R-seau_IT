package ma.emsi.pfa.itnetwork.security;

import ma.emsi.pfa.itnetwork.domain.Compte;
import ma.emsi.pfa.itnetwork.domain.Utilisateur;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;

import java.util.Collection;
import java.util.List;

public class AuthenticatedUser implements UserDetails {

    private final Long userId;
    private final String nom;
    private final String email;
    private final String passwordHash;
    private final String role;

    public AuthenticatedUser(Compte compte) {
        Utilisateur u = compte.getUtilisateur();
        this.userId = u.getId();
        this.nom = u.getNom();
        this.email = compte.getEmail();
        this.passwordHash = compte.getMotDePasseHash();
        this.role = u.getRole().name();
    }

    public Long getUserId() {
        return userId;
    }

    public String getNom() {
        return nom;
    }

    public String getRole() {
        return role;
    }

    @Override
    public Collection<? extends GrantedAuthority> getAuthorities() {
        return List.of(new SimpleGrantedAuthority("ROLE_" + role));
    }

    @Override
    public String getPassword() {
        return passwordHash;
    }

    @Override
    public String getUsername() {
        return email;
    }
}
