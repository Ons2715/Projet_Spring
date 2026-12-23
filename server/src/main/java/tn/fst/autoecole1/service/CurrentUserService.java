package tn.fst.autoecole1.service;

import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import tn.fst.autoecole1.Entity.Enum.Role;
import tn.fst.autoecole1.Entity.Utilisateur;
import tn.fst.autoecole1.exception.BusinessException;
import tn.fst.autoecole1.repository.UtilisateurRepository;

/**
 * Utilisateur connecté, tel que JwtAuthenticationFilter l'a placé dans le SecurityContext
 * (le principal est l'id de l'utilisateur), et contrôle de son rôle.
 */
@Service
public class CurrentUserService {

    private final UtilisateurRepository utilisateurRepository;

    public CurrentUserService(UtilisateurRepository utilisateurRepository) {
        this.utilisateurRepository = utilisateurRepository;
    }

    /** Id de l'utilisateur connecté, ou null si la requête est anonyme. */
    public Integer currentUserId() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        return authentication != null && authentication.getPrincipal() instanceof Integer id ? id : null;
    }

    public Utilisateur requireUser() {
        Integer userId = currentUserId();
        if (userId == null) {
            throw unauthorized();
        }
        Utilisateur utilisateur = utilisateurRepository.findById(userId).orElseThrow(this::unauthorized);
        if (!utilisateur.isActif()) {
            throw new BusinessException("Compte désactivé.", HttpStatus.FORBIDDEN);
        }
        return utilisateur;
    }

    public Utilisateur requireRole(Role role) {
        Utilisateur utilisateur = requireUser();
        if (utilisateur.getRole() != role) {
            throw new BusinessException(messageRole(role), HttpStatus.FORBIDDEN);
        }
        return utilisateur;
    }

    /** Accès autorisé à l'administrateur et aux moniteurs. */
    public Utilisateur requireAdminOuMoniteur() {
        Utilisateur utilisateur = requireUser();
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
