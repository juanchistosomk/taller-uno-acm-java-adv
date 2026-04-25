# Taller E-Commerce API

API REST para gestión de órdenes, usuarios e inventario de una empresa de comercio electrónico.
Por: JCCG

## Tecnologías Utilizadas

| Tecnología        | Versión | Propósito |
|-------------------|---|---|
| Java              | 25 | Lenguaje principal (records, streams, optional) |
| Spring Boot       | 3.4.5 | Framework base |
| Spring Data JPA   |  | Persistencia y repositorios |
| Spring Security   |  | Autenticación y autorización |
| PostgreSQL        | 12.6 | Base de datos relacional |
| Docker Compose    | 3.8 | Contenedor para PostgreSQL |
| JWT (jjwt)        |  | Tokens de autenticación |
| Springdoc openapi | 2.8.6 | Documentación Swagger/OpenAPI |
| Lombok            |  | Reducción de código boilerplate |
| JUnit 5           |  | Tests unitarios y de integración |
| BCrypt            |  | Cifrado  |

---

## Instrucciones de Ejecución

### Prerrequisitos
- Java 25 instalado
- Maven 3.9+
- Docker y Docker Compose

### 1. Clonar el repositorio
```bash
git clone <url-del-repositorio>
cd TallerUnoACM
```

### 2. Levantar la base de datos
```bash
docker-compose up -d
```
Se inicia PostgreSQL 12.6 en el puerto 5432 con:
- **Base de datos:** ecommerce_db
- **Usuario:** ecommerce_user
- **Password:** ecommerce_pass

### 3. Compilar y ejecutar la aplicación
```bash
mvn clean compile
mvn spring-boot:run
```
La aplicación inicia en `http://localhost:8080`

### 4. Acceder a Swagger UI
```
http://localhost:8080/swagger-ui.html
```
[![swagger.png](https://i.postimg.cc/7ZKTJnvN/swagger.png)](https://postimg.cc/nXQL67hs)

### 5. Ejecutar tests de concurrencia
```bash
mvn test -Dtest=ConcurrencyTest
```

---

## Credenciales de Prueba

### Usuario ADMIN (se crea automáticamente al iniciar)
```json
{
  "username": "admin",
  "password": "admin123"
}
```


## Endpoints de la API

### Autenticación (público)
| Método | Endpoint | Descripción |
|---|---|---|
| POST | `/api/auth/register` | Registrar usuario (rol CLIENTE) |
| POST | `/api/auth/login` | Login → retorna token JWT |

### Productos
| Método | Endpoint | Rol | Descripción |
|---|---|---|---|
| GET | `/api/products` | Público | Listar productos activos |
| GET | `/api/products/{id}` | Público | Producto por ID |
| POST | `/api/products` | ADMIN | Crear producto |
| PUT | `/api/products/{id}` | ADMIN | Actualizar producto |
| DELETE | `/api/products/{id}` | ADMIN | Soft delete producto |

### Órdenes
| Método | Endpoint | Rol | Descripción |
|---|---|---|---|
| POST | `/api/orders` | CLIENTE/ADMIN | Crear orden de compra |
| GET | `/api/orders/my-orders` | CLIENTE/ADMIN | Mis órdenes |
| GET | `/api/orders` | ADMIN | Todas las órdenes |

### Usuarios
| Método | Endpoint | Rol | Descripción |
|---|---|---|---|
| GET | `/api/users` | ADMIN | Listar usuarios |
| GET | `/api/users/{id}` | ADMIN | Usuario por ID |
| DELETE | `/api/users/{id}` | ADMIN | Soft delete usuario |

---

## Arquitectura

El proyecto usa **arquitectura de capas**:

```
┌─────────────────────────────────────────────────┐
│                 Cliente / Swagger UI             │
└──────────────────────┬──────────────────────────┘
                       │ HTTP
┌──────────────────────▼──────────────────────────┐
│  Security Layer (JWT Filter + Spring Security)   │
├─────────────────────────────────────────────────┤
│  Controllers (REST endpoints + validación)       │
├─────────────────────────────────────────────────┤
│  Services (Lógica de negocio + @Transactional)   │
├─────────────────────────────────────────────────┤
│  Repositories (Spring JPA)                  │
├─────────────────────────────────────────────────┤
│  Entities (JPA + Hibernate)                      │
├─────────────────────────────────────────────────┤
│  PostgreSQL 12.6 (Docker)                        │
└─────────────────────────────────────────────────┘
```


### Concurrencia
- **Lock pesimista** (`SELECT ... FOR UPDATE`) como mecanismo principal
- **`@Version`** (optimista) como capa secundaria de protección

### Seguridad
- **JWT** stateless (sin sesiones HTTP)
- **BCrypt** para cifrado de contraseñas
- `@PreAuthorize` para roles
- Auditoría  

### Persistencia
- **Soft delete** en User y Product (campo `active`)
- **`@Transactional`** en todos los métodos de servicio

---

## Prueba Concurrente

El test `ConcurrencyTest.java` tiene:
- **Test 1:** 20 hilos compran 1 unidad de un producto con 10 en stock → exactamente 10 ok y 10 fallos
- **Test 2:** 5 hilos compran 3 unidades cada uno de un producto con 10 en stock → máximo 3 ok


