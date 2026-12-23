package tn.fst.autoecole1.mapper;

import org.springframework.stereotype.Component;
import tn.fst.autoecole1.Entity.Utilisateur;

import java.util.HashMap;
import java.util.Map;

/** Conversion Utilisateur -> réponse d'authentification (login / inscription). */
@Component
public class AuthMapper {

    public Map<String, Object> toUser(Utilisateur utilisateur) {
        Map<String, Object> user = new HashMap<>();
        user.put("id", utilisateur.getId());
        user.put("name", utilisateur.getNom());
        // Conservé comme dans l'ancienne API pour ne pas casser le frontend.
        user.put("firstName", utilisateur.getNom());
        user.put("email", utilisateur.getEmail());
        user.put("telephone", utilisateur.getTelephone());
        user.put("adresse", utilisateur.getAdresse());
        user.put("role", utilisateur.getRole().name());
        // Photo de profil choisie à l'inscription : affichée sur chaque page dès la connexion.
        user.put("photo", utilisateur.getPhotoProfil());
        return user;
    }

    public Map<String, Object> toAuthResponse(Utilisateur utilisateur, String token) {
        Map<String, Object> response = new HashMap<>();
        response.put("user", toUser(utilisateur));
        response.put("token", token);
        return response;
    }
}
