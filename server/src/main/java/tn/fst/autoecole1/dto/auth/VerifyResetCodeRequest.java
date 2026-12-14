package tn.fst.autoecole1.dto.auth;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;

public class VerifyResetCodeRequest {

    @NotBlank(message = "Email obligatoire")
    @Email(message = "Email invalide")
    public String email;

    @NotBlank(message = "Code obligatoire")
    @Pattern(regexp = "^[0-9]{6}$", message = "Le code doit contenir 6 chiffres.")
    public String code;
}
