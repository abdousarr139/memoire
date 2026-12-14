package com.agridistrib.security;

import com.agridistrib.entity.Utilisateur;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.ExpiredJwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.MalformedJwtException;
import io.jsonwebtoken.SignatureAlgorithm;
import io.jsonwebtoken.UnsupportedJwtException;
import io.jsonwebtoken.security.Keys;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.security.Key;
import java.util.Date;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.function.Function;

/**
 * Service responsable de toutes les opérations JWT :
 *   - Génération du token d'accès (accessToken)
 *   - Génération du token de rafraîchissement (refreshToken)
 *   - Validation et extraction des données d'un token
 *
 * FONCTIONNEMENT JWT :
 *   Un JWT est composé de 3 parties séparées par des points :
 *   header.payload.signature
 *
 *   - header   : algorithme de signature (HS256)
 *   - payload  : données (claims) : userId, email, role, expiration
 *   - signature : HMAC-SHA256 avec la clé secrète du serveur
 *
 *   Le client stocke le token et l'envoie dans chaque requête :
 *   Authorization: Bearer eyJhbGci...
 *
 * CONFIGURATION (application.yml) :
 *   jwt:
 *     secret: "votre-cle-secrete-base64-256bits-minimum"
 *     expiration: 3600000       # 1 heure en millisecondes
 *     refresh-expiration: 604800000  # 7 jours en millisecondes
 */
@Service
@Slf4j
public class JwtService {

    /**
     * Clé secrète lue depuis application.yml.
     * IMPORTANT : doit faire au moins 256 bits (32 caractères).
     * En production, utiliser une variable d'environnement sécurisée,
     * jamais en dur dans le code source.
     */
    @Value("${jwt.secret}")
    private String secret;

    /**
     * Durée de validité du token d'accès (en millisecondes).
     * Valeur recommandée : 3600000 (1 heure).
     * Court pour limiter l'impact d'un token volé.
     */
    @Value("${jwt.expiration}")
    private long jwtExpiration;

    /**
     * Durée de validité du refresh token (en millisecondes).
     * Valeur recommandée : 604800000 (7 jours).
     * Permet de renouveler l'accessToken sans re-login.
     */
    @Value("${jwt.refresh-expiration}")
    private long refreshExpiration;

    // -------------------------------------------------------------------------
    // Génération des tokens
    // -------------------------------------------------------------------------

    /**
     * Génère un token d'accès JWT pour un utilisateur authentifié.
     *
     * Claims inclus dans le payload :
     *   - sub  : email de l'utilisateur (sujet standard JWT)
     *   - id   : UUID de l'utilisateur (pour les requêtes DB)
     *   - role : rôle Spring Security (ex: "ROLE_AGRICULTEUR")
     *
     * @param utilisateur L'utilisateur authentifié
     * @return Le token JWT signé (String)
     */
    public String genererAccessToken(Utilisateur utilisateur) {
        Map<String, Object> claims = new HashMap<>();
        // On stocke l'ID et le rôle dans le token pour éviter
        // des requêtes DB à chaque validation de token
        claims.put("id", utilisateur.getId().toString());
        claims.put("role", "ROLE_" + utilisateur.getRole().name());
        claims.put("nom", utilisateur.getNom());

        return construireToken(claims, utilisateur.getEmail(), jwtExpiration);
    }

    /**
     * Génère un refresh token (longue durée) pour l'utilisateur.
     *
     * Le refresh token contient moins d'informations que l'access token
     * car il sert uniquement à en générer un nouveau — pas à autoriser
     * l'accès aux ressources protégées.
     *
     * @param utilisateur L'utilisateur authentifié
     * @return Le refresh token JWT signé
     */
    public String genererRefreshToken(Utilisateur utilisateur) {
        Map<String, Object> claims = new HashMap<>();
        claims.put("type", "refresh");
        return construireToken(claims, utilisateur.getEmail(), refreshExpiration);
    }

    /**
     * Vérifie qu'un token est bien un refresh token (claim "type" = "refresh").
     *
     * Sans cette vérification, un access token volé pourrait être utilisé
     * indéfiniment sur /api/auth/refresh-token pour générer de nouveaux
     * access tokens, contournant sa courte durée de vie.
     *
     * @param token Token JWT à vérifier
     * @return true si le claim "type" vaut "refresh"
     */
    public boolean estUnRefreshToken(String token) {
        String type = extraireClaim(token, claims -> claims.get("type", String.class));
        return "refresh".equals(type);
    }

    /**
     * Méthode interne de construction du token JWT.
     *
     * @param claims      Données à inclure dans le payload
     * @param sujet       Identifiant du sujet (email)
     * @param expiration  Durée de validité en millisecondes
     * @return Token JWT signé en Base64URL
     */
    private String construireToken(Map<String, Object> claims, String sujet, long expiration) {
        return Jwts.builder()
                .setClaims(claims)
                .setSubject(sujet)
                // jti (JWT ID) : identifiant unique du token pour éviter le rejeu
                .setId(UUID.randomUUID().toString())
                .setIssuedAt(new Date(System.currentTimeMillis()))
                .setExpiration(new Date(System.currentTimeMillis() + expiration))
                .signWith(getCleSignature(), SignatureAlgorithm.HS256)
                .compact();
    }

