package com.taller.ecommerce.controller;

import com.taller.ecommerce.dto.AuthResponse;
import com.taller.ecommerce.dto.LoginRequest;
import com.taller.ecommerce.dto.RegisterRequest;
import com.taller.ecommerce.dto.UserResponse;
import com.taller.ecommerce.service.AuthService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;


@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
@Tag(name = "Autenticación", description = "Registro e inicio de sesión de usuarios")
public class AuthController {

    private final AuthService authService;

    @PostMapping("/register")
    @Operation(summary = "Registrar nuevo usuario",
            description = "Crea un usuario con rol CLIENTE")
    @ApiResponse(responseCode = "201")
    @ApiResponse(responseCode = "400", description = "Error de validación")
    @ApiResponse(responseCode = "409", description = "Username o email ya registrado")
    public ResponseEntity<UserResponse> register(@Valid @RequestBody RegisterRequest request) {
        UserResponse response = authService.register(request);
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @PostMapping("/login")
    @Operation(summary = "Iniciar sesión",
            description = "Autentica un usuario y retorna un token JWT válido por 1 hora.")
    @ApiResponse(responseCode = "200")
    @ApiResponse(responseCode = "401", description = "Credenciales inválidas")
    public ResponseEntity<AuthResponse> login(@Valid @RequestBody LoginRequest request) {
        AuthResponse response = authService.login(request);
        return ResponseEntity.ok(response);
    }
}
