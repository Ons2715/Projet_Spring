package tn.fst.autoecole1.dto.auth;

/** Objets de réponse de l'authentification (login / inscription). */
public final class AuthDtos {

    private AuthDtos() { }

    /** {@code firstName} reprend le nom complet, comme dans l'ancienne API, pour ne pas casser le frontend. */
    public record UserDto(
            Integer id,
            String name,
            String firstName,
            String email,
            String telephone,
            String adresse,
            String role,
            String photo) { }

    public record AuthResponse(UserDto user, String token) { }

    public record EmailDisponibleDto(boolean disponible) { }

    public record CodeValideDto(boolean valid) { }
}
