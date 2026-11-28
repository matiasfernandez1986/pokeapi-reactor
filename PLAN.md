# PLAN.md — Hoja de Ruta y Plan de Ejecución por Vertical Slices

## 1. Objetivo del Plan
Construir el sistema de gestión de Pokémon de forma incremental mediante **vertical slices**, asegurando en cada entrega una arquitectura hexagonal/DDD estricta, flujo 100% reactivo (Project Reactor) y cobertura de pruebas completa en todas las capas involucradas.

---

## 2. Definition of Done (DoD) por Slice Funcional
A partir del **Slice 1**, ningún slice se considera terminado hasta cumplir con todos estos entregables:

1. **Dominio (`domain.model` y `domain.service`):**
    - Reglas de negocio, invariantes y excepciones de dominio en Java 11 puro.
    - Puertos de salida (interfaces de persistencia, generación de IDs y clientes externos) expresados exclusivamente con tipos de `domain.model` y `Mono`/`Flux`.
2. **Caso de Uso (`domain.usecase`):**
    - Orquestación reactiva sin bloqueo (prohibido `.block()`).
    - Validación de reglas de negocio y composición explícita de errores/vacíos.
3. **Persistencia Dual (`infrastructure`):**
    - **Adaptador In-Memory:** Implementación reactiva *thread-safe* (ej. `ConcurrentHashMap` / estructuras atómicas), seleccionable mediante perfil/propiedad de Spring (ej. `app.persistence.mode=memory` o perfil `memory`).
    - **Adaptador PostgreSQL:** Implementación reactiva no bloqueante (Spring Data R2DBC / `DatabaseClient`), seleccionable mediante perfil/propiedad (ej. `app.persistence.mode=postgres` o perfil `postgres`), con esquema SQL versionado/inicializado automáticamente.
4. **Infraestructura Contenedorizada (desde Slice 1):**
    - `Dockerfile` multi-stage para empaquetar y ejecutar la aplicación en Java 11.
    - `docker-compose.yml` levantando la aplicación junto con el servicio **PostgreSQL**, healthchecks y variables de entorno configuradas.
5. **Exposición HTTP (`app`):**
    - Recurso REST WebFlux (`@RestController`) con DTOs de entrada/salida, mappers y manejo centralizado de errores (`@RestControllerAdvice` mapeando excepciones de dominio a códigos HTTP semánticos).
6. **Pruebas Automatizadas (`Given / When / Then`):**
    - Tests unitarios y de colaboración para `domain.service` y `domain.usecase` (`Mockito` + `StepVerifier`).
    - Tests de contrato/comportamiento para adaptadores de persistencia (In-Memory y PostgreSQL) y adaptador de `skaro.pokeapi`.
    - Tests del recurso HTTP con `WebTestClient` verificando casos nominales, bordes y errores HTTP.

---

## 3. Fases y Slices de Implementación

### Bloque 0 — Dominio Base y Reglas Puras *(Completado)*
- **Alcance:**
    - Modelos inmutables y subpaquetes en `domain.model` (`stats`, `genetics`, `capture`, `moves`, `storage`, `exception`, identidad).
    - `PokemonDomainService` para ensamblado y validaciones determinísticas con `PokemonId` inyectado y constantes explícitas (sin *magic numbers*).
    - Tests `Given / When / Then` de dominio en verde.

---

### Slice 1 — Captura / Creación de Ejemplar + Base de Persistencia Dual y Docker
- **Estado de implementación:** Endpoint y pruebas `WebTestClient` agregadas; PostgreSQL persiste todas las propiedades del agregado y existe prueba de sus bindings. Falta validar Docker/R2DBC integrado y cerrar cobertura >= 90% antes de marcar el slice como terminado.
- **Objetivo funcional:** Registrar un nuevo Pokémon capturado/creado validando su especie contra PokéAPI y asignándolo automáticamente al **Equipo Activo** (si hay lugar, máx. 6) o al **Baúl** (si el equipo está lleno, máx. 30; error de dominio si ambos están llenos).
- **Entregables:**
    - **Puertos (`domain.service`):**
        - `PokemonSpeciesPort` (consulta de datos estáticos de especie).
        - `PokemonRepository` (guardar ejemplar, contar/listar por ubicación `StorageLocation`).
        - `PokemonIdGenerator` (generación desacoplada de `PokemonId`).
    - **Caso de uso (`domain.usecase`):** `CapturePokemonUseCase` (revisando e integrando/reemplazando la clase previa según corresponda).
    - **Adaptadores (`infrastructure`):**
        - Adaptador reactivo sobre `skaro.pokeapi` implementando `PokemonSpeciesPort` (sin tocar clases de `skaro.pokeapi`).
        - Implementación `InMemoryPokemonRepository` (*thread-safe*).
        - Implementación `PostgresPokemonRepository` (R2DBC) + script `schema.sql` y configuración habilitada en `pom.xml`.
        - `UuidPokemonIdGenerator`.
    - **Contenedores:** `Dockerfile` y `docker-compose.yml` (`app` + `postgres`).
    - **HTTP (`app`):** `POST /api/v1/pokemons` + DTOs + `@RestControllerAdvice`.
    - **Tests:** `CapturePokemonUseCaseTest`, tests de adaptadores (`PokeApiSpeciesAdapterTest`, repositorios In-Memory/Postgres) y `PokemonCaptureControllerTest` (`WebTestClient`).

