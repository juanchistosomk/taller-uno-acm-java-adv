package com.taller.ecommerce;

import com.taller.ecommerce.dto.OrderItemRequest;
import com.taller.ecommerce.dto.OrderRequest;
import com.taller.ecommerce.dto.OrderResponse;
import com.taller.ecommerce.entity.Product;
import com.taller.ecommerce.entity.Role;
import com.taller.ecommerce.entity.User;
import com.taller.ecommerce.exception.InsufficientStockException;
import com.taller.ecommerce.repository.ProductRepository;
import com.taller.ecommerce.repository.UserRepository;
import com.taller.ecommerce.service.OrderService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.*;

/**
 * 2 test de concurrencia
 *
 *    Resultado ejemplo: las transacciones se serializan automáticamente por producto.
 *
 *   Hilo 1: Lock fila producto    Lee stock = 5 → Resta 3 → stock = 2 → COMMIT → Libera lock
 *   Hilo 2: Espera lock...        Lee stock = 2 → Quiere 4 → ERROR: stock insuficiente
 *
 */
@SpringBootTest
class ConcurrencyTest {

    @Autowired
    private OrderService orderService;

    @Autowired
    private ProductRepository productRepository;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    private Long productId;
    private final int STOCK_INICIAL = 10;

    @BeforeEach
    void setUp() {
        // crear producto de prueba con stock limitado
        Product product = Product.builder()
                .name("Portatil Lenovo Test")
                .description("Producto tecnológico para probar control de concurrencia")
                .price(BigDecimal.valueOf(2500000.00))
                .stock(STOCK_INICIAL)
                .build();
        product = productRepository.save(product);
        productId = product.getId();
    }

    @Test
    @DisplayName("20 hilos intentan comprar 1 unidad de un producto con solo 10 en stock: máximo 10 órdenes exitosas")
    void testConcurrentPurchases_shouldNotOversell() throws InterruptedException {
        int totalHilos = 20;
        int cantidadPorCompra = 1;

        // crear usuarios de prueba para las compras concurrentes
        List<Long> userIds = new ArrayList<>();
        for (int i = 0; i < totalHilos; i++) {
            User user = userRepository.save(User.builder()
                    .username("user_" + i + "_" + System.nanoTime())
                    .email("user_" + i + "_" + System.nanoTime() + "@prueba.com")
                    .password(passwordEncoder.encode("test123"))
                    .role(Role.CLIENTE)
                    .build());
            userIds.add(user.getId());
        }

        // para que todos los hilos arranquen al mismo tiempo
        CountDownLatch startLatch = new CountDownLatch(1);
        CountDownLatch endLatch = new CountDownLatch(totalHilos);

        AtomicInteger exitosas = new AtomicInteger(0);
        AtomicInteger fallidas = new AtomicInteger(0);
        List<String> errores = Collections.synchronizedList(new ArrayList<>());

        ExecutorService executor = Executors.newFixedThreadPool(totalHilos);
        List<Future<?>> futures = new ArrayList<>();

        for (int i = 0; i < totalHilos; i++) {
            final Long userId = userIds.get(i);
            final int threadNum = i;

            futures.add(executor.submit(() -> {
                try {
                    // Esperar a que todos los hilos estén listos
                    startLatch.await();

                    // Intentar crear la orden
                    OrderRequest request = new OrderRequest(
                            List.of(new OrderItemRequest(productId, cantidadPorCompra))
                    );
                    OrderResponse response = orderService.createOrder(request, userId);

                    exitosas.incrementAndGet();
                    System.out.printf("✅ Hilo %d: Orden #%d creada%n",
                            threadNum, response.id());

                } catch (InsufficientStockException e) {
                    fallidas.incrementAndGet();
                    errores.add("Hilo " + threadNum + ": " + e.getMessage());
                    System.out.printf("❌ Hilo %d: %s%n", threadNum, e.getMessage());

                } catch (Exception e) {
                    fallidas.incrementAndGet();
                    errores.add("Hilo " + threadNum + ": " + e.getMessage());
                    System.out.printf("⚠️ Hilo %d: Error - %s%n",
                            threadNum, e.getMessage());

                } finally {
                    endLatch.countDown();
                }
            }));
        }

        // ejecutar todos los hilos al mismo tiempo
        System.out.println("\n🚀 Iniciando " + totalHilos + " compras concurrentes...");
        System.out.println("📦 Stock inicial: " + STOCK_INICIAL);
        System.out.println("🛒 Cantidad por compra: " + cantidadPorCompra);
        System.out.println("─".repeat(60));

        startLatch.countDown(); // dispara todos los hilos simultáneamente

        // esperar a que todos terminen
        endLatch.await();
        executor.shutdown();

        // verificar el stock final
        Product productFinal = productRepository.findById(productId).orElseThrow();

        System.out.println("─".repeat(60));
        System.out.println("\n📊 RESULTADOS:");
        System.out.printf("   Órdenes exitosas:  %d%n", exitosas.get());
        System.out.printf("   Órdenes fallidas:  %d%n", fallidas.get());
        System.out.printf("   Stock inicial:     %d%n", STOCK_INICIAL);
        System.out.printf("   Stock final:       %d%n", productFinal.getStock());
        System.out.printf("   Unidades vendidas: %d%n", STOCK_INICIAL - productFinal.getStock());

        // ASERCIONES: La prueba pasa solo si NO hubo sobreventa
        assertTrue(exitosas.get() <= STOCK_INICIAL,
                "❌ SOBREVENTA DETECTADA: Se crearon " + exitosas.get()
                        + " órdenes pero solo había " + STOCK_INICIAL + " unidades");

        assertEquals(STOCK_INICIAL, exitosas.get() + productFinal.getStock(),
                "❌ Las unidades vendidas + stock restante deben ser iguales al stock inicial");

        assertTrue(productFinal.getStock() >= 0,
                "❌ El stock no puede ser negativo");

        assertEquals(totalHilos, exitosas.get() + fallidas.get(),
                "Todos los hilos deben haber terminado");

        System.out.println("\n✅ TEST EXITOSO: No hubo sobreventa. El lock pesimista funcionó.");
    }

