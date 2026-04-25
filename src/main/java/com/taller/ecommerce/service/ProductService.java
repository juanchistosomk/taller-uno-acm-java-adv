package com.taller.ecommerce.service;

import com.taller.ecommerce.dto.ProductRequest;
import com.taller.ecommerce.dto.ProductResponse;
import com.taller.ecommerce.entity.Product;
import com.taller.ecommerce.exception.ResourceNotFoundException;
import com.taller.ecommerce.repository.ProductRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
public class ProductService {

    private final ProductRepository productRepository;
    private final AuditService auditService;


    @Transactional(readOnly = true)
    public List<ProductResponse> findAllActive() {
        return productRepository.findByActiveTrue().stream()
                .map(this::toResponse)
                .toList();
    }

    /**
     * busca un producto activo por ID y usa Optional para manejar el caso de no encontrado.
     */
    @Transactional(readOnly = true)
    public ProductResponse findById(Long id) {
        return productRepository.findByIdAndActiveTrue(id)
                .map(this::toResponse)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Producto no encontrado con ID: " + id));
    }

    /**
     * crea un nuevo producto
     */
    @Transactional
    public ProductResponse create(ProductRequest request, Long userId) {
        Product product = Product.builder()
                .name(request.name())
                .description(request.description())
                .price(request.price())
                .stock(request.stock())
                .build();

        Product saved = productRepository.save(product);

        auditService.logEvent("PRODUCT_CREATED", "Product", saved.getId(), userId,
                "Producto creado: " + saved.getName());

        return toResponse(saved);
    }

    /**
     * actualiza un producto existente y registra auditoría.
     */
    @Transactional
    public ProductResponse update(Long id, ProductRequest request, Long userId) {
        Product product = productRepository.findByIdAndActiveTrue(id)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Producto no encontrado con ID: " + id));

        product.setName(request.name());
        product.setDescription(request.description());
        product.setPrice(request.price());
        product.setStock(request.stock());

        Product saved = productRepository.save(product);

        auditService.logEvent("PRODUCT_UPDATED", "Product", saved.getId(), userId,
                "Producto actualizado: " + saved.getName());

        return toResponse(saved);
    }

    /**
     * eliminación lógica (soft delete) de un producto.
     */
    @Transactional
    public void softDelete(Long id, Long userId) {
        Product product = productRepository.findByIdAndActiveTrue(id)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Producto no encontrado con ID: " + id));

        product.setActive(false);
        productRepository.save(product);

        auditService.logEvent("PRODUCT_DELETED", "Product", id, userId,
                "Producto eliminado (soft delete): " + product.getName());
    }


    private ProductResponse toResponse(Product product) {
        return new ProductResponse(
                product.getId(),
                product.getName(),
                product.getDescription(),
                product.getPrice(),
                product.getStock(),
                product.getActive(),
                product.getCreatedAt(),
                product.getUpdatedAt()
        );
    }
}
