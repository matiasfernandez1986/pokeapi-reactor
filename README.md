# Gestión de Pokémon por entrenador

API reactiva para administrar ejemplares individuales de Pokémon, separando el Equipo Activo del Baúl de cada entrenador. El proyecto refactoriza el cliente heredado `pokeapi-reactor` con un dominio propio para capturas, genética, origen y almacenamiento, y conserva aislada la integración con PokéAPI.

La implementación cubre la consigna obligatoria: captura, consultas, detalle y traslado entre ubicaciones. La evolución figura como bonus pendiente y no está expuesta todavía.

## Alcance funcional

- Capturar ejemplares con IVs, EVs, naturaleza, habilidad, género, shiny, movimientos, objeto y metadata de origen.
- Asignar cada ejemplar al primer slot disponible del Equipo Activo (máximo 6) o del Baúl (máximo 30).
- Consultar el equipo, el baúl y el detalle de un ejemplar.
- Trasladar ejemplares en ambos sentidos respetando capacidad, slots y aislamiento por entrenador.
- Enriquecer el equipo con nombre, tipos, stats base y sprite de especie.
- Validar recursos de captura contra PokéAPI y conservar localmente los datos mínimos traducidos que necesita el dominio.

## Fuera de alcance y límites conocidos

Esta entrega cubre las operaciones obligatorias de captura, consulta, detalle y traslado. Los puntos siguientes no forman parte de ese alcance o son límites deliberados de la implementación actual:

- **Autenticación y autorización:** `{trainerId}` selecciona la colección, pero la API no autentica al solicitante ni comprueba que tenga permiso sobre ese entrenador. Los UUID precargados de Ash y Misty son datos de desarrollo. Una puesta en producción con usuarios requiere autenticar y derivar el propietario desde una identidad verificada (por ejemplo, OIDC/JWT), no confiar en el UUID de la ruta.
- **Evolución:** el endpoint y las reglas de evolución no están implementados. Es el bonus opcional descrito en `PLAN.md`.
- **Administración de entrenadores y cuentas:** no hay endpoints para registrar, modificar o eliminar entrenadores ni para vincularlos con cuentas autenticadas.
- **Refresco de datos de PokéAPI:** no hay TTL, invalidación ni actualización periódica. Los catálogos locales se consultan primero y pueden quedar obsoletos indefinidamente; tampoco se persiste una copia completa de PokéAPI, solo los campos que usa la aplicación.
- **Progresión y estadísticas calculadas:** se conserva el nivel inicial de captura y las stats base recibidas para la especie. No se modela subir de nivel ni se calculan stats finales del ejemplar.
- **Alta disponibilidad del modo In-Memory:** la memoria pierde los datos al reiniciar y no comparte estado entre instancias. Para conservar datos se debe usar PostgreSQL.
- **Concurrencia de escrituras en PostgreSQL:** la unidad de trabajo serializa las operaciones de almacenamiento mediante un lock global. Esto protege los slots y transacciones, pero limita el paralelismo de escrituras entre entrenadores.
- **Operación productiva:** Docker Compose es un entorno reproducible de ejecución y demostración, no una receta completa de producción. No se incluyen gestión de secretos, autenticación, monitoreo, alertas ni escalado operativo.
- **Publicación de la entrega:** el repositorio remoto está configurado, pero la publicación/acuerdo del enlace público sigue pendiente; el estado se registra en `PLAN.md`.

Estos límites no impiden probar el flujo funcional documentado. La autenticación, el refresco de catálogos y la operación productiva sí deben resolverse antes de ofrecer el servicio a usuarios reales.

## Arquitectura

El código de negocio vive bajo `com.betwarrior.pokemon` y sigue una separación hexagonal. Los casos de uso dependen de puertos del dominio; los adaptadores HTTP, PokéAPI y persistencia quedan fuera del modelo central.

