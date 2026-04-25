package com.taller.ecommerce.service;

import com.taller.ecommerce.dto.*;
import com.taller.ecommerce.entity.*;
import com.taller.ecommerce.exception.InsufficientStockException;
import com.taller.ecommerce.exception.ResourceNotFoundException;
import com.taller.ecommerce.repository.OrderRepository;
import com.taller.ecommerce.repository.ProductRepository;
import com.taller.ecommerce.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;


@Service
@RequiredArgsConstructor
@Slf4j
public class OrderService {

    private final OrderRepository orderRepository;
    private final ProductRepository productRepository;
    private final UserRepository userRepository;
    private final AuditService auditService;


    @Transactional
    public OrderResponse createOrder(OrderRequest request, Long userId) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Usuario no encontrado con ID: " + userId));

        Order order = Order.builder()
                .user(user)
                .status(OrderStatus.CONFIRMADA)
                .total(BigDecimal.ZERO)
                .items(new ArrayList<>())
                .build();

        BigDecimal total = BigDecimal.ZERO;

        for (OrderItemRequest itemRequest : request.items()) {
            // Lock pesimista: bloquea la fila del producto hasta que termine la transacción
            Product product = productRepository.findByIdWithLock(itemRequest.productId())
                    .orElseThrow(() -> new ResourceNotFoundException(
                            "Producto no encontrado con ID: " + itemRequest.productId()));

            // validar stock disponible
            if (product.getStock() < itemRequest.quantity()) {
                throw new InsufficientStockException(
                        String.format("Stock insuficiente para '%s'. Disponible: %d, Solicitado: %d",
                                product.getName(), product.getStock(), itemRequest.quantity()));
            }

            // descontar stock
            product.setStock(product.getStock() - itemRequest.quantity());
            productRepository.save(product);

            // crear ítem con precio congelado al momento de la compra
            BigDecimal itemTotal = product.getPrice()
                    .multiply(BigDecimal.valueOf(itemRequest.quantity()));

            OrderItem orderItem = OrderItem.builder()
                    .order(order)
                    .product(product)
                    .quantity(itemRequest.quantity())
                    .unitPrice(product.getPrice())
                    .build();

            order.getItems().add(orderItem);
            total = total.add(itemTotal);
        }

        order.setTotal(total);
        Order savedOrder = orderRepository.save(order);

        auditService.logEvent("ORDER_CREATED", "Order", savedOrder.getId(), userId,
                "Orden creada con " + savedOrder.getItems().size() + " ítems. Total: $" + total);

        log.info("Orden #{} creada para usuario {} - Total: ${}",
                savedOrder.getId(), user.getUsername(), total);

        return toResponse(savedOrder);
    }

    /**
     * órdenes de un usuario específico.
     */
    @Transactional(readOnly = true)
    public List<OrderResponse> findByUserId(Long userId) {
        return orderRepository.findByUserIdOrderByCreatedAtDesc(userId).stream()
                .map(this::toResponse)
                .toList();
    }

    /**
     * todas las órdenes del sistema (solo para ADMIN).
     */
    @Transactional(readOnly = true)
    public List<OrderResponse> findAll() {
        return orderRepository.findAll().stream()
                .map(this::toResponse)
                .toList();
    }

    /**
     *
     * stream para mapear los ítems de la orden.
     */
    private OrderResponse toResponse(Order order) {
        List<OrderItemResponse> items = order.getItems().stream()
                .map(item -> new OrderItemResponse(
                        item.getId(),
                        item.getProduct().getId(),
                        item.getProduct().getName(),
                        item.getQuantity(),
                        item.getUnitPrice()
                ))
                .toList();

        return new OrderResponse(
                order.getId(),
                order.getUser().getId(),
                order.getUser().getUsername(),
                order.getStatus().name(),
                order.getTotal(),
                items,
                order.getCreatedAt()
        );
    }
}
