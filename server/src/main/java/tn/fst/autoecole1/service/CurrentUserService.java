package tn.fst.autoecole1.service;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import tn.fst.autoecole1.Entity.Enum.Role;
import tn.fst.autoecole1.Entity.Utilisateur;
import tn.fst.autoecole1.exception.BusinessException;
import tn.fst.autoecole1.repository.UtilisateurRepository;

/**
 * Résout l'utilisateur connecté à partir de l'en-tête "Authorization: Bearer <token>"
 * (même mécanisme de session que le reste de l'application) et vérifie son rôle.
 */
@Service
public class CurrentUserService {

    private final AuthSessionService authSessionService;
    private final UtilisateurRepository utilisateurRepository;

    public CurrentUserService(AuthSessionService authSessionService,
                              UtilisateurRepository utilisateurRepository) {
        this.authSessionService = authSessionService;
        this.utilisateurRepository = utilisateurRepository;
    }

    public Utilisateur requireUser(String authorization) {
        if (authorization == null || !authorization.startsWith("Bearer ")) {
            throw unauthorized();
        }
        Integer userId = authSessionService.getUserId(authorization.substring(7).trim());
        if (userId == null) {
            throw unauthorized();
        }
        Utilisateur utilisateur = utilisateurRepository.findById(userId).orElseThrow(this::unauthorized);
        if (!utilisateur.isActif()) {
            throw new BusinessException("Compte désactivé.", HttpStatus.FORBIDDEN);
        }
        return utilisateur;
    }

    public Utilisateur requireRole(String authorization, Role role) {
        Utilisateur utilisateur = requireUser(authorization);
        if (utilisateur.getRole() != role) {
            throw new BusinessException(messageRole(role), HttpStatus.FORBIDDEN);
        }
        return utilisateur;
    }

    /** Accès autorisé à l'administrateur et aux moniteurs. */
    public Utilisateur requireAdminOuMoniteur(String authorization) {
        Utilisateur utilisateur = requireUser(authorization);
        if (utilisateur.getRole() != Role.admin && utilisateur.getRole() != Role.moniteur) {
            throw new BusinessException("Accès réservé à l'administrateur et aux moniteurs.", HttpStatus.FORBIDDEN);
        }
        return utilisateur;
    }

    private String messageRole(Role role) {
        return switch (role) {
            case admin -> "Accès réservé à l'administrateur.";
            case moniteur -> "Accès réservé aux moniteurs.";
            case eleve -> "Accès réservé aux candidats.";
        };
    }

    private BusinessException unauthorized() {
        return new BusinessException("Session invalide. Veuillez vous reconnecter.", HttpStatus.UNAUTHORIZED);
    }
}
