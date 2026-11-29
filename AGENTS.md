# BITACORA.md — Bitácora Técnica de Arquitectura y Avance

## 1. Mapa de Avance y Criterio de Salida

- [x] **Inspección inicial:** Maven + Java 11 (`11.0.33.1.1-amzn` vía SDKMAN) + Spring Boot 2.4.3 + Reactor 3.4.2 +
  JUnit 5/Mockito/AssertJ/StepVerifier; `skaro.pokeapi` intacto; detectada clase previa
  `com.betwarrior.pokemon.domain.usecase.CapturePokemonUseCase`.
- [x] **Bloque 0 — Dominio base (`domain.model` y reglas/servicios puros):** Modelos inmutables y reglas de
  genética/metadata (6 stats base >= 1, IVs 0..31, EVs <= 252 por stat y <= 510 total, 25 naturalezas +10%/-10%,
  habilidad, shiny, género, metadata de captura/OT, <= 4 movimientos, <= 1 objeto equipado), inyección explícita de
  `PokemonId`, capacidades en `StorageLocation`, formato Java y tests `Given / When / Then` verificados con `./mvnw`.
- [ ] **Slice 1 — Captura / Creación de ejemplar + Persistencia Dual y Docker:** Alta de Pokémon individual, validación
  contra especie en PokéAPI, asignación automática a Equipo Activo o Baúl según espacio disponible, puertos +
  repositorios In-Memory y PostgreSQL (R2DBC), `Dockerfile` + `docker-compose.yml`, endpoint HTTP WebFlux y tests
  `Given / When / Then`.
- [ ] **Slice 2 — Consulta de Equipo Activo y Baúl:** Listado de Baúl y listado de Equipo Activo con vista compuesta (
  ejemplar + atributos estáticos de especie desde PokéAPI), persistencia dual, endpoint HTTP y tests.
- [ ] **Slice 3 — Detalle de ejemplar:** Consulta por identificador único con metadata técnica, genética y de origen,
  persistencia dual, endpoint HTTP y tests.
- [ ] **Slice 4 — Traslado entre Equipo Activo y Baúl:** Movimiento entre espacios respetando límites de capacidad,
  persistencia dual, endpoint HTTP y tests.
- [ ] **Slice 5 (Bonus) — Evolución en Equipo Activo:** Validación de evolución directa (simple o ramificada),
  actualización de habilidad válida de la especie destino y preservación de identidad, genética, objeto, historial y
  slot, persistencia dual, endpoint HTTP y tests.
- [ ] **Documentación final (`README.md`):** Diseño, decisiones, trade-offs, alternativas, guía de uso y mantenimiento
  para la defensa técnica.

---

## 2. Decisiones de Arquitectura y Trade-offs

- **Prioridad de diseño sobre completitud:** Se privilegia arquitectura hexagonal/DDD limpia, claridad de dominio,
  pruebas de colaboración y trade-offs defendibles en la charla técnica.
- **Aislamiento de `skaro.pokeapi`:** Sin modificaciones al paquete legado; toda consulta/traducción se encapsula en
  `infrastructure` hacia tipos de `domain.model`.
- **Estructura `com.betwarrior.pokemon`:**
    - `domain.model`: entidades, Value Objects, enums y excepciones en Java 11 puro.
    - `domain.service`: puertos reactivos (`Mono`/`Flux`) y servicios concretos de dominio compartidos.
    - `domain.usecase`: orquestación de casos de uso.
    - `infrastructure`: repositorios y adaptadores sobre `skaro.pokeapi` y persistencia.
    - `app`: controladores WebFlux, DTOs, mappers, manejo de errores, workers y cableado `@Configuration`.
- **Persistencia dual por interfaz (In-Memory + PostgreSQL con Docker):** Los casos de uso dependen únicamente de
  puertos reactivos en `domain.service`. En `infrastructure` se proveen dos implementaciones intercambiables por
  configuración/perfil:
    1. Repositorio reactivo *thread-safe* en memoria para desarrollo y pruebas rápidas.
    2. Repositorio reactivo sobre PostgreSQL (R2DBC) levantado junto a la aplicación mediante `Dockerfile` y
       `docker-compose.yml`.
- **Cobertura mínima del 90% antes de subir código:** Ningún bloque, slice ni cambio se sube o cierra con menos del 90%
  de cobertura en las clases y capas alcanzadas, verificada con tests `Given / When / Then` significativos (
  comportamiento, bordes y errores).
- **Definition of Done (DoD) por slice funcional (desde Slice 1):** Cada slice incluye caso de uso reactivo, puerto e
  implementaciones In-Memory y PostgreSQL, recurso HTTP WebFlux (`app`), cobertura mayor o igual a 90% y tests
  `Given / When / Then` (colaboración/`StepVerifier`, persistencia/adaptadores y endpoint HTTP con `WebTestClient`).
- **Entorno Java 11 fijado con SDKMAN:** Versión `11.0.33.1.1-amzn` configurada en `.sdkmanrc` para ejecutar `./mvnw` de
  forma consistente.
- **Cobertura mínima del 90% antes de subir código:** Cada bloque o slice exige al menos 90% de cobertura en las clases
  y capas involucradas antes de pushear o cerrarlo, verificada con tests `Given / When / Then`.

---

## 3. Riesgos y Puntos de Atención (Defensa Técnica)

- No filtrar DTOs ni excepciones crudas de `skaro.pokeapi` hacia `domain` o `app`.
- Mantener la misma semántica de dominio y manejo de errores tanto en In-Memory como en PostgreSQL (R2DBC).
- Respetar el slot y la conservación de estado/genética en la evolución (Bonus).
- Mantener alcance quirúrgico por bloque para poder explicar cada decisión con claridad.