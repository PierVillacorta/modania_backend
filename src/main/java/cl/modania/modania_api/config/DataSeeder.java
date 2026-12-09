package cl.modania.modania_api.config;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

import cl.modania.modania_api.entity.User;
import cl.modania.modania_api.entity.UserType;
import cl.modania.modania_api.repository.UserRepository;
import cl.modania.modania_api.repository.UserTypeRepository;

@Component
public class DataSeeder implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(DataSeeder.class);

    private final UserRepository userRepository;
    private final UserTypeRepository userTypeRepository;
    private final PasswordEncoder passwordEncoder;
    private final boolean enabled;
    private final String adminName;
    private final String adminEmail;
    private final String adminPassword;

    public DataSeeder(UserRepository userRepository,
                      UserTypeRepository userTypeRepository,
                      PasswordEncoder passwordEncoder,
                      @Value("${app.seed.enabled:true}") boolean enabled,
                      @Value("${app.admin.name:Administradora Modania}") String adminName,
                      @Value("${app.admin.email:admin@modaniababy.com}") String adminEmail,
                      @Value("${app.admin.password}") String adminPassword) {
        this.userRepository = userRepository;
        this.userTypeRepository = userTypeRepository;
        this.passwordEncoder = passwordEncoder;
        this.enabled = enabled;
        this.adminName = adminName;
        this.adminEmail = adminEmail;
        this.adminPassword = adminPassword;
    }

    @Override
    public void run(ApplicationArguments args) {
        if (!enabled) {
            return;
        }
        if (adminPassword == null || adminPassword.isBlank() || adminPassword.length() < 8) {
            throw new IllegalStateException("APP_ADMIN_PASSWORD debe configurarse con al menos 8 caracteres");
        }
        if (userRepository.existsByEmail(adminEmail)) {
            return;
        }

        UserType adminType = userTypeRepository.findByName("ADMIN")
                .orElseThrow(() -> new IllegalStateException("Falta el tipo de usuario ADMIN"));

        userRepository.save(new User(
                adminName,
                adminEmail,
                passwordEncoder.encode(adminPassword),
                adminType,
                "Envíos nacionales Shalom",
                "Lima",
                "Lima"));

        log.info("Cuenta administradora única verificada: {}", adminEmail);
    }
}