# BITACORA.md — Bitácora Técnica de Arquitectura y Avance

## 1. Avance por Bloques y Slices
- [x] **Inspección inicial:** Maven + Java 11 (`11.0.33.1.1-amzn` vía SDKMAN) + Spring Boot 2.4.3 + Reactor 3.4.2 + JUnit 5/Mockito/AssertJ/StepVerifier; `skaro.pokeapi` intacto; detectada clase previa `CapturePokemonUseCase`.
- [x] **Bloque 0 — Dominio base:** Modelos inmutables y reglas de genética, estadísticas, naturaleza, movimientos, objeto equipado, metadata de captura/OT, capacidades en `StorageLocation`, inyección explícita de `PokemonId` y tests `Given / When / Then` en verde con `./mvnw`.
- [ ] **Slice 1 — Captura + Persistencia Dual y Docker:** Alta de ejemplar, validación contra especie en PokéAPI, asignación automática a Equipo Activo o Baúl, puertos + repositorios In-Memory y PostgreSQL (R2DBC), `Dockerfile` + `docker-compose.yml`, endpoint HTTP WebFlux y tests `Given / When / Then`.
- [ ] **Slice 2 — Consulta de Equipo Activo y Baúl:** Listado de Baúl y listado de Equipo Activo enriquecido con datos de especie desde PokéAPI, persistencia dual, endpoint HTTP y tests.
- [ ] **Slice 3 — Detalle de ejemplar:** Consulta por `PokemonId` con metadata técnica, genética y de origen, persistencia dual, endpoint HTTP y tests.
- [ ] **Slice 4 — Traslado entre Equipo Activo y Baúl:** Movimiento entre espacios respetando límites de capacidad, persistencia dual, endpoint HTTP y tests.
- [ ] **Slice 5 (Bonus) — Evolución en Equipo Activo:** Validación de evolución directa (simple o ramificada), habilidad válida de la especie destino y conservación de identidad, genética, objeto, historial y slot, persistencia dual, endpoint HTTP y tests.
- [ ] **Cierre (`README.md`):** Diseño, decisiones, trade-offs, alternativas, guía de ejecución y mantenimiento para la defensa técnica.

---

## 2. Decisiones y Trade-offs
- **Arquitectura hexagonal/DDD en `com.betwarrior.pokemon`:** `domain.model` (Java 11 puro), `domain.service` (puertos reactivos y servicios de dominio), `domain.usecase` (orquestación), `infrastructure` (adaptadores y persistencia) y `app` (WebFlux, DTOs, mappers, manejo de errores y `@Configuration`).
- **Aislamiento de `skaro.pokeapi`:** Sin tocar el paquete legado; traducción encapsulada en `infrastructure` hacia tipos de `domain.model`.
- **Persistencia dual por interfaz:** Los casos de uso solo conocen puertos reactivos. En `infrastructure` conviven un repositorio *thread-safe* en memoria y otro reactivo sobre PostgreSQL (R2DBC) orquestado con `Dockerfile` y `docker-compose.yml`, seleccionables por perfil/propiedad.
- **Flujo 100% reactivo y Java 11 fijo:** Prohibido `.block()` en `src/main`; entorno fijado en `11.0.33.1.1-amzn` vía `.sdkmanrc`.
- **Cobertura mínima del 90% y DoD por slice:** Ningún slice se cierra ni se sube con menos del 90% de cobertura en las capas alcanzadas. Cada slice exige caso de uso reactivo, puertos + adaptadores In-Memory y PostgreSQL, recurso WebFlux y tests `Given / When / Then` (colaboración/`StepVerifier`, persistencia/adaptadores y `WebTestClient`).

---

## 3. Riesgos y Puntos de Atención
- Evitar que DTOs o errores crudos de `skaro.pokeapi` crucen hacia `domain` o `app`.
- Mantener paridad de comportamiento y errores entre In-Memory y PostgreSQL (R2DBC).
- Conservar slot, genética, objeto e historial al evolucionar un ejemplar (Bonus).
- Mantener cada commit y slice acotado para defender cada decisión con claridad.

---

## 4. Registro de Sesiones
- **Sesiones 0–1:** Inspección del repo, definición de reglas de trabajo y alineación con el desafío técnico.
- **Sesión 2:** Cierre de Bloque 0 (`domain.model` y reglas/servicios puros en verde con `./mvnw`) y fijación de Java `11.0.33.1.1-amzn` en `.sdkmanrc`. Próximo paso: commitear Bloque 0 y arrancar **Slice 1**.