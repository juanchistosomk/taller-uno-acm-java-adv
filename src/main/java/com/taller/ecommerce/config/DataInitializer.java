package com.taller.ecommerce.config;

import com.taller.ecommerce.entity.Role;
import com.taller.ecommerce.entity.User;
import com.taller.ecommerce.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

/**
 * crea un usuario ADMIN al iniciar la aplicación si no existe.
 * credenciales de prueba:
 *   - Username: admin
 *   - Password: admin123
 */
@Component
@RequiredArgsConstructor
@Slf4j
public class DataInitializer implements CommandLineRunner {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    @Override
    public void run(String... args) {
        if (!userRepository.existsByUsername("admin")) {
            User admin = User.builder()
                    .username("admin")
                    .email("jccastillogo@gmail.com")
                    .password(passwordEncoder.encode("admin123"))
                    .role(Role.ADMIN)
                    .build();

            userRepository.save(admin);
            log.info("Usuario ADMIN creado — username: admin, password: admin123");
        } else {
            log.info("Usuario ADMIN ya existe");
        }
    }
}
