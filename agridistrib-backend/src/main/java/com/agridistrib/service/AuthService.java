package com.agridistrib.service;

import com.agridistrib.dto.request.LoginRequestDTO;
import com.agridistrib.dto.request.RegisterRequestDTO;
import com.agridistrib.dto.response.AuthResponseDTO;
import com.agridistrib.dto.response.UtilisateurResponseDTO;
import com.agridistrib.entity.Utilisateur;
import com.agridistrib.entity.enums.Role;
import com.agridistrib.exception.BusinessException;
import com.agridistrib.repository.UtilisateurRepository;
import com.agridistrib.security.JwtService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Service gérant l'authentification des utilisateurs.
 *
 * Responsabilités :
 *   - Inscription d'un nouvel utilisateur (hachage du mot de passe)
 *   - Connexion avec email + mot de passe → génération JWT
 *   - Renouvellement du token d'accès via le refresh token
 *
 * Séparation des responsabilités :
 *   Ce service ne gère QUE l'auth. La création du profil
 *   Agriculteur/Distributeur est faite dans leurs services dédiés.
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class AuthService {

    private final UtilisateurRepository utilisateurRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;
    private final AuthenticationManager authenticationManager;

    /**
     * Inscrit un nouvel utilisateur sur la plateforme.
     *
     * Étapes :
     *   1. Vérifier que l'email et le téléphone ne sont pas déjà utilisés
     *   2. Hacher le mot de passe avec BCrypt
     *   3. Créer l'entité Utilisateur et la sauvegarder
     *   4. Générer et retourner les tokens JWT
     *
     * @param dto Données d'inscription validées par @Valid dans le Controller
     * @return Tokens JWT + profil utilisateur créé
     * @throws BusinessException si l'email ou le téléphone est déjà pris
     */
    @Transactional
    public AuthResponseDTO inscrire(RegisterRequestDTO dto) {

        // Vérification unicité email
        if (utilisateurRepository.existsByEmail(dto.email())) {
            throw new BusinessException(
                    "Un compte existe déjà avec l'email : " + dto.email()
            );
        }

        // Vérification unicité téléphone
        if (utilisateurRepository.existsByTelephone(dto.telephone())) {
            throw new BusinessException(
                    "Ce numéro de téléphone est déjà associé à un compte."
            );
        }

        // Validation et conversion du rôle
        Role role;
        try {
            role = Role.valueOf(dto.role().toUpperCase());
        } catch (IllegalArgumentException e) {
            throw new BusinessException(
                    "Rôle invalide : " + dto.role() +
                            ". Valeurs acceptées pour l'inscription publique : AGRICULTEUR, ACHETEUR"
            );
        }

        // Seuls AGRICULTEUR et ACHETEUR peuvent s'inscrire librement :
        //   - AGRICULTEUR : complète ensuite son profil (NIN, superficie...) pour vendre/recevoir des quotas
        //   - ACHETEUR    : peut directement passer commande sur la marketplace, aucun profil supplémentaire requis
        // DISTRIBUTEUR et ADMIN restent réservés à la création par un administrateur
        // (contrôle métier : zone d'agence, permissions étendues).
        if (role != Role.AGRICULTEUR && role != Role.ACHETEUR) {
            throw new BusinessException(
                    "L'inscription publique est réservée aux rôles AGRICULTEUR et ACHETEUR. " +
                            "Pour un compte DISTRIBUTEUR ou ADMIN, contactez un administrateur."
            );
        }

        // Construction de l'entité avec mot de passe haché
        Utilisateur utilisateur = Utilisateur.builder()
                .nom(dto.nom())
                .prenom(dto.prenom())
                .email(dto.email().toLowerCase()) // Normalisation email
                .telephone(dto.telephone())
                .motDePasse(passwordEncoder.encode(dto.motDePasse())) // Hash BCrypt
                .role(role)
                .region(dto.region())
                .actif(true)
                .build();

        utilisateur = utilisateurRepository.save(utilisateur);
        log.info("Nouvel utilisateur inscrit : {} ({})", utilisateur.getEmail(), role);

        return construireAuthResponse(utilisateur);
    }

    /**
     * Connecte un utilisateur et retourne ses tokens JWT.
     *
     * Délègue la vérification des credentials à Spring Security
     * via AuthenticationManager (qui utilise BCrypt + DB).
     *
     * @param dto Email + mot de passe en clair
     * @return Tokens JWT + profil utilisateur
     * @throws BusinessException si les credentials sont incorrects
     */
    @Transactional(readOnly = true)
    public AuthResponseDTO connecter(LoginRequestDTO dto) {
        try {
            // Spring Security vérifie email + mot de passe BCrypt
            // Lance BadCredentialsException si invalide
            authenticationManager.authenticate(
                    new UsernamePasswordAuthenticationToken(
                            dto.email().toLowerCase(),
                            dto.motDePasse()
                    )
            );
        } catch (BadCredentialsException e) {
            // Message générique pour ne pas donner d'info à un attaquant
            // (ne pas dire "email inconnu" ou "mauvais mot de passe" séparément)
            throw new BusinessException("Email ou mot de passe incorrect.");
        }

        Utilisateur utilisateur = utilisateurRepository
                .findByEmail(dto.email().toLowerCase())
                .orElseThrow(() -> new BusinessException("Compte introuvable."));

        // Vérifier que le compte est actif
        if (!utilisateur.isActif()) {
            throw new BusinessException(
                    "Votre compte a été désactivé. Contactez l'administration."
            );
        }

        log.info("Connexion réussie : {}", utilisateur.getEmail());
        return construireAuthResponse(utilisateur);
    }

    /**
     * Renouvelle l'access token à partir d'un refresh token valide.
     *
     * Le refresh token est vérifié (validité, signature, expiration).
     * Si valide, un nouvel access token est généré sans re-login.
     *
     * @param refreshToken Le refresh token envoyé par le client
     * @return Nouveau access token + même refresh token
     * @throws BusinessException si le refresh token est invalide/expiré
     */
    @Transactional(readOnly = true)
    public AuthResponseDTO rafraichirToken(String refreshToken) {

        // Vérifier la structure du refresh token
        if (!jwtService.estTokenBienForme(refreshToken)) {
            throw new BusinessException("Refresh token invalide ou expiré.");
        }

        // Refuser un access token présenté comme refresh token
        if (!jwtService.estUnRefreshToken(refreshToken)) {
            throw new BusinessException("Ce token n'est pas un refresh token valide.");
        }

        String email = jwtService.extraireEmail(refreshToken);

        Utilisateur utilisateur = utilisateurRepository
                .findByEmail(email)
                .orElseThrow(() -> new BusinessException("Compte introuvable."));

        // Valider le token pour cet utilisateur
        if (!jwtService.estTokenValide(refreshToken, utilisateur)) {
            throw new BusinessException("Refresh token invalide.");
        }

        // Générer uniquement un nouveau access token (pas de nouveau refresh)
        String nouvelAccessToken = jwtService.genererAccessToken(utilisateur);

        return new AuthResponseDTO(
                nouvelAccessToken,
                refreshToken, // Le refresh token original reste valide
                "Bearer",
                3600,
                mapperVersDTO(utilisateur)
        );
    }

    // -------------------------------------------------------------------------
    // Méthodes utilitaires privées
    // -------------------------------------------------------------------------

    /**
     * Construit la réponse d'authentification complète avec les deux tokens.
     *
     * @param utilisateur Utilisateur authentifié
     * @return DTO de réponse avec access token, refresh token et profil
     */
    private AuthResponseDTO construireAuthResponse(Utilisateur utilisateur) {
        String accessToken = jwtService.genererAccessToken(utilisateur);
        String refreshToken = jwtService.genererRefreshToken(utilisateur);

        return new AuthResponseDTO(
                accessToken,
                refreshToken,
                "Bearer",
                3600,   // durée en secondes pour information du client
                mapperVersDTO(utilisateur)
        );
    }

    /**
     * Convertit une entité Utilisateur en DTO de réponse.
     * Le mot de passe n'est JAMAIS inclus.
     *
     * @param u Entité utilisateur
     * @return DTO sans données sensibles
     */
    private UtilisateurResponseDTO mapperVersDTO(Utilisateur u) {
        return new UtilisateurResponseDTO(
                u.getId(), u.getNom(), u.getPrenom(),
                u.getEmail(), u.getTelephone(),
                u.getRole(), u.getRegion(),
                u.isActif(), u.getCreatedAt()
        );
    }

    /**
     * Convertit l'utilisateur authentifié (SecurityContext) en DTO de réponse.
     *
     * Utilisé par GET /api/auth/me pour restaurer la session côté client
     * (ex: après un rechargement de page) sans jamais exposer les tokens
     * eux-mêmes — ils vivent uniquement dans les cookies httpOnly.
     */
    public UtilisateurResponseDTO utilisateurConnecte(Utilisateur utilisateur) {
        return mapperVersDTO(utilisateur);
    }

    /**
     * Permet à un administrateur de créer un compte pour un autre utilisateur
     * (ex: DISTRIBUTEUR). Ne retourne pas de tokens car l'admin crée le compte
     * pour un tiers.
     */
    @Transactional
    public UtilisateurResponseDTO creerCompteParAdmin(RegisterRequestDTO dto) {

        if (utilisateurRepository.existsByEmail(dto.email())) {
            throw new BusinessException(
                    "Un compte existe déjà avec l'email : " + dto.email()
            );
        }

        if (utilisateurRepository.existsByTelephone(dto.telephone())) {
            throw new BusinessException(
                    "Ce numéro de téléphone est déjà associé à un compte."
            );
        }

        Role role;
        try {
            role = Role.valueOf(dto.role().toUpperCase());
        } catch (IllegalArgumentException e) {
            throw new BusinessException("Rôle invalide : " + dto.role());
        }

        // Interdire la création d'ADMIN via cet endpoint
        if (role == Role.ADMIN) {
            throw new BusinessException("Impossible de créer un compte ADMIN via cet endpoint.");
        }

        // L'admin peut créer DISTRIBUTEUR ou AGRICULTEUR si nécessaire,
        // mais la règle métier demandée est principalement pour DISTRIBUTEUR.

        Utilisateur utilisateur = Utilisateur.builder()
                .nom(dto.nom())
                .prenom(dto.prenom())
                .email(dto.email().toLowerCase())
                .telephone(dto.telephone())
                .motDePasse(passwordEncoder.encode(dto.motDePasse()))
                .role(role)
                .region(dto.region())
                .actif(true)
                .build();

        utilisateur = utilisateurRepository.save(utilisateur);
        log.info("Compte créé par ADMIN : {} ({})", utilisateur.getEmail(), role);

        return mapperVersDTO(utilisateur);
    }
}