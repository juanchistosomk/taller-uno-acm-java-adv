package com.taller.ecommerce.controller;

import com.taller.ecommerce.dto.ProductRequest;
import com.taller.ecommerce.dto.ProductResponse;
import com.taller.ecommerce.security.AuthenticatedUserProvider;
import com.taller.ecommerce.service.ProductService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/products")
@RequiredArgsConstructor
@Tag(name = "Productos", description = "Gestión de productos e inventario")
public class ProductController {

    private final ProductService productService;
    private final AuthenticatedUserProvider authProvider;

    @GetMapping
    @Operation(summary = "Listar productos activos",
            description = "todos los productos que no han sido eliminados.")
    @ApiResponse(responseCode = "200")
    public ResponseEntity<List<ProductResponse>> findAll() {
        return ResponseEntity.ok(productService.findAllActive());
    }

    @GetMapping("/{id}")
    @Operation(summary = "Obtener producto por ID",
            description = "producto activo por su ID.")
    @ApiResponse(responseCode = "200")
    @ApiResponse(responseCode = "404", description = "Producto no encontrado")
    public ResponseEntity<ProductResponse> findById(@PathVariable Long id) {
        return ResponseEntity.ok(productService.findById(id));
    }

    @PostMapping
    @PreAuthorize("hasRole('ADMIN')")
    @SecurityRequirement(name = "Bearer Authentication")
    @Operation(summary = "Crear producto (ADMIN)",
            description = "Crea un nuevo producto. Solo accesible para admin.")
    @ApiResponse(responseCode = "201")
    @ApiResponse(responseCode = "400", description = "Error de validación")
    @ApiResponse(responseCode = "403", description = "Acceso denegado")
    public ResponseEntity<ProductResponse> create(@Valid @RequestBody ProductRequest request) {
        ProductResponse response = productService.create(request, authProvider.getCurrentUserId());
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    @SecurityRequirement(name = "Bearer Authentication")
    @Operation(summary = "Actualizar producto (ADMIN)",
            description = "Actualiza un producto existente. Solo accesible para admin.")
    @ApiResponse(responseCode = "200")
    @ApiResponse(responseCode = "404", description = "Producto no encontrado")
    @ApiResponse(responseCode = "403", description = "Acceso denegado")
    public ResponseEntity<ProductResponse> update(@PathVariable Long id,
                                                   @Valid @RequestBody ProductRequest request) {
        ProductResponse response = productService.update(id, request, authProvider.getCurrentUserId());
        return ResponseEntity.ok(response);
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    @SecurityRequirement(name = "Bearer Authentication")
    @Operation(summary = "Eliminar producto — soft delete (ADMIN)",
            description = "Marca un producto como inactivo. No se borra de la base de datos.")
    @ApiResponse(responseCode = "204", description = "Producto eliminado")
    @ApiResponse(responseCode = "404", description = "Producto no encontrado")
    @ApiResponse(responseCode = "403", description = "Acceso denegado")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        productService.softDelete(id, authProvider.getCurrentUserId());
        return ResponseEntity.noContent().build();
    }
}
