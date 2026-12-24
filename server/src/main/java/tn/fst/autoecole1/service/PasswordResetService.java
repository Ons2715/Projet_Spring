package tn.fst.autoecole1.service;

public interface PasswordResetService {

    void demanderCode(String email);

    void demanderCodeConnecte(Integer utilisateurId);

    void changerMotDePasseConnecte(Integer utilisateurId, String code, String nouveauMotDePasse);

    void verifierCode(String email, String code);

    void reinitialiser(String email, String code, String nouveauMotDePasse);
}