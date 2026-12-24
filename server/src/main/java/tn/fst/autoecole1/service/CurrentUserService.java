package tn.fst.autoecole1.service;

import tn.fst.autoecole1.Entity.Enum.Role;
import tn.fst.autoecole1.Entity.Utilisateur;

public interface CurrentUserService {

    Integer currentUserId();

    Utilisateur requireUser();

    Utilisateur requireRole(Role role);

    Utilisateur requireAdminOuMoniteur();
}