    // -------------------------------------------------------------------------
    // Validation des tokens
    // -------------------------------------------------------------------------

    /**
     * Valide un token JWT pour un utilisateur donné.
     *
     * Vérifie :
     *   1. La signature (le token n'a pas été falsifié)
     *   2. L'expiration (le token n'est pas expiré)
     *   3. Le sujet (le token appartient à cet utilisateur)
     *
     * @param token       Token JWT à valider
     * @param utilisateur Utilisateur attendu
     * @return true si le token est valide pour cet utilisateur
     */
    public boolean estTokenValide(String token, Utilisateur utilisateur) {
        final String email = extraireEmail(token);
        return email.equals(utilisateur.getEmail()) && !estTokenExpire(token);
    }

    /**
     * Vérifie si un token est expiré.
     *
     * @param token Token JWT
     * @return true si la date d'expiration est dépassée
     */
    private boolean estTokenExpire(String token) {
        return extraireExpiration(token).before(new Date());
    }

    // -------------------------------------------------------------------------
    // Extraction des données (claims)
    // -------------------------------------------------------------------------

    /**
     * Extrait l'email (sujet) d'un token JWT.
     *
     * C'est la donnée principale utilisée pour identifier l'utilisateur
     * et le charger depuis la base de données.
     *
     * @param token Token JWT
     * @return Email de l'utilisateur
     */
    public String extraireEmail(String token) {
        return extraireClaim(token, Claims::getSubject);
    }

    /**
     * Extrait l'UUID de l'utilisateur depuis le token.
     *
     * Permet d'identifier l'utilisateur sans requête DB supplémentaire
     * pour les opérations courantes dans les Services.
     *
     * @param token Token JWT
     * @return UUID de l'utilisateur
     */
    public UUID extraireUserId(String token) {
        String idStr = extraireClaim(token, claims -> claims.get("id", String.class));
        return UUID.fromString(idStr);
    }

    /**
     * Extrait la date d'expiration d'un token.
     *
     * @param token Token JWT
     * @return Date d'expiration
     */
    public Date extraireExpiration(String token) {
        return extraireClaim(token, Claims::getExpiration);
    }

    /**
     * Méthode générique d'extraction d'un claim.
     *
     * Utilise une Function comme paramètre pour extraire n'importe
     * quelle donnée du payload de façon typée.
     *
     * Exemple : extraireClaim(token, Claims::getSubject) → email
     *
     * @param token          Token JWT
     * @param claimsResolver Fonction d'extraction du claim souhaité
     * @param <T>            Type du claim retourné
     */
    public <T> T extraireClaim(String token, Function<Claims, T> claimsResolver) {
        final Claims claims = extraireTousClaims(token);
        return claimsResolver.apply(claims);
    }

    /**
     * Parse et retourne tous les claims du token.
     *
     * Vérifie la signature lors du parsing — si elle est invalide,
     * JJWT lève une exception (MalformedJwtException, SignatureException...).
     *
     * @param token Token JWT à parser
     * @return Claims (payload décodé)
     */
    private Claims extraireTousClaims(String token) {
        return Jwts.parserBuilder()
                .setSigningKey(getCleSignature())
                .build()
                .parseClaimsJws(token)
                .getBody();
    }

    /**
     * Construit la clé de signature HMAC-SHA256 depuis le secret Base64.
     *
     * Keys.hmacShaKeyFor() vérifie que la clé fait bien 256 bits minimum
     * et lève une exception au démarrage si elle est trop courte.
     *
     * @return Clé de signature javax.crypto.SecretKey
     */
    private Key getCleSignature() {
        byte[] cleBytes = java.util.Base64.getDecoder().decode(secret);
        return Keys.hmacShaKeyFor(cleBytes);
    }

    /**
     * Tente de valider un token et logue les erreurs détaillées.
     *
     * Utilisé dans JwtAuthFilter pour un logging précis des échecs
     * d'authentification (token expiré vs token falsifié).
     *
     * @param token Token à valider
     * @return true si syntaxiquement et structurellement valide
     */
    public boolean estTokenBienForme(String token) {
        try {
            Jwts.parserBuilder()
                    .setSigningKey(getCleSignature())
                    .build()
                    .parseClaimsJws(token);
            return true;
        } catch (ExpiredJwtException e) {
            log.warn("Token JWT expiré : {}", e.getMessage());
        } catch (MalformedJwtException e) {
            log.warn("Token JWT malformé : {}", e.getMessage());
        } catch (UnsupportedJwtException e) {
            log.warn("Token JWT non supporté : {}", e.getMessage());
        } catch (IllegalArgumentException e) {
            log.warn("Token JWT vide ou null : {}", e.getMessage());
        }
        return false;
    }
}