    @Test
    @DisplayName("5 hilos intentan comprar 3 unidades cada uno de un producto con 10 en stock:  máximo 3 órdenes exitosas")
    void testConcurrentBulkPurchases_shouldNotOversell() throws InterruptedException {
        int totalHilos = 5;
        int cantidadPorCompra = 3; // 5 hilos × 3 unidades = 15 > 10 stock

        List<Long> userIds = new ArrayList<>();
        for (int i = 0; i < totalHilos; i++) {
            User user = userRepository.save(User.builder()
                    .username("bulk_user_" + i + "_" + System.nanoTime())
                    .email("bulk" + i + "_" + System.nanoTime() + "@prueba.com")
                    .password(passwordEncoder.encode("test123"))
                    .role(Role.CLIENTE)
                    .build());
            userIds.add(user.getId());
        }

        CountDownLatch startLatch = new CountDownLatch(1);
        CountDownLatch endLatch = new CountDownLatch(totalHilos);

        AtomicInteger exitosas = new AtomicInteger(0);
        AtomicInteger fallidas = new AtomicInteger(0);

        ExecutorService executor = Executors.newFixedThreadPool(totalHilos);

        for (int i = 0; i < totalHilos; i++) {
            final Long userId = userIds.get(i);
            final int threadNum = i;

            executor.submit(() -> {
                try {
                    startLatch.await();

                    OrderRequest request = new OrderRequest(
                            List.of(new OrderItemRequest(productId, cantidadPorCompra))
                    );
                    orderService.createOrder(request, userId);
                    exitosas.incrementAndGet();
                    System.out.printf("✅ Hilo %d: Compra de %d unidades%n",
                            threadNum, cantidadPorCompra);

                } catch (InsufficientStockException e) {
                    fallidas.incrementAndGet();
                    System.out.printf("❌ Hilo %d: %s%n", threadNum, e.getMessage());

                } catch (Exception e) {
                    fallidas.incrementAndGet();
                    System.out.printf("⚠️ Hilo %d: %s%n", threadNum, e.getMessage());

                } finally {
                    endLatch.countDown();
                }
            });
        }

        System.out.println("\n🚀 Iniciando " + totalHilos + " compras de " + cantidadPorCompra + " unidades cada una...");
        System.out.println("📦 Stock inicial: " + STOCK_INICIAL);

        startLatch.countDown();
        endLatch.await();
        executor.shutdown();

        Product productFinal = productRepository.findById(productId).orElseThrow();
        int unidadesVendidas = STOCK_INICIAL - productFinal.getStock();

        System.out.println("\n📊 RESULTADOS:");
        System.out.printf("   Órdenes exitosas:  %d (vendieron %d unidades)%n",
                exitosas.get(), unidadesVendidas);
        System.out.printf("   Órdenes fallidas:  %d%n", fallidas.get());
        System.out.printf("   Stock final:       %d%n", productFinal.getStock());

        // máximo 3 órdenes pueden ser exitosas (3 × 3 = 9 ≤ 10, pero 4 × 3 = 12 > 10)
        assertTrue(unidadesVendidas <= STOCK_INICIAL,
                "❌ SOBREVENTA: Se vendieron " + unidadesVendidas + " unidades con stock de " + STOCK_INICIAL);

        assertTrue(productFinal.getStock() >= 0,
                "❌ El stock no puede ser negativo");

        System.out.println("\n✅ TEST EXITOSO: El control de concurrencia funciona 🍾🍾.");
    }
}
