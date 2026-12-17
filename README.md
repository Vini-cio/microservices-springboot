# Tienda con microservicios · Spring Boot y Spring Cloud

[![CI](https://github.com/Vini-cio/microservices-springboot/actions/workflows/ci.yml/badge.svg)](https://github.com/Vini-cio/microservices-springboot/actions/workflows/ci.yml)

Tienda de ejemplo dividida en microservicios: un catálogo de productos con control de stock y un servicio de pedidos que reserva ese stock. Ambos se descubren a través de Eureka y se publican detrás de un único gateway.

Muestra los problemas típicos de un sistema distribuido y cómo resolverlos:

- **Descubrimiento de servicios:** nadie conoce la IP de nadie. Cada servicio se registra en Eureka y los demás lo encuentran por su nombre (`http://catalogo-service`).
- **Balanceo de carga:** el catálogo corre con dos instancias y tanto el gateway como el servicio de pedidos reparten las peticiones entre ellas. La cabecera `X-Atendido-Por` muestra qué instancia respondió.
- **Tolerancia a fallos:** si el catálogo cae, un circuit breaker (Resilience4j) corta las llamadas y los pedidos responden `503` al instante en lugar de quedarse esperando. Cuando el catálogo vuelve, el circuito se cierra solo.
- **Consistencia sin transacciones distribuidas:** reservar stock es una llamada a otro servicio, así que no se puede deshacer con un rollback. Si un pedido falla a mitad (por ejemplo, el segundo producto no tiene stock), se devuelve al catálogo lo que ya se había reservado. Es un patrón *saga* sencillo con compensación.
- **Concurrencia:** el stock se descuenta con un `UPDATE ... WHERE stock >= cantidad` atómico, así que dos pedidos simultáneos nunca lo dejan en negativo.
- **Errores claros:** todas las respuestas de error siguen el estándar *Problem Details* (RFC 9457), con el detalle de cada campo cuando la validación falla.

## Arquitectura

```mermaid
flowchart LR
    cliente([Cliente]) -->|:8080| gateway[Gateway]
    gateway -->|/productos| catalogo1[Catálogo #1]
    gateway -->|/productos| catalogo2[Catálogo #2]
    gateway -->|/pedidos| pedidos[Pedidos]
    pedidos -->|reservar / liberar stock<br/>circuit breaker| catalogo1
    pedidos -.-> catalogo2
    catalogo1 & catalogo2 --> dbc[(catalogo)]
    pedidos --> dbp[(pedidos)]
    gateway & catalogo1 & catalogo2 & pedidos -. se registran .-> eureka[Eureka<br/>:8761]
```

| Módulo | Puerto | Qué hace |
| --- | --- | --- |
| `discovery-server` | 8761 | Registro Eureka: cada servicio se anuncia aquí. |
| `gateway` | 8080 | Spring Cloud Gateway: única puerta de entrada y balanceo entre instancias. |
| `catalogo-service` | 8081 | Productos, precios y stock (Spring Data JPA). |
| `pedidos-service` | 8082 | Pedidos: reserva stock en el catálogo y guarda precio y nombre de cada línea. |

Cada servicio es dueño de su base de datos: el de pedidos nunca lee la del catálogo, le pregunta por HTTP.

## En funcionamiento

Capturas del sistema funcionando: los comandos y las respuestas son reales.

**Servicios registrados en Eureka**, con dos instancias del catálogo:

![Panel de Eureka con los servicios registrados](docs/eureka.png)

**Reparto de carga:** el gateway alterna las peticiones entre las dos instancias.

![Peticiones atendidas alternativamente por las instancias 8081 y 8083](docs/balanceo.png)

**Pedidos:** un pedido correcto, otro rechazado porque la webcam no tiene stock, y el teclado de ese segundo pedido devuelto al catálogo (el stock queda en 23 = 25 − 2 del primer pedido).

![Pedido creado, pedido rechazado con 409 y stock restaurado](docs/pedidos.png)

**Circuit breaker:** con el catálogo caído, los pedidos responden `503` en milisegundos. Tras cuatro fallos el circuito se abre y deja de intentar la llamada. Cuando el catálogo vuelve, el circuito pasa por `HALF_OPEN` (llamadas de prueba) y se cierra.

![El circuito se abre con el catálogo caído y se cierra al recuperarse](docs/circuito.png)

## Arrancarlo

### Con Docker (recomendado)

```bash
docker compose up --build
```

Levanta PostgreSQL, Eureka, el gateway, el servicio de pedidos y **dos** instancias del catálogo que comparten base de datos. La API queda en <http://localhost:8080> y el panel de Eureka en <http://localhost:8761>. La primera vez tarda unos minutos en compilar; los servicios tardan además unos 30 s en registrarse en Eureka.

### Sin Docker

Requiere Java 21. Cada servicio usa una base H2 en memoria, así que no hace falta instalar nada más:

```bash
./mvnw package -DskipTests
java -jar discovery-server/target/discovery-server.jar
java -jar catalogo-service/target/catalogo-service.jar
java -jar pedidos-service/target/pedidos-service.jar
java -jar gateway/target/gateway.jar
```

(Cada `java -jar` en una terminal distinta, empezando por Eureka.) Con H2 cada instancia tiene su propia base, así que para probar dos instancias del catálogo con los mismos datos usa Docker.

## Probarlo

El catálogo arranca con cinco productos de ejemplo. El archivo [`peticiones.http`](peticiones.http) tiene todas las peticiones listas para lanzarlas desde VS Code (extensión REST Client) o IntelliJ.

```bash
# Catálogo
curl localhost:8080/productos

# Pedido de 2 teclados y 1 ratón
curl -X POST localhost:8080/pedidos -H 'Content-Type: application/json' \
  -d '{"lineas": [{"productoId": 1, "cantidad": 2}, {"productoId": 2, "cantidad": 1}]}'
```

Si un producto no tiene stock suficiente, el pedido se rechaza con `409` y el stock de las demás líneas se devuelve (ver la captura de pedidos más arriba).

Para ver el circuit breaker en acción, para el catálogo (`docker compose stop catalogo`) y lanza varios pedidos: responden `503 Catálogo no disponible` y, tras cuatro fallos, el circuito se abre y ni siquiera se intenta la llamada. Al volver a arrancarlo (`docker compose start catalogo`), los pedidos vuelven a funcionar en unos segundos.

### API

| Método | Ruta | Descripción |
| --- | --- | --- |
| `GET` | `/productos?nombre=` | Lista los productos (filtro opcional por nombre). |
| `GET` | `/productos/{id}` | Un producto. |
| `POST` | `/productos` | Crea un producto (`201` con cabecera `Location`). |
| `PUT` | `/productos/{id}` | Modifica un producto. |
| `DELETE` | `/productos/{id}` | Elimina un producto. |
| `POST` | `/productos/{id}/reservas` | Reserva stock (`409` si no alcanza). La usa el servicio de pedidos. |
| `POST` | `/productos/{id}/liberaciones` | Devuelve stock reservado. |
| `POST` | `/pedidos` | Crea un pedido. |
| `GET` | `/pedidos` | Lista los pedidos, del más reciente al más antiguo. |
| `GET` | `/pedidos/{id}` | Un pedido con sus líneas. |

## Tests

```bash
./mvnw verify
```

- **Catálogo:** la API completa con MockMvc, incluidas la validación, los nombres duplicados y las reservas sin stock.
- **Pedidos:** el cálculo de totales y la compensación con el catálogo simulado; y el cliente HTTP real con el circuit breaker real frente a un catálogo simulado (traducción de errores, apertura del circuito tras varios fallos y que los errores de negocio no lo abran).
- **CI:** en cada push, GitHub Actions compila y pasa los tests, y después levanta todo con Docker Compose y ejecuta [`scripts/prueba-humo.sh`](scripts/prueba-humo.sh), una prueba de extremo a extremo a través del gateway.

## Tecnologías

Java 21 · Spring Boot 4.2 · Spring Cloud 2026.0 (Gateway, Netflix Eureka, LoadBalancer, CircuitBreaker con Resilience4j) · Spring Data JPA · PostgreSQL · H2 · JUnit 5 · Mockito · Docker Compose · GitHub Actions

## Licencia

[MIT](LICENSE)
