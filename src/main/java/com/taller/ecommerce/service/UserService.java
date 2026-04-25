package com.taller.ecommerce.service;

import com.taller.ecommerce.dto.RegisterRequest;
import com.taller.ecommerce.dto.UserResponse;
import com.taller.ecommerce.entity.Role;
import com.taller.ecommerce.entity.User;
import com.taller.ecommerce.exception.DuplicateResourceException;
import com.taller.ecommerce.exception.ResourceNotFoundException;
import com.taller.ecommerce.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;


@Service
@RequiredArgsConstructor
public class UserService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final AuditService auditService;

    /**
     * registra un nuevo usuario con rol CLIENTE.
     *
     */
    @Transactional
    public UserResponse register(RegisterRequest request) {
        // Validar unicidad de username y email
        if (userRepository.existsByUsername(request.username())) {
            throw new DuplicateResourceException(
                    "El username '" + request.username() + "' ya está registrado");
        }
        if (userRepository.existsByEmail(request.email())) {
            throw new DuplicateResourceException(
                    "El email '" + request.email() + "' ya está registrado");
        }

        User user = User.builder()
                .username(request.username())
                .email(request.email())
                .password(passwordEncoder.encode(request.password()))
                .role(Role.CLIENTE)
                .build();

        User saved = userRepository.save(user);

        auditService.logEvent("USER_REGISTERED", "User", saved.getId(), saved.getId(),
                "Usuario registrado: " + saved.getUsername());

        return toResponse(saved);
    }

    /**
     * todos los usuarios (para ADMIN).
     */
    @Transactional(readOnly = true)
    public List<UserResponse> findAll() {
        return userRepository.findAll().stream()
                .map(this::toResponse)
                .toList();
    }

    /**
     * busca un usuario por ID.
     */
    @Transactional(readOnly = true)
    public UserResponse findById(Long id) {
        return userRepository.findById(id)
                .map(this::toResponse)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Usuario no encontrado con ID: " + id));
    }

    /**
     * eliminación lógica (soft delete) de usuario.
     */
    @Transactional
    public void softDelete(Long id, Long adminUserId) {
        User user = userRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Usuario no encontrado con ID: " + id));

        user.setActive(false);
        userRepository.save(user);

        auditService.logEvent("USER_DELETED", "User", id, adminUserId,
                "Usuario eliminado (soft delete): " + user.getUsername());
    }


    private UserResponse toResponse(User user) {
        return new UserResponse(
                user.getId(),
                user.getUsername(),
                user.getEmail(),
                user.getRole().name(),
                user.getActive(),
                user.getCreatedAt()
        );
    }
}
