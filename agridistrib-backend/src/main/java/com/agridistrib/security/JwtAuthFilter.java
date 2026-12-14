package com.agridistrib.security;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.lang.NonNull;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.web.authentication.WebAuthenticationDetailsSource;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;

/**
 * Filtre JWT exécuté UNE SEULE FOIS par requête HTTP.
 *
 * Il étend OncePerRequestFilter qui garantit qu'il ne s'exécute
 * qu'une seule fois même si la requête traverse plusieurs dispatchers.
 *
 * RÔLE DE CE FILTRE :
 *   Avant que la requête atteigne le Controller, ce filtre :
 *   1. Lit le header "Authorization: Bearer <token>"
 *   2. Extrait et valide le token JWT
 *   3. Charge l'utilisateur depuis la base de données
 *   4. Injecte l'identité dans le SecurityContext de Spring
 *
 *   Si le token est absent ou invalide → la requête continue
 *   sans authentification. Spring Security refusera ensuite l'accès
 *   aux endpoints protégés (HTTP 401 ou 403).
 *
 * CHAÎNE DE FILTRES Spring Security :
 *   Request → JwtAuthFilter → SecurityFilter → Controller
 */
@Component
@RequiredArgsConstructor
@Slf4j
public class JwtAuthFilter extends OncePerRequestFilter {

    private final JwtService jwtService;
    private final UserDetailsService userDetailsService;

    /**
     * Logique principale du filtre JWT.
     *
     * @param request     Requête HTTP entrante
     * @param response    Réponse HTTP
     * @param filterChain Chaîne de filtres — appeler chain.doFilter() pour continuer
     */
    @Override
    protected void doFilterInternal(
            @NonNull HttpServletRequest request,
            @NonNull HttpServletResponse response,
            @NonNull FilterChain filterChain
    ) throws ServletException, IOException {

        // --- Étape 1 : Lire le token, d'abord dans le header Authorization
        // (pratique pour Swagger/Postman/outils), sinon dans le cookie
        // httpOnly "accessToken" posé par AuthController (utilisé par le SPA). ---
        final String authHeader = request.getHeader("Authorization");
        String token = null;

        if (authHeader != null && authHeader.startsWith("Bearer ")) {
            // authHeader = "Bearer eyJhbGci..." → token = "eyJhbGci..."
            token = authHeader.substring(7);
        } else if (request.getCookies() != null) {
            for (Cookie cookie : request.getCookies()) {
                if ("accessToken".equals(cookie.getName())) {
                    token = cookie.getValue();
                    break;
                }
            }
        }

        // Ni header ni cookie : on passe au filtre suivant sans authentifier.
        // Les endpoints publics (login, register) fonctionneront normalement.
        if (token == null) {
            filterChain.doFilter(request, response);
            return;
        }

        // --- Étape 2 : Extraire l'email depuis le token ---
        final String email;
        try {
            email = jwtService.extraireEmail(token);
        } catch (Exception e) {
            // Token malformé ou signature invalide → on continue sans authentifier
            log.warn("Impossible d'extraire l'email du token JWT : {}", e.getMessage());
            filterChain.doFilter(request, response);
            return;
        }

        // --- Étape 3 : Authentifier si pas encore fait ---
        // SecurityContextHolder.getContext().getAuthentication() != null signifie
        // que l'utilisateur est déjà authentifié pour cette requête.
        // On évite une double authentification inutile.
        if (email != null && SecurityContextHolder.getContext().getAuthentication() == null) {

            // Charger l'utilisateur depuis la base de données
            UserDetails userDetails = userDetailsService.loadUserByUsername(email);

            // Vérifier que le token est valide pour cet utilisateur
            if (jwtService.estTokenValide(token, (com.agridistrib.entity.Utilisateur) userDetails)) {

                // Créer l'objet d'authentification Spring Security
                // credentials = null (pas besoin du mot de passe ici)
                UsernamePasswordAuthenticationToken authToken =
                        new UsernamePasswordAuthenticationToken(
                                userDetails,
                                null,                          // credentials
                                userDetails.getAuthorities()   // rôles/permissions
                        );

                // Ajouter les détails de la requête (IP, session...)
                authToken.setDetails(
                        new WebAuthenticationDetailsSource().buildDetails(request)
                );

                // --- Étape 4 : Injecter dans le SecurityContext ---
                // À partir de ce moment, Spring Security considère l'utilisateur
                // comme authentifié pour toute cette requête.
                SecurityContextHolder.getContext().setAuthentication(authToken);

                log.debug("Utilisateur '{}' authentifié via JWT pour : {} {}",
                        email, request.getMethod(), request.getRequestURI());
            }
        }

        // Continuer vers le prochain filtre / Controller
        filterChain.doFilter(request, response);
    }

    /**
     * Définit les chemins qui ne passent PAS par ce filtre.
     *
     * Les endpoints d'authentification ne nécessitent pas de token JWT
     * (c'est justement pour en obtenir un).
     *
     * @param request Requête HTTP
     * @return true si le filtre doit être ignoré pour cette requête
     */
    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        String path = request.getServletPath();
        // "/api/auth/me" doit être authentifié : c'est l'endpoint qui restaure
        // la session côté client à partir du cookie, donc il DOIT passer par ce filtre.
        return (path.startsWith("/api/auth/") && !path.equals("/api/auth/me"))
                || path.startsWith("/swagger-ui")       // documentation API
                || path.startsWith("/v3/api-docs")      // spec OpenAPI
                || path.equals("/actuator/health");     // health check Docker
    }
}