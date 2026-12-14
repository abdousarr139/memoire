package com.agridistrib.config;

import com.agridistrib.security.JwtAccessDeniedHandler;
import com.agridistrib.security.JwtAuthEntryPoint;
import com.agridistrib.security.JwtAuthFilter;
import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.AuthenticationProvider;
import org.springframework.security.authentication.dao.DaoAuthenticationProvider;
import org.springframework.security.config.annotation.authentication.configuration.AuthenticationConfiguration;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;

/**
 * Configuration principale de Spring Security pour AgriDistrib.
 *
 * Points clés de cette configuration :
 *
 * 1. STATELESS : Pas de session HTTP (conforme REST + JWT).
 *    Chaque requête est indépendante et porte son propre token.
 *
 * 2. CSRF désactivé : les cookies d'authentification (accessToken/refreshToken,
 *    posés par AuthController) sont en SameSite=Strict, ce qui empêche déjà
 *    le navigateur de les attacher à une requête déclenchée depuis un autre
 *    site — la protection CSRF classique (token synchronizer) est redondante
 *    ici tant que tous les clients restent SameSite=Strict-compatibles.
 *
 * 3. Endpoints publics : /api/auth/** accessible sans token.
 *    Tout le reste nécessite une authentification.
 *
 * 4. @EnableMethodSecurity : Active @PreAuthorize dans les Controllers
 *    pour le contrôle d'accès par rôle (ADMIN, AGRICULTEUR...).
 *
 * 5. BCrypt force 12 : standard industrie pour le hachage des mots de passe.
 *    Plus lent que le défaut (10) mais plus résistant aux attaques brute-force.
 */
@Configuration
@EnableWebSecurity
@EnableMethodSecurity  // Active @PreAuthorize, @PostAuthorize dans les Controllers
@RequiredArgsConstructor
public class SecurityConfig {

    private final JwtAuthFilter jwtAuthFilter;
    private final UserDetailsService userDetailsService;
    private final JwtAuthEntryPoint jwtAuthEntryPoint;
    private final JwtAccessDeniedHandler jwtAccessDeniedHandler;

    /**
     * Configuration de la chaîne de filtres de sécurité.
     *
     * C'est le cœur de la configuration : définit quelles routes
     * sont publiques, lesquelles nécessitent un token, et dans quel
     * ordre les filtres s'appliquent.
     *
     * @param http Constructeur de la chaîne de sécurité Spring
     */
    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        http
                // Activer CORS avec notre CorsConfig (CorsFilter Bean)
                // DOIT être avant csrf() pour que le preflight OPTIONS passe
                .cors(cors -> cors.configure(http))

                // Désactiver CSRF : inutile pour les APIs REST stateless
                .csrf(AbstractHttpConfigurer::disable)

                // Configuration des autorisations par endpoint
                .authorizeHttpRequests(auth -> auth

                        // --- Endpoints PUBLICS (pas de token requis) ---
                        // /me restaure la session depuis le cookie : il DOIT être authentifié,
                        // donc exclu explicitement avant la règle générale permitAll ci-dessous.
                        .requestMatchers("/api/auth/me").authenticated()
                        .requestMatchers("/api/auth/**").permitAll()

                        // Catalogue marketplace public (les acheteurs non inscrits peuvent voir)
                        // HttpMethod.GET (pas la String "GET") sinon "GET" est pris comme un chemin
                        .requestMatchers(HttpMethod.GET, "/api/produits/**").permitAll()

                        // Documentation API (Swagger) accessible en dev
                        .requestMatchers(
                                "/swagger-ui/**",
                                "/swagger-ui.html",
                                "/v3/api-docs/**"
                        ).permitAll()

                        // Health check pour Docker / load balancer
                        .requestMatchers("/actuator/health").permitAll()

                        // Page d'erreur Spring Boot : DOIT être publique. Sinon, un accès
                        // refusé (403) déclenche un sendError() → forward interne vers /error
                        // → ce forward retraverse la sécurité sans contexte d'authentification
                        // → 401 trompeur qui écrase le vrai 403 (cf. JwtAccessDeniedHandler).
                        .requestMatchers("/error").permitAll()

                        // --- Endpoints réservés ADMIN ---
                        .requestMatchers("/api/rapports/**").hasRole("ADMIN")

                        // Le détail d'un intrant (GET /api/intrants/{id}) est aussi consultable
                        // par l'AGRICULTEUR (cf. IntrantController.detail) : la règle générale
                        // ci-dessous ne doit pas bloquer ce cas avant d'atteindre le @PreAuthorize.
                        .requestMatchers(HttpMethod.GET, "/api/intrants/**")
                                .hasAnyRole("ADMIN", "DISTRIBUTEUR", "AGRICULTEUR")
                        .requestMatchers("/api/intrants/**").hasAnyRole("ADMIN", "DISTRIBUTEUR")

                        // Toutes les autres routes nécessitent une authentification
                        .anyRequest().authenticated()
                )

