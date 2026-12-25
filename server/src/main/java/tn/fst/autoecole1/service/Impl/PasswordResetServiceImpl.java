package tn.fst.autoecole1.service.Impl;

import tn.fst.autoecole1.service.*;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tn.fst.autoecole1.Entity.ReinitialisationMotDePasse;
import tn.fst.autoecole1.Entity.Utilisateur;
import tn.fst.autoecole1.exception.BusinessException;
import tn.fst.autoecole1.repository.ReinitialisationMotDePasseRepository;
import tn.fst.autoecole1.repository.UtilisateurRepository;

import java.security.SecureRandom;
import java.time.Clock;
import java.time.LocalDateTime;
import java.util.Optional;

/**
 * Mot de passe oublié :
 *  1. demanderCode    : génère un code à 6 chiffres (SecureRandom), stocke son hash BCrypt, l'envoie par email ;
 *  2. verifierCode    : contrôle le code (nombre d'essais limité, expiration) ;
 *  3. reinitialiser   : contrôle à nouveau le code puis enregistre le nouveau mot de passe (BCrypt).
 */
@Service
public class PasswordResetServiceImpl implements PasswordResetService {

    private static final String CODE_INVALIDE = "Code invalide ou expiré.";

    private final UtilisateurRepository utilisateurRepository;
    private final ReinitialisationMotDePasseRepository reinitialisationRepository;
    private final PasswordEncoder passwordEncoder;
    private final EmailService emailService;
    private final Clock clock;
    private final SecureRandom random = new SecureRandom();

    private final long validiteMinutes;
    private final int maxTentatives;
    private final long delaiRenvoiSecondes;

    public PasswordResetServiceImpl(UtilisateurRepository utilisateurRepository,
                                    ReinitialisationMotDePasseRepository reinitialisationRepository,
                                    PasswordEncoder passwordEncoder,
                                    EmailService emailService,
                                    Clock clock,
                                    @Value("${autoecole.reset.code-validite-minutes:15}") long validiteMinutes,
                                    @Value("${autoecole.reset.max-tentatives:5}") int maxTentatives,
                                    @Value("${autoecole.reset.delai-renvoi-secondes:60}") long delaiRenvoiSecondes) {
        this.utilisateurRepository = utilisateurRepository;
        this.reinitialisationRepository = reinitialisationRepository;
        this.passwordEncoder = passwordEncoder;
        this.emailService = emailService;
        this.clock = clock;
        this.validiteMinutes = validiteMinutes;
        this.maxTentatives = maxTentatives;
        this.delaiRenvoiSecondes = delaiRenvoiSecondes;
    }

    /**
     * Envoie un code si le compte existe. La réponse est identique dans tous les cas
     * pour ne pas révéler quelles adresses sont inscrites.
     */
    @Transactional
    @Override
    public void demanderCode(String email) {
        Optional<Utilisateur> trouve = utilisateurRepository.findByEmail(normaliser(email));
        if (trouve.isEmpty() || !trouve.get().isActif()) {
            return;
        }
        envoyerCode(trouve.get());
    }

    /** Changement de mot de passe depuis le profil : le code est envoyé à l'email du compte connecté. */
    @Transactional
    @Override
    public void demanderCodeConnecte(Integer utilisateurId) {
        Utilisateur utilisateur = utilisateurRepository.findById(utilisateurId)
                .orElseThrow(() -> new BusinessException("Compte introuvable.", HttpStatus.NOT_FOUND));
        if (!utilisateur.isActif()) {
            throw new BusinessException("Compte désactivé.", HttpStatus.FORBIDDEN);
        }
        envoyerCode(utilisateur);
    }

    /** Vérifie le code reçu par email puis enregistre le nouveau mot de passe du compte connecté. */
    @Transactional(noRollbackFor = BusinessException.class)
    @Override
    public void changerMotDePasseConnecte(Integer utilisateurId, String code, String nouveauMotDePasse) {
        if (nouveauMotDePasse == null || nouveauMotDePasse.length() < 8 || nouveauMotDePasse.length() > 72) {
            throw new BusinessException("Le mot de passe doit contenir entre 8 et 72 caractères.", HttpStatus.BAD_REQUEST);
        }
        if (code == null || !code.trim().matches("\\d{6}")) {
            throw new BusinessException("Le code doit contenir 6 chiffres.", HttpStatus.BAD_REQUEST);
        }
        Utilisateur utilisateur = utilisateurRepository.findById(utilisateurId)
                .orElseThrow(() -> new BusinessException("Compte introuvable.", HttpStatus.NOT_FOUND));
        reinitialiser(utilisateur.getEmail(), code.trim(), nouveauMotDePasse);
    }

