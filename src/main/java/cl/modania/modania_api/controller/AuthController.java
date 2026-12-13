package cl.modania.modania_api.controller;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import cl.modania.modania_api.dto.GoogleLoginRequest;
import cl.modania.modania_api.dto.LoginRequest;
import cl.modania.modania_api.dto.LoginResponse;
import cl.modania.modania_api.dto.RegisterRequest;
import cl.modania.modania_api.dto.UserResponse;
import cl.modania.modania_api.service.AuthService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/v1/auth")
@Tag(name = "Autenticación", description = "Registro público de clientes y acceso")
public class AuthController {

    private final AuthService authService;

    public AuthController(AuthService authService) {
        this.authService = authService;
    }

    @PostMapping("/register")
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Registra una nueva cuenta de cliente y vincula compras previas como invitado")
    @ApiResponse(responseCode = "201", description = "Cuenta de cliente creada")
    @ApiResponse(responseCode = "400", description = "Datos inválidos")
    @ApiResponse(responseCode = "409", description = "El correo ya está registrado")
    public UserResponse register(@Valid @RequestBody RegisterRequest request) {
        return authService.register(request);
    }

    @PostMapping("/login")
    @Operation(summary = "Inicia sesión y entrega un token JWT")
    @ApiResponse(responseCode = "401", description = "Credenciales incorrectas o cuenta inactiva")
    public LoginResponse login(@Valid @RequestBody LoginRequest request) {
        return authService.login(request);
    }

    @PostMapping("/google")
    @Operation(summary = "Inicia sesión o registra automáticamente un cliente con Google")
    @ApiResponse(responseCode = "401", description = "Token de Google inválido o cuenta inactiva")
    public LoginResponse loginWithGoogle(@Valid @RequestBody GoogleLoginRequest request) {
        return authService.loginWithGoogle(request);
    }
}