                // Gestion des erreurs de sécurité :
                // 401 si non authentifié (token absent/expiré/invalide) via notre entry point.
                // 403 si authentifié mais rôle insuffisant, via notre access denied handler
                // (nécessaire pour les refus déclenchés par les règles d'URL ci-dessus,
                // qui n'atteignent jamais Spring MVC / GlobalExceptionHandler).
                .exceptionHandling(ex -> ex
                        .authenticationEntryPoint(jwtAuthEntryPoint)
                        .accessDeniedHandler(jwtAccessDeniedHandler)
                )

                // Session STATELESS : Spring ne crée pas de session HTTP
                // Le JWT remplace la session — chaque requête est indépendante
                .sessionManagement(session ->
                        session.sessionCreationPolicy(SessionCreationPolicy.STATELESS)
                )

                // Injecter notre provider d'authentification (BCrypt + DB)
                .authenticationProvider(authenticationProvider())

                // Ajouter le filtre JWT AVANT le filtre d'authentification par défaut
                // Ordre important : JWT est vérifié en premier
                .addFilterBefore(jwtAuthFilter, UsernamePasswordAuthenticationFilter.class);

        return http.build();
    }

    /**
     * Provider d'authentification : vérifie email + mot de passe BCrypt.
     *
     * DaoAuthenticationProvider est le provider standard qui :
     *   1. Charge l'utilisateur via UserDetailsService (→ base de données)
     *   2. Compare le mot de passe fourni avec le hash BCrypt en base
     *
     * Utilisé lors du login (POST /api/auth/login).
     */
    @Bean
    public AuthenticationProvider authenticationProvider() {
        DaoAuthenticationProvider provider = new DaoAuthenticationProvider();
        provider.setUserDetailsService(userDetailsService);
        provider.setPasswordEncoder(passwordEncoder());
        return provider;
    }

    /**
     * Gestionnaire d'authentification Spring Security.
     *
     * Exposé comme Bean pour être injecté dans AuthService
     * lors de la vérification des credentials au login.
     *
     * @param config Configuration d'authentification Spring
     */
    @Bean
    public AuthenticationManager authenticationManager(
            AuthenticationConfiguration config
    ) throws Exception {
        return config.getAuthenticationManager();
    }

    /**
     * Encodeur de mots de passe BCrypt.
     *
     * Force 12 : génère un hash avec 2^12 = 4096 itérations.
     * Plus élevé que le défaut (10) pour une meilleure résistance
     * aux attaques par dictionnaire sur les mots de passe.
     *
     * UTILISATION dans les Services :
     *   passwordEncoder.encode(motDePasseClair)    → hash stocké en DB
     *   passwordEncoder.matches(clair, hash)       → vérification login
     *
     * JAMAIS appeler encode() deux fois sur le même mot de passe :
     * BCrypt génère un salt aléatoire, donc deux appels donnent
     * deux hashs différents (c'est voulu).
     */
    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder(12);
    }
}