---

### Slice 2 — Consulta de Equipo Activo y Baúl
- **Estado de implementación:** Completado y verificado. Suite completa en verde (76 tests) y cobertura >=90% en clases alcanzadas.
- **Objetivo funcional:**
    - Consultar el listado del **Baúl**.
    - Consultar el listado del **Equipo Activo** enriquecido con atributos estáticos de la especie desde PokéAPI (tipos, sprites/nombre oficial/stats base según contrato).
- **Entregables:**
    - **Puertos y Caso de Uso:** Consultas reactivas (`Flux`) en `PokemonRepository` + `GetTeamUseCase` y `GetBoxUseCase` (componiendo ejemplares persistidos con `PokemonSpeciesPort` para el equipo).
    - **Persistencia Dual:** Soporte de consultas ordenadas/filtradas por `StorageLocation` tanto en In-Memory como en PostgreSQL.
    - **HTTP (`app`):** `GET /api/v1/pokemons/team` y `GET /api/v1/pokemons/box`.
    - **Tests:** Casos de uso (incluyendo equipo vacío, equipo completo y fallo/ausencia en PokéAPI), persistencia y endpoints con `WebTestClient`.

---

### Iteración intermedia — Catálogo local de datos externos de especie *(completada)*
- **Motivo:** El equipo y el detalle no deben depender de PokéAPI en cada lectura. Los datos externos que la aplicación consulta y necesita conservar pasan a tener una copia local en nuestra base.
- **Objetivo:** Cuando el adaptador consulte datos de especie en PokéAPI, traducirlos a nuestros modelos y persistirlos en un catálogo local. El comportamiento queda detrás del puerto/adaptador para que los casos de uso no coordinen manualmente la llamada externa y el guardado.
- **Diseño implementado:** Decorador persistente de `PokemonSpeciesPort`, respaldado por `PokemonSpeciesRepository` con implementaciones In-Memory y PostgreSQL. En una consulta, usa el catálogo local si existe; ante un miss, consulta PokéAPI, guarda la respuesta traducida y la devuelve. PostgreSQL actualiza por ID externo con `ON CONFLICT`. No se persisten DTOs de `skaro.pokeapi`; se guardan solo ID externo, nombre, tipos, stats base y sprite.
- **Trade-off de frescura y consistencia:** El catálogo local es la fuente de lectura una vez cargado. Un hit no consulta ni compara con PokéAPI; por tanto, los cambios remotos no se reflejan hasta una actualización explícita. El miss espera a que la traducción se guarde localmente antes de responder. La iteración no incorpora TTL, refresh periódico ni invalidación; por eso no existe garantía de convergencia eventual con PokéAPI y una copia puede quedar obsoleta indefinidamente. Se priorizan disponibilidad de lectura y menor latencia frente a frescura inmediata y dependencia externa en cada consulta.
- **Alcance de esta iteración:**
    - Guardar el catálogo de especie usado durante la captura y en las consultas del equipo.
    - Adaptar `GetTeamUseCase` para leer los datos de especie a través del puerto respaldado por persistencia, sin llamada remota en cada lectura cuando hay copia local.
    - [x] Añadir esquema y repositorios In-Memory/PostgreSQL para el catálogo y conectarlos por configuración.
    - [x] Guardar los datos de especie obtenidos al capturar un ejemplar y reutilizarlos en consultas posteriores.
    - [x] Cubrir hit, miss, upsert y fallo del proveedor con tests; sumar pruebas útiles de lectura/rehidratación de PostgreSQL para Pokémon y trainers, conteo y comportamientos por defecto del puerto.
    - [x] Ejecutar integración PostgreSQL real y suite completa en entorno con Docker y sockets habilitados: integración 7 tests, suite completa 98 tests, 0 fallos/errores; JaCoCo 98.56% de instrucciones, sin clases bajo 90%.