```mermaid
flowchart LR
    Client[Cliente HTTP] --> App[app: WebFlux, DTOs, errores, configuración]
    App --> UseCases[domain.usecase: orquestación reactiva]
    UseCases --> Domain[domain.model y domain.service]
    Domain -. puertos Mono / Flux .-> Adapters[infrastructure: adaptadores]
    Adapters --> Memory[Repositorios In-Memory]
    Adapters --> Postgres[PostgreSQL por R2DBC]
    Adapters --> PokeAPI[Adaptador de PokéAPI]
    PokeAPI --> Legacy[skaro.pokeapi]
```

- `domain.model`: entidades, value objects, invariantes y errores de dominio en Java 11, sin dependencias de Spring ni de `skaro.pokeapi`.
- `domain.service`: puertos reactivos para repositorios, almacenamiento y datos de especie, además de servicios de dominio compartidos.
- `domain.usecase`: captura, consultas de equipo/baúl/detalle y traslado; compone `Mono`/`Flux` sin bloquear.
- `infrastructure`: adaptadores de persistencia y traducción de recursos externos a modelos propios.
- `app`: controladores WebFlux, contratos HTTP, manejo centralizado de errores y selección de implementaciones.
- `skaro.pokeapi`: cliente heredado conservado sin cambios; sus DTOs y excepciones no se filtran al dominio.

## Decisiones y trade-offs

### Persistencia intercambiable

Los casos de uso dependen de puertos, no de una base específica. `app.persistence.mode=memory` selecciona repositorios concurrentes en memoria y es el modo predeterminado, útil para desarrollo rápido. `app.persistence.mode=postgres` selecciona adaptadores no bloqueantes R2DBC; el esquema se inicializa desde `src/main/resources/schema.sql`.

La memoria pierde los datos al reiniciar y no es apropiada para varias instancias. PostgreSQL conserva los datos y aplica restricciones de propietario, ubicación y slot. Ambos adaptadores deben respetar las mismas reglas de dominio.

### Catálogos externos local-first

El adaptador de PokéAPI convierte las respuestas a modelos propios y persiste únicamente los campos requeridos: especies y sus relaciones de habilidades/movimientos, metadata mínima de ítems y áreas. Ante un hit se sirve el catálogo local; ante un miss se consulta al proveedor, se guarda y luego se responde.

Esta política reduce llamadas y dependencia de PokéAPI en lecturas repetidas. Los hits no se refrescan automáticamente, por lo que un dato local puede quedar obsoleto indefinidamente. No hay TTL, invalidación ni garantía de convergencia eventual. Una evolución futura puede incorporar refresh explícito o periódico y definir cuánto dato obsoleto se acepta y cómo se responde ante fallos remotos.

### Errores y degradación

Los errores de entrada y reglas de dominio se traducen en respuestas HTTP; los errores externos se aíslan del modelo de dominio. El detalle de un ejemplar prioriza sus datos persistidos y permite devolver la información individual aunque no se pueda enriquecer la especie. El listado del equipo necesita el enriquecimiento para construir su vista compuesta, por lo que un fallo de ese enriquecimiento falla la consulta completa.

### Propietario de la colección

`trainerId` delimita la colección consultada, pero actualmente no representa una identidad autenticada. La API no implementa autenticación ni autorización. Para producción, se debería validar una identidad (por ejemplo, OIDC/JWT) y derivar el entrenador desde el principal verificado, en vez de confiar en el UUID recibido en la ruta.

### Alternativas consideradas

- Una única persistencia simplificaría el cableado, pero eliminaría la opción rápida en memoria y la comparación de adaptadores bajo los mismos puertos.
- Replicar las respuestas completas de PokéAPI acoplaría el almacenamiento al proveedor y guardaría información que el negocio no utiliza.
- Refrescar catálogos en cada lectura mejoraría frescura, pero aumentaría latencia y haría depender cada consulta del proveedor externo.
- Mantener los datos del ejemplar como fuente de verdad permite consultar su genética y origen aun cuando PokéAPI no esté disponible.

## Requisitos

- Java 11; el proyecto fija `11.0.33.1.1-amzn` en `.sdkmanrc` para SDKMAN.
- Docker y Docker Compose para ejecutar PostgreSQL y la aplicación en contenedores.
- Acceso a Internet para las consultas de recursos que todavía no estén en el catálogo local.

