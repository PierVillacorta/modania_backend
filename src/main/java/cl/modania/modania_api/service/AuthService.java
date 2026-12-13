package cl.modania.modania_api.service;

import java.util.Map;
import java.util.UUID;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.server.ResponseStatusException;

import cl.modania.modania_api.dto.*;
import cl.modania.modania_api.entity.User;
import cl.modania.modania_api.entity.UserType;
import cl.modania.modania_api.exception.ConflictException;
import cl.modania.modania_api.exception.UnauthorizedException;
import cl.modania.modania_api.repository.UserRepository;
import cl.modania.modania_api.repository.UserTypeRepository;

@Service
public class AuthService {

    private final UserRepository userRepository;
    private final UserTypeRepository userTypeRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;
    private final OrderService orderService;
    private final RestClient restClient;
    private final String googleClientId;

    public AuthService(UserRepository userRepository,
                       UserTypeRepository userTypeRepository,
                       PasswordEncoder passwordEncoder,
                       JwtService jwtService,
                       OrderService orderService,
                       @Value("${app.google.client-id:}") String googleClientId) {
        this.userRepository = userRepository;
        this.userTypeRepository = userTypeRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
        this.orderService = orderService;
        this.restClient = RestClient.create();
        this.googleClientId = googleClientId;
    }

    @Transactional
    public UserResponse register(RegisterRequest request) {
        String cleanEmail = request.email().trim().toLowerCase();

        if (userRepository.existsByEmail(cleanEmail)) {
            throw new ConflictException("El correo ya está registrado");
        }

        UserType customerType = userTypeRepository.findByName("CUSTOMER")
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.INTERNAL_SERVER_ERROR,
                        "El rol de cliente no está configurado en el sistema"));

        User user = new User(
                request.fullName().trim(),
                cleanEmail,
                passwordEncoder.encode(request.password()),
                customerType,
                request.address().trim(),
                request.region().trim(),
                request.commune().trim());

        User savedUser = userRepository.save(user);
        orderService.linkGuestOrdersToUser(savedUser);

        return UserResponse.from(savedUser);
    }

    @Transactional
    public LoginResponse login(LoginRequest request) {
        String cleanEmail = request.email().trim().toLowerCase();

        User user = userRepository.findByEmail(cleanEmail)
                .filter(u -> u.getPasswordHash() != null
                        && passwordEncoder.matches(request.password(), u.getPasswordHash()))
                .orElseThrow(() -> new UnauthorizedException("Correo o contraseña incorrectos"));

        if (!"ACTIVE".equals(user.getAccountStatus())) {
            throw new UnauthorizedException("La cuenta está inactiva");
        }

        orderService.linkGuestOrdersToUser(user);

        return new LoginResponse(
                jwtService.generate(user),
                "Bearer",
                jwtService.expiresInSeconds(),
                UserResponse.from(user));
    }

    @Transactional
    @SuppressWarnings("unchecked")
    public LoginResponse loginWithGoogle(GoogleLoginRequest request) {
        Map<String, Object> tokenInfo;
        try {
            tokenInfo = restClient.get()
                    .uri("https://oauth2.googleapis.com/tokeninfo?id_token={token}", request.credential().trim())
                    .retrieve()
                    .body(Map.class);
        } catch (RestClientException ex) {
            throw new UnauthorizedException("Token de Google inválido o expirado");
        }

        if (tokenInfo == null) {
            throw new UnauthorizedException("No se pudo validar la credencial de Google");
        }

        String aud = tokenInfo.get("aud") != null ? tokenInfo.get("aud").toString() : "";
        if (googleClientId != null && !googleClientId.isBlank() && !googleClientId.equals(aud)) {
            throw new UnauthorizedException("El token de Google no pertenece a esta aplicación");
        }

        String emailVerified = tokenInfo.get("email_verified") != null
                ? tokenInfo.get("email_verified").toString()
                : "false";
        String rawEmail = tokenInfo.get("email") != null ? tokenInfo.get("email").toString() : "";

        if (!"true".equalsIgnoreCase(emailVerified) || rawEmail.isBlank()) {
            throw new UnauthorizedException("El correo de Google no está verificado");
        }

        String cleanEmail = rawEmail.trim().toLowerCase();
        String fullName = tokenInfo.get("name") != null && !tokenInfo.get("name").toString().isBlank()
                ? tokenInfo.get("name").toString().trim()
                : cleanEmail.split("@")[0];

        UserType customerType = userTypeRepository.findByName("CUSTOMER")
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.INTERNAL_SERVER_ERROR,
                        "El rol de cliente no está configurado en el sistema"));

        User user = userRepository.findByEmail(cleanEmail)
                .orElseGet(() -> userRepository.save(new User(
                        fullName,
                        cleanEmail,
                        passwordEncoder.encode(UUID.randomUUID().toString()),
                        customerType,
                        "",
                        "",
                        "")));

        if (!"ACTIVE".equals(user.getAccountStatus())) {
            throw new UnauthorizedException("La cuenta está inactiva");
        }

        orderService.linkGuestOrdersToUser(user);

        return new LoginResponse(
                jwtService.generate(user),
                "Bearer",
                jwtService.expiresInSeconds(),
                UserResponse.from(user));
    }
}
