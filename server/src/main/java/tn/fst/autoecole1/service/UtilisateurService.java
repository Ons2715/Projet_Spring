package tn.fst.autoecole1.service;

import tn.fst.autoecole1.dto.commun.MessageDto;
import tn.fst.autoecole1.dto.utilisateur.ProfilDto;
import tn.fst.autoecole1.dto.utilisateur.ProfilRequests.MotDePasseRequest;
import tn.fst.autoecole1.dto.utilisateur.ProfilRequests.PhotoRequest;
import tn.fst.autoecole1.dto.utilisateur.ProfilRequests.ProfilRequest;

public interface UtilisateurService {

    ProfilDto monProfil();

    ProfilDto modifierMonProfil(ProfilRequest request);

    ProfilDto modifierMaPhoto(PhotoRequest request);

    MessageDto demanderCodeMotDePasse();

    MessageDto changerMotDePasse(MotDePasseRequest request);
}
