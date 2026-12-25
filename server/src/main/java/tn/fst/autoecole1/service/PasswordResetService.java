package tn.fst.autoecole1.service;

public interface PasswordResetService {

    /** Mot de passe oublié : envoie un code à cet email si un compte actif existe. */
    void demanderCode(String email);

    /** Envoie un code à l'email de l'utilisateur connecté. */
    void demanderCodeConnecte(Integer utilisateurId);

    /** Change le mot de passe de l'utilisateur connecté après vérification du code. */
    void changerMotDePasseConnecte(Integer utilisateurId, String code, String nouveauMotDePasse);

    /** Vérifie le code reçu par email, sans changer le mot de passe. */
    void verifierCode(String email, String code);

    /** Vérifie le code puis enregistre le nouveau mot de passe. */
    void reinitialiser(String email, String code, String nouveauMotDePasse);
}