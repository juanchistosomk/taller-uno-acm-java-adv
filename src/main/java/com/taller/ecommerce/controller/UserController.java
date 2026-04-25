package com.taller.ecommerce.controller;

import com.taller.ecommerce.dto.UserResponse;
import com.taller.ecommerce.security.AuthenticatedUserProvider;
import com.taller.ecommerce.service.UserService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;


@RestController
@RequestMapping("/api/users")
@RequiredArgsConstructor
@SecurityRequirement(name = "Bearer Authentication")
@Tag(name = "Usuarios", description = "Gestión de usuarios (ADMIN)")
public class UserController {

    private final UserService userService;
    private final AuthenticatedUserProvider authProvider;

    @GetMapping
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Listar todos los usuarios (ADMIN)",
            description = "la lista de todos los usuarios del sistema.")
    @ApiResponse(responseCode = "200")
    @ApiResponse(responseCode = "403", description = "Acceso denegado")
    public ResponseEntity<List<UserResponse>> findAll() {
        return ResponseEntity.ok(userService.findAll());
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Obtener usuario por ID (ADMIN)",
            description = "información de un usuario específico.")
    @ApiResponse(responseCode = "200")
    @ApiResponse(responseCode = "404", description = "Usuario no encontrado")
    public ResponseEntity<UserResponse> findById(@PathVariable Long id) {
        return ResponseEntity.ok(userService.findById(id));
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Eliminar usuario — soft delete (ADMIN)",
            description = "Marca un usuario como inactivo. No se borra de la base de datos.")
    @ApiResponse(responseCode = "204")
    @ApiResponse(responseCode = "404", description = "Usuario no encontrado")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        userService.softDelete(id, authProvider.getCurrentUserId());
        return ResponseEntity.noContent().build();
    }
}
