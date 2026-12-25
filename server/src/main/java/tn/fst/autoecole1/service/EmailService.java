package tn.fst.autoecole1.service;

public interface EmailService {

    /** Envoie par email le code de réinitialisation du mot de passe et sa durée de validité. */
    void envoyerCodeReinitialisation(String destinataire, String nom, String code, long validiteMinutes);
}