- **Fuera de alcance por ahora:** Una caché genérica para cualquier API/recurso externo, política automática de expiración/refresh y replicación de todo el documento de PokéAPI. La validación actual de habilidades, movimientos, objetos y ubicaciones durante la captura sigue consultando PokéAPI; esos catálogos quedan para iteraciones posteriores.
- **Alternativas para una iteración futura:** Refresh explícito bajo demanda, TTL con actualización al vencer, o actualización periódica en segundo plano. Cada opción requiere definir qué ocurre si PokéAPI falla durante el refresh y si se sirve la copia anterior.
- **Consecuencia:** El criterio del Slice 2 cambió: `GetTeamUseCase` continúa usando el puerto de especies, ahora cableado al decorador que resuelve desde catálogo local y carga/guarda ante miss.

---

### Iteración — Catálogos locales de recursos de captura *(completada antes del Slice 3)*
- **Motivo:** La captura todavía valida habilidades, movimientos, Poké Balls, objetos y ubicaciones consultando PokéAPI. Queremos que los recursos externos que la aplicación necesita para validar una captura también queden en nuestra persistencia y puedan reutilizarse.
- **Objetivo:** Completar la persistencia local de los datos externos usados por `validateResources`, manteniendo la mecánica detrás de puertos/adaptadores para que los casos de uso no conozcan el proveedor ni el guardado.
- **Alcance propuesto:**
    - [x] Persistir los IDs de habilidades y movimientos válidos para cada especie, obtenidos de la respuesta de Pokémon de PokéAPI.
    - [x] Persistir la metadata mínima de ítems que usa la captura: ID, nombre y categoría, suficiente para distinguir una Poké Ball de otros objetos.
    - [x] Persistir la metadata mínima de área de ubicación usada por el ejemplar: ID y nombre.
    - [x] Implementar repositorios In-Memory/PostgreSQL, esquema, carga ante miss y lecturas locales; mantener escrituras idempotentes/upsert.
    - [x] Cambiar `validateResources` para validar con esos modelos propios y el catálogo local, con consulta remota y persistencia transparente ante miss.
    - [x] Agregar tests de adaptador externo, ambos repositorios, comportamiento de hit/miss y PostgreSQL con Testcontainers.
    - [x] Validación final: suite completa (107 tests, 0 fallos/errores), integración PostgreSQL (8 tests, 0 fallos) y cobertura JaCoCo de 98.10% en el paquete, sin clases bajo 90%.
- **Diseño:** Persistir únicamente los datos traducidos que necesita la aplicación para validar: IDs de habilidades/movimientos por especie, ID/nombre/categoría de ítems e ID/nombre de áreas. No replicar documentos completos ni introducir una caché genérica de respuestas arbitrarias. Se reutiliza el catálogo de especie para sus relaciones y se mantienen catálogos separados para ítems y áreas.
- **Trade-off de frescura y consistencia:** Aplicar política local-first: un hit no consulta ni compara con PokéAPI y un miss guarda lo traducido antes de responder. Las modificaciones posteriores del proveedor no se propagan solas, así que el estado local puede diferir indefinidamente; esto es lectura desde snapshot local, no consistencia eventual garantizada. Los upserts son idempotentes, pero la carga en paralelo de varios recursos no es una transacción conjunta: una validación fallida puede dejar guardados los recursos que sí cargaron. Si el producto requiere convergencia eventual, definir luego el disparador/frecuencia de refresh y el máximo staleness aceptable. Una opción sería servir la última copia mientras un refresh asíncrono actualiza y reintenta ante fallos; hay que decidir también si se mantiene la copia anterior al fallar y cómo observar errores/retrasos.
- **Compatibilidad del catálogo existente:** Las especies guardadas antes de incorporar relaciones de habilidades/movimientos tienen esas listas vacías; al primer uso se hidratan una vez desde PokéAPI y se guardan con upsert. Luego siguen la misma política local-first.
- **Definition of Done:** Persistencia dual seleccionable, semántica equivalente en ambos adaptadores, cobertura >=90% en las clases/capas alcanzadas, suite completa y pruebas PostgreSQL con Testcontainers.

---

