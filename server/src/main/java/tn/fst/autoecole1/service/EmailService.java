package tn.fst.autoecole1.service;

public interface EmailService {

    void envoyerCodeReinitialisation(String destinataire, String nom, String code, long validiteMinutes);
}