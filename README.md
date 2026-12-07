# Ecommerce API

API REST para la prueba técnica PRT-209 – Ingeniero de Desarrollo. Permite administrar usuarios, productos, inventarios y promociones, registrar compras normales y aleatorias, consultar pedidos y generar reportes y registros de auditoría.

**Frontend:** [ecommerce-web](https://github.com/jhfranco2/ecommerce-web) · **Rama de entrega:** `main`.

## 1. Tecnologías

| Tecnología | Uso |
| --- | --- |
| Java 17 y Spring Boot 3.5.16 | API REST y lógica de aplicación |
| Spring Security / JWT | Autenticación y autorización por roles |
| Spring Data JPA y Spring JDBC | Acceso a datos |
| MySQL 8.4 / Flyway | Persistencia y versionamiento del esquema |
| Maven Wrapper | Compilación y gestión de dependencias |
| Springdoc OpenAPI / Swagger UI | Documentación interactiva de la API |
| JUnit 5, Mockito, Testcontainers y JaCoCo | Pruebas automatizadas y cobertura |
| Docker / Docker Compose | Construcción y ejecución de servicios |

## 2. Ejecución rápida con Docker (recomendada)

### Requisitos

- Git y acceso a los dos repositorios.
- Docker Desktop o Docker Engine con Docker Compose v2, en ejecución y con soporte para contenedores Linux.
- Puertos locales `8080` y `4200` disponibles.

No es necesario instalar Java, Maven, MySQL ni Node.js para ejecutar la solución mediante Docker.

### 2.1. Descargar el proyecto

```bash
git clone -b main https://github.com/jhfranco2/ecommerce-api.git
cd ecommerce-api
```

### 2.2. Configurar las variables de entorno

Crear un archivo `.env` a partir de `.env.example` en la raíz del proyecto.

**Windows (PowerShell):**

```powershell
Copy-Item .env.example .env
```

**Linux/macOS:**

```bash
cp .env.example .env
```

Editar `.env` y asignar valores propios a las siguientes variables:

| Variable | Descripción |
| --- | --- |
| `COMPOSE_MYSQL_ROOT_PASSWORD` | Contraseña de administración de MySQL. |
| `COMPOSE_DB_PASSWORD` | Contraseña del usuario de aplicación `ecommerce_app`. |
| `COMPOSE_JWT_SECRET` | Clave aleatoria en Base64 de al menos 32 bytes antes de codificar. |
| `COMPOSE_ADMIN_EMAIL` | Correo del administrador inicial; por defecto `admin@example.test`. |
| `COMPOSE_ADMIN_PASSWORD` | Contraseña segura del administrador inicial (mínimo 12 caracteres; máximo 72 bytes UTF-8). |
| `COMPOSE_API_PORT` | Puerto local de la API; mantener `8080` para el entorno estándar. |

Para generar la clave JWT en PowerShell:

```powershell
$bytes = New-Object byte[] 32
$rng = [System.Security.Cryptography.RandomNumberGenerator]::Create()
$rng.GetBytes($bytes)
$rng.Dispose()
[Convert]::ToBase64String($bytes)
```

En Linux/macOS, si OpenSSL está disponible:

```bash
openssl rand -base64 32
```

Copiar el resultado en `COMPOSE_JWT_SECRET`. No reutilizar credenciales reales ni publicar el archivo `.env`. La plantilla versionada debe contener únicamente valores de ejemplo o marcadores.

### 2.3. Iniciar MySQL y la API

```bash
docker compose up -d --build
docker compose ps
docker compose logs --tail=100 api
```

El servicio `api` espera a que MySQL supere su comprobación de salud. Flyway crea y valida automáticamente el esquema en el arranque. El administrador inicial se configura a través de las variables de entorno; el correo y contraseña definidos en `.env` se utilizan para iniciar sesión en una instalación nueva.

No se requiere ejecutar manualmente scripts de creación de tablas ni cargar datos de demostración para iniciar la aplicación. Los productos, existencias y promociones se pueden registrar desde el frontend.

### 2.4. Verificar la API

| Recurso | URL local |
| --- | --- |
| Estado de la aplicación | <http://localhost:8080/actuator/health> |
| Swagger UI | <http://localhost:8080/swagger-ui.html> |
| OpenAPI JSON | <http://localhost:8080/v3/api-docs> |
| Base de la API | `http://localhost:8080/api/v1` |

Esperar a que Spring Boot termine de iniciar. El endpoint de salud debe devolver `UP`.

### 2.5. Iniciar el frontend

Desde el directorio padre de ambos proyectos:

```bash
git clone -b main https://github.com/jhfranco2/ecommerce-web.git
cd ecommerce-web
docker compose up -d --build
docker compose ps
```

Abrir <http://localhost:4200> e iniciar sesión con las credenciales administrativas configuradas en el backend. El frontend utiliza la red `ecommerce_ecommerce-network`, creada por este proyecto, y el proxy inverso de Nginx. Por ello, el backend debe iniciarse primero.

## 3. Arquitectura

La solución se organiza por funcionalidades de negocio y sigue una arquitectura limpia basada en puertos y adaptadores. El dominio y los casos de uso se mantienen separados de los detalles HTTP, seguridad y persistencia.

```text
Navegador :4200
       |
Angular / Nginx -- /api/**
       |
Spring Boot :8080
       |
Adaptadores de entrada (REST)
       |
Aplicación (casos de uso / puertos)
       |                       |
Dominio (modelos y reglas)    Adaptadores de salida
                               (persistencia)
                                      |
                                 MySQL :3306
```

Los tres servicios comparten una red Docker. MySQL no publica su puerto al equipo anfitrión. La API se publica en la interfaz local y Angular se sirve mediante Nginx.

## 4. Modelo de datos

Las migraciones se encuentran en `src/main/resources/db/migration`. Flyway controla su aplicación y Hibernate valida el esquema.

| Tabla | Responsabilidad |
| --- | --- |
| `users` | Cuentas, roles y estado. |
| `products` | Catálogo, SKU, precio y estado. |
| `inventory` | Existencias disponibles por producto. |
| `inventory_movements` | Histórico de entradas, ventas y ajustes. |
| `promotion_windows` | Vigencia y porcentajes de descuento. |
| `orders` | Cabecera de compra y descuentos aplicados. |
| `order_items` | Productos, cantidades y precios de venta históricos. |
| `audit_events` | Trazabilidad de operaciones y cambios. |

Un producto nuevo inicia con cero existencias. Las entradas y ajustes registran un movimiento de inventario; las ventas generan movimientos automáticamente al confirmar el pedido. La cabecera de una orden se relaciona con uno o más detalles.

## 5. Funcionalidades y reglas de negocio

- Registro de clientes, autenticación JWT y administración de cuentas. El registro público asigna el rol `CUSTOMER`.
- Gestión de productos con SKU único, búsqueda por nombre/SKU, rango de precios y disponibilidad. Los productos y usuarios se desactivan de forma lógica para conservar el historial.
- Inventario: `RECEIPT` (entrada positiva), `ADJUSTMENT` (variación positiva o negativa distinta de cero) y `SALE` (salida generada por una compra). No se permiten existencias negativas.
- Compra `STANDARD`: el cliente selecciona productos y cantidades. Compra `RANDOM`: el servidor selecciona entre uno y tres productos distintos, activos y con stock, con una unidad de cada uno.
- El precio, las existencias, los descuentos y el comprador se determinan o validan en el servidor. El registro de la orden, sus detalles y la actualización de inventario forman parte de una transacción.
- Las promociones se configuran mediante ventanas de tiempo sin superposición. La fecha de inicio es inclusiva y la de fin exclusiva. Los descuentos aplicados quedan almacenados en la orden para conservar su valor histórico.
- Reportes: productos activos, hasta cinco productos más vendidos por unidades y hasta cinco compradores con mayor número de órdenes. La auditoría registra operaciones y cambios relevantes.

### Descuentos de referencia

| Tipo de compra | Sin promoción vigente | Promoción vigente | Promoción y cliente frecuente |
| --- | ---: | ---: | ---: |
| `STANDARD` | 0% | 10% | 15% |
| `RANDOM` | 0% | 50% | 55% |

Los porcentajes son configurables por promoción. El descuento adicional de frecuencia es de cinco puntos porcentuales en la configuración de referencia. Un cliente se considera frecuente cuando registra al menos tres compras previas (aplica desde la cuarta compra); se cuentan órdenes, no unidades compradas. El umbral se configura en `ecommerce.orders.frequent-customer-threshold`.

Ejemplo: una compra normal de $50.000 COP de un cliente frecuente, con promoción vigente del 10% y adicional del 5%, genera un descuento de $7.500 y un total de $42.500.

La compra registra la operación comercial simulada; no procesa pagos reales ni integra una pasarela de pagos.

## 6. Contrato REST y seguridad

Todas las rutas de negocio utilizan el prefijo `/api/v1`. Las peticiones protegidas requieren `Authorization: Bearer <token>`.

| Método | Recurso (relativo a `/api/v1`) | Acceso |
| --- | --- | --- |
| POST | `/auth/register`, `/auth/login` | Público |
| GET | `/users/me` | Autenticado |
| GET | `/users`, `/users/{userId}` | ADMIN |
| PATCH, DELETE | `/users/{userId}` | ADMIN |
| GET | `/products`, `/products/{productId}` | Autenticado |
| POST | `/products` | ADMIN |
| PATCH, DELETE | `/products/{productId}` | ADMIN |
| GET | `/products/{productId}/inventory` | ADMIN |
| GET, POST | `/products/{productId}/inventory/movements` | ADMIN |
| GET, POST | `/promotion-windows` | ADMIN |
| GET, PUT | `/promotion-windows/{promotionWindowId}` | ADMIN |
| GET, POST | `/orders` | Autenticado |
| GET | `/orders/{orderId}` | Propietario o ADMIN |
| GET | `/reports/active-products` | ADMIN |
| GET | `/reports/top-selling-products` | ADMIN |
| GET | `/reports/frequent-customers` | ADMIN |
| GET | `/audit-events` | ADMIN |

Los clientes consultan únicamente sus propias órdenes; el administrador puede consultar todas. Una petición sin autenticación devuelve `401` y una operación prohibida para el rol autenticado devuelve `403`. Las consultas paginadas utilizan `page` (base cero) y `size` (por defecto 20, máximo 100).

Para probar mediante Swagger UI, ejecutar `POST /auth/login` con las credenciales configuradas y utilizar el `accessToken` en el esquema de autorización Bearer. Las contraseñas y los tokens no deben compartirse en evidencias, logs ni documentación.

Ejemplo de cuerpo de compra normal:

```json
{
  "orderType": "STANDARD",
  "items": [ { "productId": 1, "quantity": 1 } ]
}
```

Ejemplo de compra aleatoria:

```json
{
  "orderType": "RANDOM"
}
```

## 7. Pruebas automatizadas

Para ejecutar las pruebas fuera del contenedor de aplicación se requiere JDK 17 y Docker activo para las pruebas con Testcontainers. Maven Wrapper descarga la versión de Maven necesaria.

**Windows:**

```powershell
.\mvnw.cmd clean verify
```

**Linux/macOS:**

```bash
./mvnw clean verify
```

`verify` ejecuta las pruebas unitarias y de integración, y genera el informe de cobertura. Los resultados se encuentran en `target/surefire-reports/`, `target/failsafe-reports/` y `target/site/jacoco/index.html`.

La construcción Docker empaqueta la aplicación con `-DskipTests`; no sustituye la ejecución de `verify`.

## 8. Operación y solución de problemas

```bash
docker compose ps
docker compose logs --tail=100 api
docker compose logs --tail=100 db
docker compose up -d --build api
```

Si se reconstruye o recrea la API, reiniciar el servicio web desde el repositorio frontend cuando sea necesario para que Nginx vuelva a resolver la dirección del backend.

Para detener la solución, ejecutar primero `docker compose down` en el frontend y después en el backend. Los datos se conservan en el volumen `mysql-data`. **No utilizar `docker compose down -v` salvo que se desee eliminar deliberadamente la base de datos.**

Las contraseñas de MySQL se establecen al inicializar un volumen nuevo. Modificar `.env` posteriormente no cambia automáticamente las credenciales guardadas en MySQL; mantener los valores originales o realizar una rotación controlada.

## 9. Alcance de la entrega

La configuración está orientada a evaluación y ejecución local. Una instalación pública requeriría configuración adicional de TLS, gestión de secretos, monitoreo y endurecimiento de infraestructura.
