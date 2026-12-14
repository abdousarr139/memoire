package com.agridistrib.controller;

import com.agridistrib.dto.request.LoginRequestDTO;
import com.agridistrib.dto.request.RegisterRequestDTO;
import com.agridistrib.dto.response.AuthResponseDTO;
import com.agridistrib.dto.response.UtilisateurResponseDTO;
import com.agridistrib.entity.Utilisateur;
import com.agridistrib.exception.BusinessException;
import com.agridistrib.service.AuthService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseCookie;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.time.Duration;

/**
 * Controller gérant l'authentification des utilisateurs.
 *
 * Les tokens JWT (access + refresh) ne sont JAMAIS renvoyés dans le corps
 * JSON de la réponse : ils sont posés en cookies httpOnly + Secure + SameSite,
 * inaccessibles au JavaScript du navigateur. Cela élimine le risque de vol
 * de token par XSS (un script injecté ne peut pas lire un cookie httpOnly).
 *
 * CSRF reste désactivé (voir SecurityConfig) : SameSite=Strict empêche déjà
 * le navigateur d'attacher ces cookies à une requête déclenchée depuis un
 * autre site, ce qui neutralise l'attaque CSRF pour ce cas d'usage SPA.
 *
 * Tous les endpoints de ce Controller sont PUBLICS, sauf /me qui nécessite
 * d'être authentifié (cf. SecurityConfig + JwtAuthFilter).
 */
@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
@Tag(name = "Authentification", description = "Inscription, connexion, session, renouvellement de token")
public class AuthController {

    private final AuthService authService;

    @Value("${jwt.expiration}")
    private long accessTokenExpirationMs;

    @Value("${jwt.refresh-expiration}")
    private long refreshTokenExpirationMs;

    /**
     * Contrôle si les cookies sont marqués Secure (HTTPS uniquement).
     * À activer (true) dès qu'un reverse-proxy termine le TLS devant l'appli.
     * false par défaut car ce stack (docker-compose local) ne sert qu'en HTTP.
     */
    @Value("${app.cookie-secure:false}")
    private boolean cookieSecure;

    @PostMapping("/register")
    @Operation(summary = "Inscription d'un nouvel utilisateur")
    public ResponseEntity<UtilisateurResponseDTO> inscrire(
            @Valid @RequestBody RegisterRequestDTO dto
    ) {
        AuthResponseDTO resultat = authService.inscrire(dto);
        return ResponseEntity
                .status(HttpStatus.CREATED)
                .header(HttpHeaders.SET_COOKIE, buildAccessCookie(resultat.accessToken()).toString())
                .header(HttpHeaders.SET_COOKIE, buildRefreshCookie(resultat.refreshToken()).toString())
                .body(resultat.utilisateur());
    }

    @PostMapping("/login")
    @Operation(summary = "Connexion — pose les cookies httpOnly access/refresh")
    public ResponseEntity<UtilisateurResponseDTO> connecter(
            @Valid @RequestBody LoginRequestDTO dto
    ) {
        AuthResponseDTO resultat = authService.connecter(dto);
        return ResponseEntity.ok()
                .header(HttpHeaders.SET_COOKIE, buildAccessCookie(resultat.accessToken()).toString())
                .header(HttpHeaders.SET_COOKIE, buildRefreshCookie(resultat.refreshToken()).toString())
                .body(resultat.utilisateur());
    }

    /**
     * Renouvelle l'access token à partir du refresh token porté par le cookie
     * httpOnly (jamais lu depuis un body JS — le cookie est scoped à /api/auth).
     */
    @PostMapping("/refresh-token")
    @Operation(summary = "Renouveler l'access token à partir du cookie refresh")
    public ResponseEntity<Void> rafraichir(
            @CookieValue(name = "refreshToken", required = false) String refreshToken
    ) {
        if (refreshToken == null) {
            throw new BusinessException("Refresh token manquant.");
        }
        AuthResponseDTO resultat = authService.rafraichirToken(refreshToken);
        return ResponseEntity.ok()
                .header(HttpHeaders.SET_COOKIE, buildAccessCookie(resultat.accessToken()).toString())
                .build();
    }

    /**
     * Retourne le profil de l'utilisateur actuellement authentifié.
     *
     * Utilisé par le frontend au démarrage de l'application pour restaurer
     * la session à partir du cookie httpOnly (le JS ne peut pas savoir
     * autrement si l'utilisateur est encore connecté après un rechargement).
     */
    @GetMapping("/me")
    @Operation(summary = "Profil de l'utilisateur connecté (session courante)")
    public ResponseEntity<UtilisateurResponseDTO> moi(
            @AuthenticationPrincipal Utilisateur utilisateur
    ) {
        return ResponseEntity.ok(authService.utilisateurConnecte(utilisateur));
    }

    /**
     * Déconnexion : efface les cookies access/refresh côté navigateur.
     */
    @PostMapping("/logout")
    @Operation(summary = "Déconnexion — efface les cookies d'authentification")
    public ResponseEntity<Void> deconnecter() {
        return ResponseEntity.ok()
                .header(HttpHeaders.SET_COOKIE, clearCookie("accessToken", "/").toString())
                .header(HttpHeaders.SET_COOKIE, clearCookie("refreshToken", "/api/auth").toString())
                .build();
    }

    // -------------------------------------------------------------------------
    // Construction des cookies
    // -------------------------------------------------------------------------

    private ResponseCookie buildAccessCookie(String token) {
        return ResponseCookie.from("accessToken", token)
                .httpOnly(true)
                .secure(cookieSecure)
                .sameSite("Strict")
                .path("/")
                .maxAge(Duration.ofMillis(accessTokenExpirationMs))
                .build();
    }

    private ResponseCookie buildRefreshCookie(String token) {
        return ResponseCookie.from("refreshToken", token)
                .httpOnly(true)
                .secure(cookieSecure)
                .sameSite("Strict")
                // Path restreint : ce cookie n'est envoyé que vers /api/auth/**,
                // pas sur chaque appel API (réduit l'exposition du refresh token).
                .path("/api/auth")
                .maxAge(Duration.ofMillis(refreshTokenExpirationMs))
                .build();
    }

    private ResponseCookie clearCookie(String name, String path) {
        return ResponseCookie.from(name, "")
                .httpOnly(true)
                .secure(cookieSecure)
                .sameSite("Strict")
                .path(path)
                .maxAge(0)
                .build();
    }
}
