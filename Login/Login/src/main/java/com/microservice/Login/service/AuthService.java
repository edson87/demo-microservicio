package com.microservice.Login.service;

import com.microservice.Login.dto.LoginRequest;
import com.microservice.Login.dto.LoginResponse;
import com.microservice.Login.exception.InvalidCredentialsException;
import com.microservice.Login.model.User;
import com.microservice.Login.repository.UserRepository;
import com.microservice.Login.security.JwtService;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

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
        User user = userRepository.findByUsername(request.username().trim())
                .orElseThrow(InvalidCredentialsException::new);

        // BCrypt compara la contrasena enviada contra el hash guardado.
        if (!passwordEncoder.matches(request.password(), user.getPassword()) || !user.isEnabled()) {
            throw new InvalidCredentialsException();
        }

        String token = jwtService.generateToken(user);

        return new LoginResponse(
                token,
                "Bearer",
                user.getUsername(),
                user.getRole(),
                jwtService.getExpirationSeconds());
    }
}
