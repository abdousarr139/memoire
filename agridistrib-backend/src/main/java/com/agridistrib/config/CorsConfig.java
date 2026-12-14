package com.agridistrib.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;
import org.springframework.web.filter.CorsFilter;

import java.util.List;

/**
 * Configuration CORS (Cross-Origin Resource Sharing) pour AgriDistrib.
 *
 * POURQUOI CORS ?
 *   Le navigateur bloque par défaut les requêtes HTTP entre deux origines
 *   différentes. En développement, React tourne sur localhost:5173 et
 *   Spring Boot sur localhost:8080 → origines différentes → CORS nécessaire.
 *
 * EN PRODUCTION :
 *   Nginx sert React ET proxyfie vers Spring Boot sur la même origine.
 *   Mais la config ci-dessous reste utile pour les tests API (Postman, etc.)
 *
 * SÉCURITÉ :
 *   allowedOrigins liste explicitement les origines autorisées.
 *   Ne jamais utiliser "*" avec allowCredentials(true).
 */
@Configuration
public class CorsConfig {

    @Bean
    public CorsFilter corsFilter() {
        CorsConfiguration config = new CorsConfiguration();

        // ---- Origines autorisées ----
        // Développement : React Vite sur port 5173
        // Production    : à remplacer par ton domaine réel
        config.setAllowedOrigins(List.of(
                "http://localhost:5173",   // React dev (Vite)
                "http://localhost:3000",   // React dev alternatif
                "http://localhost:4173"    // React preview (vite preview)
        ));

        // ---- Méthodes HTTP autorisées ----
        config.setAllowedMethods(List.of(
                "GET", "POST", "PUT", "PATCH", "DELETE", "OPTIONS"
        ));

        // ---- Headers autorisés dans les requêtes ----
        config.setAllowedHeaders(List.of(
                "Authorization",    // Token JWT : "Bearer eyJ..."
                "Content-Type",     // "application/json"
                "Accept",
                "Origin",
                "X-Requested-With"
        ));

        // ---- Headers exposés dans les réponses ----
        // Permet au client JavaScript de lire ces headers
        config.setExposedHeaders(List.of(
                "Authorization"
        ));

        // ---- Autoriser les cookies et credentials ----
        // Requis pour que le JWT dans Authorization soit accepté
        config.setAllowCredentials(true);

        // ---- Durée du cache preflight (secondes) ----
        // Le navigateur mémorise la réponse OPTIONS pendant 1 heure
        // → évite une requête OPTIONS à chaque appel API
        config.setMaxAge(3600L);

        // Appliquer cette config à tous les endpoints
        UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
        source.registerCorsConfiguration("/**", config);

        return new CorsFilter(source);
    }
}