## Ejecución

### Desarrollo local, persistencia en memoria

```bash
sdk env install
sdk env
./mvnw spring-boot:run
```

La API queda disponible en `http://localhost:8080`. Si no se usa SDKMAN, ejecutar Maven Wrapper con una JVM Java 11 instalada.

### Aplicación y PostgreSQL con Docker Compose

```bash
docker compose up --build
```

La aplicación escucha en el puerto `8080`; PostgreSQL escucha en el `5432` del host. Compose espera el healthcheck de PostgreSQL antes de iniciar la aplicación. Para detener los contenedores:

```bash
docker compose down
```

Los valores de credenciales del Compose son de desarrollo. Cambiarlos antes de cualquier despliegue compartido.

### Selección por configuración

La propiedad `app.persistence.mode` admite `memory` (predeterminado) y `postgres`. Con PostgreSQL también se configuran `spring.r2dbc.url`, `spring.r2dbc.username` y `spring.r2dbc.password`; el Compose del repositorio ya provee esas variables.

## API HTTP

Todos los recursos se encuentran bajo `/api/v1/trainers/{trainerId}/pokemons`. `trainerId` es un UUID de los entrenadores registrados por la aplicación. En la configuración inicial están disponibles Ash (`11111111-1111-4111-8111-111111111111`) y Misty (`22222222-2222-4222-8222-222222222222`).

| Método | Ruta | Descripción |
|---|---|---|
| `POST` | `/api/v1/trainers/{trainerId}/pokemons` | Captura un ejemplar y lo asigna a la ubicación con espacio. |
| `GET` | `/api/v1/trainers/{trainerId}/pokemons/team` | Lista el equipo ordenado por slot con datos individuales y de especie. |
| `GET` | `/api/v1/trainers/{trainerId}/pokemons/box` | Lista el baúl ordenado por slot. |
| `GET` | `/api/v1/trainers/{trainerId}/pokemons/{id}` | Devuelve el detalle por UUID de ejemplar. |
| `PATCH` | `/api/v1/trainers/{trainerId}/pokemons/{id}/location` | Traslada a `ACTIVE_TEAM` o `BOX`. |

Los campos numéricos de especie, habilidad, Poké Ball, ubicación, movimiento e ítem son IDs de PokéAPI. `individualValues` y `effortValues` deben contener las seis claves `HP`, `ATTACK`, `DEFENSE`, `SPECIAL_ATTACK`, `SPECIAL_DEFENSE` y `SPEED`. Los límites de IV/EV, los cuatro movimientos, la capacidad de cada ubicación y la validez de los recursos se verifican en dominio/adaptadores.

### Capturar

```bash
curl -X POST http://localhost:8080/api/v1/trainers/11111111-1111-4111-8111-111111111111/pokemons \
  -H 'Content-Type: application/json' \
  -d '{
    "speciesId": 25,
    "abilityId": 9,
    "individualValues": {"HP": 31, "ATTACK": 20, "DEFENSE": 18, "SPECIAL_ATTACK": 25, "SPECIAL_DEFENSE": 22, "SPEED": 31},
    "effortValues": {"HP": 0, "ATTACK": 252, "DEFENSE": 0, "SPECIAL_ATTACK": 0, "SPECIAL_DEFENSE": 4, "SPEED": 252},
    "nature": "JOLLY",
    "gender": "MALE",
    "shiny": false,
    "originalTrainerId": "11111111-1111-4111-8111-111111111111",
    "pokeballId": 4,
    "initialLevel": 5,
    "originLocationId": 1,
    "moveIds": [84, 98],
    "equippedItemId": null
  }'
```

La respuesta contiene `id`, `ownerTrainerId`, `speciesId`, `location` y `slot`. Los campos de origen y los recursos deben existir para que la captura sea válida.

En las respuestas de detalle y equipo, `capturedOn` se serializa actualmente como arreglo `[año, mes, día]`.

### Consultar y trasladar

