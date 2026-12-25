package tn.fst.autoecole1.service;

import tn.fst.autoecole1.dto.auth.RegisterRequest;
import tn.fst.autoecole1.dto.auth.AuthDtos.AuthResponse;
import tn.fst.autoecole1.dto.auth.LoginRequest;

public interface AuthService {

    /** Inscrit un nouveau candidat et le connecte (renvoie son jeton JWT). */
    AuthResponse register(RegisterRequest request);

    /** Connecte un utilisateur avec son email et son mot de passe (renvoie son jeton JWT). */
    AuthResponse login(LoginRequest request);

    /** Indique si aucun compte n'utilise déjà cet email. */
    boolean emailDisponible(String email);
}
