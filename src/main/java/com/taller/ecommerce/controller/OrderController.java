package com.taller.ecommerce.controller;

import com.taller.ecommerce.dto.OrderRequest;
import com.taller.ecommerce.dto.OrderResponse;
import com.taller.ecommerce.security.AuthenticatedUserProvider;
import com.taller.ecommerce.service.OrderService;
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
@RequestMapping("/api/orders")
@RequiredArgsConstructor
@SecurityRequirement(name = "Bearer Authentication")
@Tag(name = "Órdenes", description = "Gestión de órdenes de compra")
public class OrderController {

    private final OrderService orderService;
    private final AuthenticatedUserProvider authProvider;

    @PostMapping
    @PreAuthorize("hasAnyRole('CLIENTE', 'ADMIN')")
    @Operation(summary = "Crear orden de compra",
            description = "Crea una orden con uno o más productos.")
    @ApiResponse(responseCode = "201")
    @ApiResponse(responseCode = "400", description = "Error de validación")
    @ApiResponse(responseCode = "404", description = "Producto no encontrado")
    @ApiResponse(responseCode = "409", description = "Stock insuficiente")
    public ResponseEntity<OrderResponse> create(@Valid @RequestBody OrderRequest request) {
        OrderResponse response = orderService.createOrder(request, authProvider.getCurrentUserId());
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @GetMapping("/my-orders")
    @PreAuthorize("hasAnyRole('CLIENTE', 'ADMIN')")
    @Operation(summary = "Consultar mis órdenes",
            description = "historial de órdenes del usuario autenticado.")
    @ApiResponse(responseCode = "200", description = "Lista de órdenes del usuario")
    public ResponseEntity<List<OrderResponse>> getMyOrders() {
        List<OrderResponse> orders = orderService.findByUserId(authProvider.getCurrentUserId());
        return ResponseEntity.ok(orders);
    }

    @GetMapping
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Consultar todas las órdenes (ADMIN)",
            description = "todas las órdenes del sistema. Solo accesible para admin.")
    @ApiResponse(responseCode = "200")
    @ApiResponse(responseCode = "403", description = "Acceso denegado")
    public ResponseEntity<List<OrderResponse>> getAll() {
        return ResponseEntity.ok(orderService.findAll());
    }
}