### Slice 3 — Detalle de Ejemplar por Identificador
- **Decisión arquitectónica (2026-11-28):** El detalle siempre prioriza la metadata del ejemplar persistida. El resumen estático de especie se intenta resolver mediante `PokemonSpeciesPort` (catálogo local y carga remota ante miss); si falla la consulta remota, se devuelve el detalle igualmente y los campos de presentación de especie quedan en `null`. Esto evita que una indisponibilidad del proveedor externo impida consultar genética, estado y origen ya guardados. El enriquecimiento exitoso queda persistido por el decorador, por lo que las siguientes lecturas pueden resolverse localmente. La falla remota se distingue con `SpeciesEnrichmentUnavailableException`; los errores del catálogo local o al persistirlo se propagan. Trade-off: el cliente debe tolerar una respuesta parcial de especie.
- **Estado:** Completado y validado: suite completa 118 tests, 0 fallos/errores/omitidos; PostgreSQL/Testcontainers 8 tests; JaCoCo 97.76% de instrucciones en el paquete y ninguna clase bajo 90%.
- **Objetivo funcional:** Consultar el detalle completo de un Pokémon específico por su `PokemonId`, incluyendo ubicación/slot, metadata de captura/OT, naturaleza, IVs, EVs, habilidad, movimientos y objeto equipado. Se agregan nombre/tipos/sprite de especie desde el catálogo local; ante miss, el puerto puede cargar PokéAPI y guardar localmente. Si falla el enriquecimiento, la consulta devuelve los datos del ejemplar con presentación de especie vacía. No se calculan stats finales porque solo se conserva el nivel inicial.
- **Entregables:**
    - **Puerto y Caso de Uso:** `findById(PokemonId)` en `PokemonRepository` + `GetPokemonDetailUseCase` (error de dominio `PokemonNotFoundException` si no existe).
    - **Persistencia Dual:** Búsqueda por ID en In-Memory y PostgreSQL.
    - **HTTP (`app`):** `GET /api/v1/pokemons/{id}` (mapeando `PokemonNotFoundException` a `404 Not Found` e ID malformado a `400 Bad Request`).
    - **Tests:** Caso de uso, persistencia y endpoint HTTP con `WebTestClient`.

---

### Slice 4 — Traslado entre Equipo Activo y Baúl
- **Objetivo funcional:** Mover un Pokémon existente de **Baúl -> Equipo Activo** o de **Equipo Activo -> Baúl**, respetando los límites de capacidad (máx. 6 en equipo, máx. 30 en baúl) y reglas de negocio (ej. evitar traslado redundante a la misma ubicación o dejar el equipo sin ejemplares si aplica como invariante).
- **Entregables:**
    - **Dominio y Caso de Uso:** Reglas de transición de ubicación en `Pokemon` / `PokemonDomainService` + `MovePokemonUseCase`.
    - **Persistencia Dual:** Actualización atómica/consistente de ubicación y slot en In-Memory y PostgreSQL.
    - **HTTP (`app`):** `PATCH /api/v1/pokemons/{id}/location` (o `POST /api/v1/pokemons/{id}/transfer`).
    - **Tests:** Casos nominales, equipo lleno, baúl lleno, Pokémon inexistente y endpoint HTTP con `WebTestClient`.

---

### Slice 5 (Bonus) — Evolución de Ejemplar en Equipo Activo
- **Objetivo funcional:** Evolucionar un Pokémon que se encuentre en el **Equipo Activo**, validando que la especie objetivo sea una evolución directa válida (soportando evoluciones lineales y ramificadas), actualizando su especie y asignando una habilidad válida de la nueva especie, mientras se conserva **identidad (`PokemonId`), genética (IVs, EVs, naturaleza, shiny, género), objeto equipado, metadata de captura/OT y slot en el equipo**.
- **Entregables:**
    - **Puertos, Dominio y Caso de Uso:** Consulta de cadena evolutiva en `PokemonSpeciesPort` + reglas de evolución en `PokemonDomainService` + `EvolvePokemonUseCase`.
    - **Persistencia Dual:** Actualización de especie y habilidad preservando el resto del agregado en In-Memory y PostgreSQL.
    - **HTTP (`app`):** `POST /api/v1/pokemons/{id}/evolve`.
    - **Tests:** Evolución simple, evolución ramificada (ej. Eevee), rechazo si está en el Baúl, rechazo si la especie destino no es evolución directa válida, conservación íntegra de genética/slot y endpoint HTTP con `WebTestClient`.

---

### Cierre — Documentación y Defensa Técnica (`README.md`)
- **Alcance:** Arquitectura hexagonal/DDD, diagrama de dependencias, decisiones y trade-offs (persistencia dual In-Memory vs. R2DBC PostgreSQL, aislamiento de `skaro.pokeapi`, manejo de errores reactivos), instrucciones de ejecución local y con `docker-compose up --build`.
