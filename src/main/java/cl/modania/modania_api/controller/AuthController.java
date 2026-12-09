package cl.modania.modania_api.controller;

import org.springframework.web.bind.annotation.*;

import cl.modania.modania_api.dto.LoginRequest;
import cl.modania.modania_api.dto.LoginResponse;
import cl.modania.modania_api.service.AuthService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/v1/auth")
@Tag(name = "Autenticación", description = "Acceso exclusivo de administración")
public class AuthController {

    private final AuthService authService;

    public AuthController(AuthService authService) {
        this.authService = authService;
    }

    @PostMapping("/login")
    @Operation(summary = "Inicia sesión y entrega un token JWT")
    @ApiResponse(responseCode = "401", description = "Credenciales incorrectas o cuenta inactiva")
    public LoginResponse login(@Valid @RequestBody LoginRequest request) {
        return authService.login(request);
    }
}