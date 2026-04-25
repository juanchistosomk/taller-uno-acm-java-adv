package com.taller.ecommerce.service;

import com.taller.ecommerce.dto.AuthResponse;
import com.taller.ecommerce.dto.LoginRequest;
import com.taller.ecommerce.dto.RegisterRequest;
import com.taller.ecommerce.dto.UserResponse;
import com.taller.ecommerce.entity.User;
import com.taller.ecommerce.repository.UserRepository;
import com.taller.ecommerce.security.JwtService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.AuthenticationException;
import org.springframework.stereotype.Service;


@Service
@RequiredArgsConstructor
public class AuthService {

    private final AuthenticationManager authenticationManager;
    private final JwtService jwtService;
    private final UserRepository userRepository;
    private final UserService userService;
    private final AuditService auditService;

    /**
     * Autentica un usuario y retorna un token JWT.
     * registra en auditoría tanto intentos ok como fallidos.
     */
    public AuthResponse login(LoginRequest request) {
        try {
            authenticationManager.authenticate(
                    new UsernamePasswordAuthenticationToken(
                            request.username(),
                            request.password()
                    )
            );
        } catch (AuthenticationException ex) {
            // Registrar intento fallido de login
            User user = userRepository.findByUsername(request.username()).orElse(null);
            Long userId = user != null ? user.getId() : null;

            auditService.logEvent("LOGIN_FAILURE", "User", userId, userId,
                    "Intento fallido de login para usuario: " + request.username());

            throw new BadCredentialsException("Credenciales inválidas");
        }

        // Login exitoso: obtener usuario y generar token
        User user = userRepository.findByUsername(request.username())
                .orElseThrow(() -> new BadCredentialsException("Usuario no encontrado"));

        String token = jwtService.generateToken(user.getUsername(), user.getRole().name());

        auditService.logEvent("LOGIN_SUCCESS", "User", user.getId(), user.getId(),
                "Login exitoso para usuario: " + user.getUsername());

        return new AuthResponse(token, user.getUsername(), user.getRole().name());
    }

    /**
     * Registra un nuevo usuario delegando al UserService.
     */
    public UserResponse register(RegisterRequest request) {
        return userService.register(request);
    }
}
