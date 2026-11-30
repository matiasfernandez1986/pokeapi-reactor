# Estado del proyecto y criterio de salida

- [x] Inspección inicial, entorno Java 11 y dominio base.
- [x] Slice 1 — Captura, validación y persistencia dual; endpoint WebFlux y Docker.
- [x] Slice 2 — Consultas del Equipo Activo y Baúl con datos de especie.
- [x] Slice 3 — Detalle de ejemplar por identificador.
- [x] Slice 4 — Traslado entre Equipo Activo y Baúl.
- [x] Colecciones aisladas por entrenador, verificadas con PostgreSQL/Testcontainers y suite completa.
- [ ] Iteración — Vista compuesta completa del Equipo Activo con genética, origen y estado individuales.
- [ ] README y entrega pública — documentar arquitectura, decisiones, alternativas, uso y mantenimiento.
- [ ] Slice 5 (bonus) — Evolución directa, simple o ramificada, preservando identidad, genética, objeto, historial y slot.

El estado detallado y el registro técnico están en `BITACORA.md`; el diseño por slices y sus criterios de salida están en `PLAN.md`.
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
