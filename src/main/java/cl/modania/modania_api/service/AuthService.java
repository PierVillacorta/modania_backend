package cl.modania.modania_api.service;

import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import cl.modania.modania_api.dto.LoginRequest;
import cl.modania.modania_api.dto.LoginResponse;
import cl.modania.modania_api.dto.UserResponse;
import cl.modania.modania_api.entity.User;
import cl.modania.modania_api.exception.UnauthorizedException;
import cl.modania.modania_api.repository.UserRepository;

@Service
public class AuthService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;

    public AuthService(UserRepository userRepository,
                       PasswordEncoder passwordEncoder,
                       JwtService jwtService) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
    }

    @Transactional(readOnly = true)
    public LoginResponse login(LoginRequest request) {
        String cleanEmail = request.email().trim().toLowerCase();

        User user = userRepository.findByEmail(cleanEmail)
                .filter(u -> u.getPasswordHash() != null
                        && passwordEncoder.matches(request.password(), u.getPasswordHash()))
                .orElseThrow(() -> new UnauthorizedException("Correo o contraseña incorrectos"));

        if (!"ACTIVE".equals(user.getAccountStatus())) {
            throw new UnauthorizedException("La cuenta está inactiva");
        }

        return new LoginResponse(
                jwtService.generate(user),
                "Bearer",
                jwtService.expiresInSeconds(),
                UserResponse.from(user));
    }
}