```bash
curl http://localhost:8080/api/v1/trainers/11111111-1111-4111-8111-111111111111/pokemons/team
curl http://localhost:8080/api/v1/trainers/11111111-1111-4111-8111-111111111111/pokemons/box
curl http://localhost:8080/api/v1/trainers/11111111-1111-4111-8111-111111111111/pokemons/{pokemonId}

curl -X PATCH http://localhost:8080/api/v1/trainers/11111111-1111-4111-8111-111111111111/pokemons/{pokemonId}/location \
  -H 'Content-Type: application/json' \
  -d '{"location":"BOX"}'
```

El traslado asigna el primer slot libre de la ubicación de destino, no reordena los demás y falla si se alcanza su capacidad.

### Cotejo HTTP ordenado contra PostgreSQL

El smoke test ejercita la API conectada a PostgreSQL mediante un proyecto Compose aislado. Publica puertos separados y no declara volúmenes, así que los datos de este recorrido no se mezclan con la instancia normal del proyecto.

```bash
APP_HOST_PORT=18080 POSTGRES_HOST_PORT=15432 docker compose -p pokeapi-http-smoke up --build -d
BASE_URL=http://localhost:18080 bash docs/http-smoke-test.sh
```

Al terminar, se pueden eliminar explícitamente esos contenedores y la red con:

```bash
APP_HOST_PORT=18080 POSTGRES_HOST_PORT=15432 docker compose -p pokeapi-http-smoke down
```

La secuencia espera la API y comprueba listas vacías y aislamiento entre Ash y Misty, payload inválido, captura y asignación automática (seis al equipo y la siguiente al baúl), vistas de equipo/baúl, detalle, UUID malformados, ejemplar inexistente, traslado con equipo lleno, traslado en ambos sentidos, slot liberado, ubicación repetida y captura con ambas ubicaciones llenas. Usa IDs reales de PokéAPI para la captura y necesita conectividad durante el primer miss del catálogo. Requiere Docker Compose, `curl` y Python 3; falla al primer status o cuerpo inesperado. Es un cotejo HTTP contra R2DBC/PostgreSQL, no reemplaza las pruebas unitarias ni la suite de persistencia.

### Respuestas de error

- `400 Bad Request`: JSON/UUID inválido o regla de dominio incumplida (por ejemplo, recurso no válido o destino sin capacidad).
- `404 Not Found`: el ejemplar no existe en la colección del entrenador indicado.
- `502 Bad Gateway`: falla externa no degradable, por ejemplo, un error de proveedor.

El cuerpo de error tiene la forma `{"error":"..."}`. Los mensajes de entrada inválida y de error externo son deliberadamente genéricos.

## Mantenimiento

- Para agregar una operación, definir primero su regla e invariantes en `domain.model`/`domain.service`, luego su caso de uso, puerto/adaptadores y al final el contrato HTTP.
- Mantener `skaro.pokeapi` aislado: traducir recursos y errores en `infrastructure`; no importar sus tipos en `domain` o `app`.
- Mantener la misma semántica entre memoria y PostgreSQL. Si cambia el modelo persistido, actualizar adaptadores, `schema.sql` y la migración compatible con datos existentes.
- Escribir pruebas de dominio y colaboración con `StepVerifier`, pruebas de ambos adaptadores (incluido PostgreSQL/Testcontainers) y de HTTP con `WebTestClient` para cada cambio vertical.
- El criterio acordado para cerrar slices es al menos 90% de cobertura en las clases alcanzadas, además de la suite completa en Java 11.
- Consultar [PLAN.md](PLAN.md) para alcance/DoD y [BITACORA.md](BITACORA.md) para decisiones y evidencia de validación por iteración.

## Tecnologías

Java 11, Spring Boot/WebFlux, Project Reactor, R2DBC, PostgreSQL, Maven Wrapper, JUnit 5, Mockito, StepVerifier, WebTestClient y Testcontainers.

## Estado y entrega

La evolución directa simple o ramificada es un bonus pendiente. El código fuente se entrega mediante un repositorio público de GitHub; este README documenta el estado implementado para que el enlace pueda acompañar la entrega.
