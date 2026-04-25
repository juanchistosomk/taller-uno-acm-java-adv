# Justificación 

Documento que explica las decisiones de concurrencia, seguridad y arquitectura del sistema.

---

## 1. Estrategia de Concurrencia

### Problema Identificado

En un e-commerce, varios clientes pueden intentar comprar el mismo producto al mismo tiempo.


```
Hilo 1: Lee stock = 5       |
Hilo 2: Lee stock = 5       | ← Ambos leen el mismo stock
Hilo 1: stock = 5 - 3 = 2   |
Hilo 2: stock = 5 - 4 = 1   | ← SOBREVENTA: se vendieron 7 de 5 disponibles
```

### Solución: doble Capa de Protección

#### Capa Principal — Lock Pesimista

En `ProductRepository.findByIdWithLock()`:
```java
@Lock(LockModeType.PESSIMISTIC_WRITE)
@Query("SELECT p FROM Product p WHERE p.id = :id AND p.active = true")
Optional<Product> findByIdWithLock(@Param("id") Long id);
```

Esto genera un `SELECT ... FOR UPDATE` en PostgreSQL, que **bloquea la fila del producto**.
Si otro hilo intenta leer la misma fila, tiene que esperar a que la primera transacción termine.

```
Hilo 1: LOCK fila → Lee stock=5 → Resta 3 → stock=2 → COMMIT → UNLOCK
Hilo 2: Espera... → Lee stock=2 → Quiere 4  → ERROR: stock insuficiente
```

El lock se mantiene durante toda la transacción (`@Transactional` en `OrderService.createOrder()`).

#### Capa Secundaria — Lock Optimista

El campo `@Version` en la entidad `Product`:
```java
@Version
private Integer version;
```

Hibernate va incrementando automáticamente la versión en cada UPDATE. Si en caso qiue dos transacciones
intentan escribir simultáneamente, se detectaría que la versión cambió y se lanzaría
`OptimisticLockException`. Es como un **bloqueo**.

### ¿Por qué Lock Pesimista y no solo Optimista?

El Optimista es adecuado para sistemas con baja probabilidad de conflicto (ej. blogs, foros), donde los usuarios no editar el mismo recurso al mismo tiempo.
Pero para un e-commerce con productos donde muchos clientes pueden intentar comprar el mismo producto simultáneamente el
pesimista es la mejor opción, ya que evita la sobreventa y no requiere reintentos.
En un e-commerce con productos, la probabilidad de conflicto es **alta**, por lo que
el lock pesimista es la mejor opción.

### Evidencia

`ConcurrencyTest.java` lanza 20 hilos simultáneos comprando 1 unidad de un producto
con 10 en stock. Resultado: exactamente 10 órdenes ok, 10 rechazadas, stock final = 0.

---

## 2. Estrategia de Seguridad

### Autenticación — JWT (JSON Web Token)

- Al hacer login, se genera un token JWT firmado con HMAC-SHA256.
- El token contiene: username (subject), rol (claim) con fecha de expiración (1 hora).
- Cada request protegido debe incluir el header: `Authorization: Bearer <token>`.
- El `JwtAuthenticationFilter` intercepta cada request, valida el token y establece
  la autenticación en el `SecurityContext` de Spring Security.

**Se usa JW porque:**
- **Stateless**: no se almacena estado en el servidor, lo que facilita la escalabilidad.
- **Portable**: el token contiene toda la información necesaria para la autorización.

### Autorización — RBAC (Role-Based Access Control)

- **ADMIN**: acceso total
- **CLIENTE**: puede crear órdenes y consultar sus propias órdenes.

Implementado con `@PreAuthorize` en los controladores:
```java
@PreAuthorize("hasRole('ADMIN')")          // Solo ADMIN
@PreAuthorize("hasAnyRole('CLIENTE', 'ADMIN')") // Ambos roles
```

### Contraseñas Seguras — BCrypt

Las contraseñas se cifran con BCrypt:

### Auditoría 

tabla `audit_logs`:
- `LOGIN_SUCCESS` — login exitoso
- `LOGIN_FAILURE` — intento fallido de login
- `ACCESS_DENIED` — intento de acceder a un recurso

---

## 3. Arquitectura — Capas

Es la arquitectura más adecuada para este proyecto porque:

1. **Separación de responsabilidades**: cada capa tiene una función específica.
2. **Bajo acoplamiento**: los controladores no conocen la base de datos; los servicios
   no conocen HTTP.
3. **Testabilidad**: cada capa se puede probar de forma aislada.
4. **Mantenibilidad**: cambios en una capa no afectan a las demás.

### Flujo de una petición

```
HTTP Request
    → JwtAuthenticationFilter (valida token)
    → Controller (valida DTO, delega)
    → Service (@Transactional, lógica de negocio)
    → Repository (acceso a BD, locks)
    → Entity (JPA/Hibernate)
    → PostgreSQL
    ← Respuesta en DTO (record)
    ← ResponseEntity con código HTTP
```


*La arquitectura hexagonal no se utilizó porque es más adecuada para sistemas complejos con múltiples
adaptadores (diferentes bases de datos, mensajería, APIs externas). Para este proyecto,
con un único origen de datos y endpoints REST, la arquitectura en capas es más sencilla.
