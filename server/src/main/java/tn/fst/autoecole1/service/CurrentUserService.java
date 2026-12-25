package tn.fst.autoecole1.service;

import tn.fst.autoecole1.Entity.Enum.Role;
import tn.fst.autoecole1.Entity.Utilisateur;

public interface CurrentUserService {

    /** Id de l'utilisateur connecté, ou null si la requête est anonyme. */
    Integer currentUserId();

    /** Utilisateur connecté ; erreur 401 si personne n'est connecté, 403 si le compte est désactivé. */
    Utilisateur requireUser();

    /** Utilisateur connecté, à condition qu'il ait ce rôle ; sinon erreur 403. */
    Utilisateur requireRole(Role role);

    /** Utilisateur connecté, à condition qu'il soit administrateur ou moniteur ; sinon erreur 403. */
    Utilisateur requireAdminOuMoniteur();
}