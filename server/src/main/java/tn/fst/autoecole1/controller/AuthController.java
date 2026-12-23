package tn.fst.autoecole1.controller;

import jakarta.validation.Valid;

import tn.fst.autoecole1.dto.auth.RegisterRequest;
import tn.fst.autoecole1.dto.auth.AuthDtos.AuthResponse;
import tn.fst.autoecole1.dto.auth.LoginRequest;
import tn.fst.autoecole1.dto.auth.ForgotPasswordRequest;
import tn.fst.autoecole1.dto.auth.VerifyResetCodeRequest;
import tn.fst.autoecole1.dto.auth.ResetPasswordRequest;
import tn.fst.autoecole1.service.AuthService;
import tn.fst.autoecole1.service.PasswordResetService;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/auth")
@CrossOrigin(origins = "*")
public class AuthController {

    private final AuthService authService;
    private final PasswordResetService passwordResetService;

    public AuthController(AuthService authService, PasswordResetService passwordResetService) {
        this.authService = authService;
        this.passwordResetService = passwordResetService;
    }

    @PostMapping("/register")
    public ResponseEntity<AuthResponse> register(
            @Valid @RequestBody RegisterRequest request) {

        return ResponseEntity.status(HttpStatus.CREATED)
                .body(authService.register(request));
    }

    /** Permet à la page d'inscription de signaler un email déjà utilisé avant la photo et le paiement. */
    @GetMapping("/email-disponible")
    public ResponseEntity<Map<String, Object>> emailDisponible(@RequestParam String email) {
        return ResponseEntity.ok(Map.of("disponible", authService.emailDisponible(email)));
    }

    @PostMapping("/login")
    public ResponseEntity<AuthResponse> login(
            @Valid @RequestBody LoginRequest request) {

        return ResponseEntity.ok(authService.login(request));
    }

    /** Étape 1 : envoie un code de vérification par email (réponse identique que le compte existe ou non). */
    @PostMapping("/forgot-password")
    public ResponseEntity<Map<String, Object>> forgotPassword(
            @Valid @RequestBody ForgotPasswordRequest request) {

        passwordResetService.demanderCode(request.email);
        return ResponseEntity.ok(Map.of(
                "message", "Si un compte est associé à cet email, un code de vérification vient d'être envoyé."));
    }

    /** Étape 2 : vérifie le code reçu par email. */
    @PostMapping("/verify-reset-code")
    public ResponseEntity<Map<String, Object>> verifyResetCode(
            @Valid @RequestBody VerifyResetCodeRequest request) {

        passwordResetService.verifierCode(request.email, request.code);
        return ResponseEntity.ok(Map.of("valid", true));
    }

    /** Étape 3 : enregistre le nouveau mot de passe (le code est revérifié). */
    @PostMapping("/reset-password")
    public ResponseEntity<Map<String, Object>> resetPassword(
            @Valid @RequestBody ResetPasswordRequest request) {

        passwordResetService.reinitialiser(request.email, request.code, request.newPassword);
        return ResponseEntity.ok(Map.of("message", "Mot de passe modifié. Vous pouvez vous connecter."));
    }
}
