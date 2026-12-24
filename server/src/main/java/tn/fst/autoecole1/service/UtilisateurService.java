package tn.fst.autoecole1.service;

<<<<<<< HEAD
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tn.fst.autoecole1.Entity.Utilisateur;
import tn.fst.autoecole1.dto.commun.MessageDto;
import tn.fst.autoecole1.dto.utilisateur.ProfilDto;
import tn.fst.autoecole1.dto.utilisateur.ProfilRequests.MotDePasseRequest;
import tn.fst.autoecole1.dto.utilisateur.ProfilRequests.PhotoRequest;
import tn.fst.autoecole1.dto.utilisateur.ProfilRequests.ProfilRequest;
import tn.fst.autoecole1.exception.BusinessException;
import tn.fst.autoecole1.mapper.UtilisateurMapper;
import tn.fst.autoecole1.repository.EleveRepository;
import tn.fst.autoecole1.repository.MoniteurRepository;
import tn.fst.autoecole1.repository.UtilisateurRepository;

/** Profil et mot de passe de l'utilisateur connecté. La gestion des comptes est dans AdminService. */
@Service
public class UtilisateurService {

    private static final int PHOTO_MAX = 2_000_000;

    private final UtilisateurRepository utilisateurRepository;
    private final EleveRepository eleveRepository;
    private final MoniteurRepository moniteurRepository;
    private final PasswordResetService passwordResetService;
    private final CurrentUserService currentUser;
    private final UtilisateurMapper mapper;

    public UtilisateurService(UtilisateurRepository utilisateurRepository, EleveRepository eleveRepository,
                              MoniteurRepository moniteurRepository, PasswordResetService passwordResetService,
                              CurrentUserService currentUser,
                              UtilisateurMapper mapper) {
        this.utilisateurRepository = utilisateurRepository;
        this.eleveRepository = eleveRepository;
        this.moniteurRepository = moniteurRepository;
        this.passwordResetService = passwordResetService;
        this.currentUser = currentUser;
        this.mapper = mapper;
    }

    @Transactional(readOnly = true)
    public ProfilDto monProfil() {
        return profil(currentUser.requireUser());
    }

    @Transactional
    public ProfilDto modifierMonProfil(ProfilRequest request) {
        Utilisateur utilisateur = currentUser.requireUser();
        if (request == null) {
            throw invalide("Données de profil manquantes.");
        }
        String nom = nouveauNom(utilisateur, request);
        String email = nouvelEmail(utilisateur, request);
        if (request.telephone() != null
                && (request.telephone().isBlank() || request.telephone().trim().length() > 15)) {
            throw invalide("Téléphone invalide.");
        }

        mapper.modifier(request, nom, email, utilisateur);
        return profil(utilisateurRepository.saveAndFlush(utilisateur));
    }

    @Transactional
    public ProfilDto modifierMaPhoto(PhotoRequest request) {
        Utilisateur utilisateur = currentUser.requireUser();
        if (request == null || request.photo() == null || request.photo().isBlank()) {
            throw invalide("Photo manquante.");
        }
        if (request.photo().length() > PHOTO_MAX) {
            throw invalide("La photo est trop volumineuse.");
        }
        mapper.modifier(request, utilisateur);
        return profil(utilisateurRepository.saveAndFlush(utilisateur));
    }

    // Non transactionnelles : PasswordResetService gère sa transaction (les tentatives échouées sont conservées).

    /** Étape 1 du changement de mot de passe : envoie un code à l'email du compte connecté. */
    public MessageDto demanderCodeMotDePasse() {
        passwordResetService.demanderCodeConnecte(currentUser.requireUser().getId());
        return new MessageDto("Un code de vérification a été envoyé à votre adresse email.");
    }

    /** Étape 2 : vérifie le code reçu par email et enregistre le nouveau mot de passe. */
    public MessageDto changerMotDePasse(MotDePasseRequest request) {
        passwordResetService.changerMotDePasseConnecte(currentUser.requireUser().getId(),
                request == null ? null : request.code(),
                request == null ? null : request.newPassword());
        return new MessageDto("Mot de passe modifié. Veuillez vous reconnecter.");
    }

    private String nouveauNom(Utilisateur utilisateur, ProfilRequest request) {
        if (request.firstName() == null && request.lastName() == null) {
            return utilisateur.getNom();
        }
        String[] actuel = (utilisateur.getNom() == null ? "" : utilisateur.getNom()).trim().split("\\s+", 2);
        String prenom = request.firstName() == null ? actuel[0] : request.firstName().trim();
        String nom = request.lastName() == null
                ? (actuel.length > 1 ? actuel[1] : "")
                : request.lastName().trim();
        String complet = (prenom + " " + nom).trim();
        if (prenom.isBlank() || complet.length() > 100) {
            throw invalide("Nom invalide.");
        }
        return complet;
    }

    private String nouvelEmail(Utilisateur utilisateur, ProfilRequest request) {
        if (request.email() == null) {
            return utilisateur.getEmail();
        }
        String email = request.email().trim();
        if (email.isBlank() || email.length() > 100) {
            throw invalide("Adresse email invalide.");
        }
        utilisateurRepository.findByEmail(email)
                .filter(autre -> !autre.getId().equals(utilisateur.getId()))
                .ifPresent(autre -> {
                    throw new BusinessException("Cette adresse email existe déjà.", HttpStatus.CONFLICT);
                });
        return email;
    }

    private ProfilDto profil(Utilisateur utilisateur) {
        return mapper.toProfil(utilisateur,
                eleveRepository.findById(utilisateur.getId()).orElse(null),
                moniteurRepository.findById(utilisateur.getId()).orElse(null));
    }

    private static BusinessException invalide(String message) {
        return new BusinessException(message, HttpStatus.BAD_REQUEST);
    }
}
=======
import tn.fst.autoecole1.Entity.Utilisateur;
import java.util.List;

public interface UtilisateurService {

    List<Utilisateur> getAllUtilisateurs();

    Utilisateur getUtilisateurById(Integer id);

    Utilisateur getUtilisateurByEmail(String email);

    Utilisateur saveUtilisateur(Utilisateur utilisateur);

    Utilisateur updateUtilisateur(
            Integer id, Utilisateur utilisateur);

    void deleteUtilisateur(Integer id);
}
>>>>>>> 658930f (Séparer les services en interfaces et implémentations)
