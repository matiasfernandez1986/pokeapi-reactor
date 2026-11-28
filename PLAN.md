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

### Slice 3 — Detalle de Ejemplar por Identificador
- **Objetivo funcional:** Consultar el detalle completo de un Pokémon específico por su `PokemonId` (ubicación/slot, metadata de captura/OT, naturaleza, IVs, EVs, stats calculados, movimientos, objeto equipado y datos de especie).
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
