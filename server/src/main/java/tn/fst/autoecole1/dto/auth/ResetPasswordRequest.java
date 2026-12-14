package tn.fst.autoecole1.dto.auth;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public class ResetPasswordRequest {

    @NotBlank(message = "Email obligatoire")
    @Email(message = "Email invalide")
    public String email;

    @NotBlank(message = "Code obligatoire")
    @Pattern(regexp = "^[0-9]{6}$", message = "Le code doit contenir 6 chiffres.")
    public String code;

    @NotBlank(message = "Nouveau mot de passe obligatoire")
    @Size(min = 8, max = 72, message = "Le mot de passe doit contenir entre 8 et 72 caractères.")
    public String newPassword;
}
