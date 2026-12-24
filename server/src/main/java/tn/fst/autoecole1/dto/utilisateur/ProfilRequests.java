package tn.fst.autoecole1.dto.utilisateur;

/** Requêtes de l'utilisateur connecté sur son propre compte. */
public final class ProfilRequests {

    private ProfilRequests() { }

    /** Seuls les champs présents sont modifiés. */
    public record ProfilRequest(String firstName, String lastName, String email, String telephone, String adresse) { }

    public record PhotoRequest(String photo) { }

    public record MotDePasseRequest(String code, String newPassword) { }
}
