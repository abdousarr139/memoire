package com.agridistrib.security;

import com.agridistrib.repository.UtilisateurRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Implémentation de UserDetailsService pour Spring Security.
 *
 * Spring Security appelle cette classe à deux moments :
 *   1. Lors du login : pour vérifier les credentials
 *   2. À chaque requête : via JwtAuthFilter pour valider le token
 *
 * Le "username" dans Spring Security correspond à l'email
 * dans notre application (configuré dans SecurityConfig).
 *
 * @Transactional(readOnly = true) : optimisation — indique à Hibernate
 * que cette transaction ne fera que des lectures, ce qui améliore
 * les performances sur les bases de données en lecture intensive.
 */
@Service
@RequiredArgsConstructor
public class UserDetailsServiceImpl implements UserDetailsService {

    private final UtilisateurRepository utilisateurRepository;

    /**
     * Charge un utilisateur par son email pour Spring Security.
     *
     * Cette méthode est critique : elle est appelée à CHAQUE requête HTTP
     * authentifiée via JWT. Elle doit être rapide → index sur email en DB.
     *
     * Notre entité Utilisateur implémente UserDetails directement,
     * donc on peut la retourner sans conversion.
     *
     * @param email Email de l'utilisateur (le "username" Spring Security)
     * @return L'entité Utilisateur qui implémente UserDetails
     * @throws UsernameNotFoundException si aucun compte avec cet email
     */
    @Override
    @Transactional(readOnly = true)
    public UserDetails loadUserByUsername(String email) throws UsernameNotFoundException {
        return utilisateurRepository.findByEmail(email)
                .orElseThrow(() -> new UsernameNotFoundException(
                        "Aucun utilisateur trouvé avec l'email : " + email
                ));
    }
}