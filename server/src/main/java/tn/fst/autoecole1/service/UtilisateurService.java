package tn.fst.autoecole1.service;

import tn.fst.autoecole1.dto.commun.MessageDto;
import tn.fst.autoecole1.dto.utilisateur.ProfilDto;
import tn.fst.autoecole1.dto.utilisateur.ProfilRequests.MotDePasseRequest;
import tn.fst.autoecole1.dto.utilisateur.ProfilRequests.PhotoRequest;
import tn.fst.autoecole1.dto.utilisateur.ProfilRequests.ProfilRequest;

public interface UtilisateurService {

    /** Profil de l'utilisateur connecté. */
    ProfilDto monProfil();

    /** Modifie le nom, l'email ou le téléphone de l'utilisateur connecté. */
    ProfilDto modifierMonProfil(ProfilRequest request);

    /** Change la photo de l'utilisateur connecté. */
    ProfilDto modifierMaPhoto(PhotoRequest request);

    /** Étape 1 du changement de mot de passe : envoie un code par email. */
    MessageDto demanderCodeMotDePasse();

    /** Étape 2 : vérifie le code et enregistre le nouveau mot de passe. */
    MessageDto changerMotDePasse(MotDePasseRequest request);
}