    /**
     * Génère un code à 6 chiffres, enregistre son hash et l'envoie par email. Les anciens codes sont invalidés
     * et un délai minimum est imposé entre deux envois.
     */
    private void envoyerCode(Utilisateur utilisateur) {
        LocalDateTime maintenant = LocalDateTime.now(clock);

        Optional<ReinitialisationMotDePasse> enCours = reinitialisationRepository
                .findFirstByUtilisateurIdAndUtiliseFalseOrderByDateCreationDesc(utilisateur.getId());
        if (enCours.isPresent()
                && enCours.get().getDateCreation().plusSeconds(delaiRenvoiSecondes).isAfter(maintenant)) {
            throw new BusinessException(
                    "Un code vient d'être envoyé. Patientez une minute avant d'en demander un nouveau.",
                    HttpStatus.TOO_MANY_REQUESTS);
        }

        reinitialisationRepository.invaliderPourUtilisateur(utilisateur.getId());

        String code = String.format("%06d", random.nextInt(1_000_000));
        ReinitialisationMotDePasse demande = new ReinitialisationMotDePasse();
        demande.setUtilisateur(utilisateur);
        demande.setCodeHash(passwordEncoder.encode(code));
        demande.setDateCreation(maintenant);
        demande.setDateExpiration(maintenant.plusMinutes(validiteMinutes));
        reinitialisationRepository.save(demande);

        // En cas d'échec d'envoi, l'exception annule la transaction : aucun code orphelin.
        emailService.envoyerCodeReinitialisation(utilisateur.getEmail(), utilisateur.getNom(), code, validiteMinutes);
    }

    /** noRollbackFor : le compteur d'essais doit être enregistré même quand le code est faux. */
    @Transactional(noRollbackFor = BusinessException.class)
    @Override
    public void verifierCode(String email, String code) {
        controlerCode(email, code);
    }

    /**
     * Contrôle le code, enregistre le nouveau mot de passe haché, puis invalide les codes et les sessions
     * ouvertes.
     */
    @Transactional(noRollbackFor = BusinessException.class)
    @Override
    public void reinitialiser(String email, String code, String nouveauMotDePasse) {
        ReinitialisationMotDePasse demande = controlerCode(email, code);
        Utilisateur utilisateur = demande.getUtilisateur();

        utilisateur.setMotDePasse(passwordEncoder.encode(nouveauMotDePasse));
        utilisateur.revoquerJetons(); // déconnecte les sessions ouvertes avec l'ancien mot de passe
        utilisateurRepository.save(utilisateur);

        reinitialisationRepository.invaliderPourUtilisateur(utilisateur.getId());
    }

    /**
     * Vérifie l'expiration, le nombre d'essais et le code. Chaque erreur compte un essai ; au maximum, le code
     * est invalidé.
     */
    private ReinitialisationMotDePasse controlerCode(String email, String code) {
        Utilisateur utilisateur = utilisateurRepository.findByEmail(normaliser(email))
                .orElseThrow(() -> new BusinessException(CODE_INVALIDE, HttpStatus.BAD_REQUEST));

        ReinitialisationMotDePasse demande = reinitialisationRepository
                .findFirstByUtilisateurIdAndUtiliseFalseOrderByDateCreationDesc(utilisateur.getId())
                .orElseThrow(() -> new BusinessException(CODE_INVALIDE, HttpStatus.BAD_REQUEST));

        if (demande.getDateExpiration().isBefore(LocalDateTime.now(clock))
                || demande.getTentatives() >= maxTentatives) {
            demande.setUtilise(true);
            throw new BusinessException(
                    "Code expiré ou trop d'essais. Demandez un nouveau code.", HttpStatus.BAD_REQUEST);
        }

        if (code == null || !passwordEncoder.matches(code, demande.getCodeHash())) {
            demande.setTentatives(demande.getTentatives() + 1);
            int restants = maxTentatives - demande.getTentatives();
            if (restants <= 0) {
                demande.setUtilise(true);
                throw new BusinessException(
                        "Trop d'essais. Demandez un nouveau code.", HttpStatus.BAD_REQUEST);
            }
            throw new BusinessException(
                    "Code incorrect. Il vous reste " + restants + " essai(s).", HttpStatus.BAD_REQUEST);
        }
        return demande;
    }

    /** Email sans espaces autour, ou texte vide s'il est null. */
    private static String normaliser(String email) {
        return email == null ? "" : email.trim();
    }
}