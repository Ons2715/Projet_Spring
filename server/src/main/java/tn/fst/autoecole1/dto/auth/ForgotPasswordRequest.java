package tn.fst.autoecole1.dto.auth;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;

public class ForgotPasswordRequest {

    @NotBlank(message = "Email obligatoire")
    @Email(message = "Email invalide")
    public String email;
}
