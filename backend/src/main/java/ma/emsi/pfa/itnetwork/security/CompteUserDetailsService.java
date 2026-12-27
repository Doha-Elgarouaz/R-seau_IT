package ma.emsi.pfa.itnetwork.security;

import lombok.RequiredArgsConstructor;
import ma.emsi.pfa.itnetwork.domain.Compte;
import ma.emsi.pfa.itnetwork.repository.CompteRepository;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class CompteUserDetailsService implements UserDetailsService {

    private final CompteRepository compteRepository;

    @Override
    @Transactional(readOnly = true)
    public UserDetails loadUserByUsername(String email) throws UsernameNotFoundException {
        Compte compte = compteRepository.findByEmail(email)
                .orElseThrow(() -> new UsernameNotFoundException("Compte introuvable pour l'email : " + email));
        return new AuthenticatedUser(compte);
    }
}
