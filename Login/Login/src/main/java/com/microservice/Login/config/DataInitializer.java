package com.microservice.Login.config;

import com.microservice.Login.model.User;
import com.microservice.Login.repository.UserRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

/**
 * Carga dos usuarios de ejemplo al arrancar (solo si no existen).
 *
 * Usuarios:
 *   admin   / admin123   (rol ADMIN)
 *   usuario / usuario123 (rol USER)
 */
@Component
public class DataInitializer implements CommandLineRunner {

    private static final Logger log = LoggerFactory.getLogger(DataInitializer.class);

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    public DataInitializer(UserRepository userRepository, PasswordEncoder passwordEncoder) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Override
    public void run(String... args) {
        createUserIfMissing("admin", "admin123", "ADMIN");
        createUserIfMissing("usuario", "usuario123", "USER");
    }

    private void createUserIfMissing(String username, String rawPassword, String role) {
        if (userRepository.existsByUsername(username)) {
            return;
        }

        User user = new User(username, passwordEncoder.encode(rawPassword), role);
        userRepository.save(user);
        log.info("Usuario de ejemplo creado: {} / {} (rol {})", username, rawPassword, role);
    }
}
