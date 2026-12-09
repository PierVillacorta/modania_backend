package cl.modania.modania_api.dto;

import java.util.Locale;

import com.fasterxml.jackson.annotation.JsonProperty;

import cl.modania.modania_api.validation.ValidationRules;
import jakarta.validation.constraints.*;


public record CreateUserRequest(

    @JsonProperty("full_name")
    @NotBlank(message = "El nombre es obligatorio")
    @Size(max = 50, message = "El nombre no puede superar los 50 caracteres")
    String fullName,

    @NotBlank(message = "El correo es obligatorio")
    @Size(max = 100, message = "El correo no puede superar los 100 caracteres")
    @Pattern(regexp = ValidationRules.ALLOWED_EMAIL, message = ValidationRules.ALLOWED_EMAIL_MESSAGE)
    String email,

    @NotBlank(message = "La contraseña es obligatoria")
    @Size(min = 4, max = 10, message = "La contraseña debe tener entre 4 y 10 caracteres")
    String password,

    @NotBlank(message = "El rol es obligatorio")
    @Pattern(regexp = "ADMIN|SELLER|CUSTOMER", message = "El rol debe ser ADMIN, SELLER o CUSTOMER")
    String role,
        
    @NotBlank(message = "La dirección es obligatoria")
    @Size(max = 300, message = "La dirección no puede superar los 300 caracteres")
    String address,

    @NotBlank(message = "La región es obligatoria")
    @Size(max = 100, message = "La región no puede superar los 100 caracteres")
    String region,

    @NotBlank(message = "La comuna es obligatoria")
    @Size(max = 100, message = "La comuna no puede superar los 100 caracteres")
    String commune) {

    public CreateUserRequest {
        if (email != null) {
            email = email.trim().toLowerCase(Locale.ROOT);
        }
        if (role != null) {
            role = role.trim().toUpperCase(Locale.ROOT);
        }
    }
}