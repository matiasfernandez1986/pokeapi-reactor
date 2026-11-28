# BITACORA.md — Bitácora Técnica de Arquitectura y Avance

## 1. Avance por Bloques y Slices
- [x] **Inspección inicial:** Maven + Java 11 (`11.0.33.1.1-amzn` vía SDKMAN) + Spring Boot 2.4.3 + Reactor 3.4.2 + JUnit 5/Mockito/AssertJ/StepVerifier; `skaro.pokeapi` intacto; detectada clase previa `CapturePokemonUseCase`.
- [x] **Bloque 0 — Dominio base:** Modelos inmutables y reglas de genética, estadísticas, naturaleza, movimientos, objeto equipado, metadata de captura/OT, capacidades en `StorageLocation`, inyección explícita de `PokemonId` y tests `Given / When / Then` en verde con `./mvnw`.
- [x] **Slice 1 — Captura + Persistencia Dual y Docker:** Captura por IDs numéricos de PokéAPI con verificación de especie, habilidad, movimientos, Poké Ball, ítem y ubicación; catálogo local de trainers con UUID, seed de desarrollo y FK desde el ejemplar; puertos/caso de uso, persistencias In-Memory y PostgreSQL, endpoint WebFlux, Docker y documentación. Verificados JUnit del paquete `com.betwarrior.pokemon` (42 tests, 0 fallos) y cobertura JaCoCo 98.22%; `skaro.pokeapi` excluido. Build Docker normal exitoso y requests HTTP Docker con trainer válido/inválido verificados.
- [x] **Slice 2 — Consulta de Equipo Activo y Baúl:** Listado de Baúl y listado de Equipo Activo enriquecido con datos de especie desde PokéAPI, persistencia dual, endpoint HTTP y tests `Given / When / Then`; suite completa verde y cobertura >=90% en clases alcanzadas.
- [x] **Iteración intermedia — Catálogo local de datos externos de especie:** Persistencia dual y adaptador local-first implementados. Las clases nuevas del catálogo alcanzan 100% de líneas e instrucciones. Integración PostgreSQL: 7 tests, 0 fallos/errores. Suite completa limpia: 98 tests, 0 fallos/errores/omitidos. JaCoCo del paquete: 98.56% de instrucciones y 98.63% de líneas; sin clases por debajo del 90% de instrucciones.
- [ ] **Iteración planificada — Catálogos locales de recursos de captura (siguiente prioridad):** Persistir relaciones de habilidades/movimientos por especie y metadata mínima de Poké Balls, objetos y ubicaciones, que hoy se validan consultando PokéAPI. Mantener traducción y persistencia detrás de puertos/adaptadores, In-Memory + PostgreSQL, lectura local-first y tests de comportamiento equivalente. Implementar antes del Slice 3.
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
- **Persistencia de datos externos:** Traducir las respuestas externas a modelos propios y guardarlas en un catálogo local mediante un adaptador detrás del puerto. Los casos de uso no conocen la mecánica de carga/guardado. La primera aplicación será el catálogo de especies; no se persisten DTOs crudos ni se crea una caché genérica sin política explícita.
- **Trade-off del catálogo de especies:** Se usa lectura local-first y carga bajo demanda ante miss. Cuando hay hit, no se consulta ni compara con PokéAPI; la copia puede quedar desactualizada hasta una actualización explícita. Se priorizan disponibilidad/latencia y menor acoplamiento al proveedor en lecturas frente a frescura inmediata. TTL, refresh periódico e invalidación quedan fuera de esta iteración; evaluar refresh explícito, TTL o worker periódico si el producto requiere mayor frescura.
- **Cobertura mínima del 90% y DoD por slice:** Ningún slice se cierra ni se sube con menos del 90% de cobertura en las capas alcanzadas. Cada slice exige caso de uso reactivo, puertos + adaptadores In-Memory y PostgreSQL, recurso WebFlux y tests `Given / When / Then` (colaboración/`StepVerifier`, persistencia/adaptadores y `WebTestClient`).

---

## 3. Riesgos y Puntos de Atención
- Evitar que DTOs o errores crudos de `skaro.pokeapi` crucen hacia `domain` o `app`.
- Mantener paridad de comportamiento y errores entre In-Memory y PostgreSQL (R2DBC).
- Conservar slot, genética, objeto e historial al evolucionar un ejemplar (Bonus).
- Mantener cada commit y slice acotado para defender cada decisión con claridad.

---

## 4. Registro de Sesiones
- **Cierre de iteración — Catálogo local de especies:** Ejecutada con acceso a Docker/socket la integración PostgreSQL real: 7 tests, 0 fallos/errores. Suite completa limpia: 98 tests, 0 fallos/errores/omitidos. JaCoCo del paquete: 98.56% instrucciones, 98.63% líneas, sin clases por debajo del 90% de instrucciones. Queda vigente el trade-off de frescura documentado: el catálogo es local-first y no se refresca automáticamente. La iteración planificada de catálogos de recursos de captura va antes del Slice 3.
- **Repriorización acordada:** Antes del Slice 3, extender el patrón de persistencia local a los recursos externos usados para validar capturas: asociaciones de habilidades/movimientos, Poké Balls, objetos y ubicaciones. Conservar la política local-first y limitar la copia a campos utilizados por las reglas actuales.
- **Cierre Slice 2 — Consultas de equipo y baúl:** Acordado mantener `Pokemon` como agregado y ubicar las proyecciones de lectura en `domain.model.summary`. `GetTeamUseCase` compone ejemplares persistidos con datos actuales de PokéAPI; `GetBoxUseCase` lista ejemplares sin enriquecer. Agregados puertos de lectura por ubicación, adaptadores In-Memory/PostgreSQL, traducción de especie (nombre, tipos, stats base y sprite principal) y endpoints `GET /team` y `GET /box`. Suite completa `./mvnw test`: 76 tests, 0 fallos, 0 errores, 0 omitidos. Casos cubiertos: equipo vacío y de seis ejemplares, ausencia y fallo de PokéAPI, consultas HTTP pobladas/vacías y filtro/orden/rehidratación en PostgreSQL. Cobertura de instrucciones de clases alcanzadas: casos de uso, controladores y response 100%; adaptador PokéAPI 99%; repositorio In-Memory 98.5%; PostgreSQL 94.7%; modelos summary 93.9% o superior.
- **Revisión Slice 1:** Añadidas pruebas `Given / When / Then` con `StepVerifier` para caso de uso y persistencias, y `WebTestClient` para creación exitosa, error de dominio y request inválido. Se corrigió el mapeo HTTP de errores de validación. Validación focalizada con Java 11: 9 tests, 0 fallos, 0 errores. Suite completa y cobertura pendientes.
- **Auditoría de tests y cierre Slice 1:** Se actualizaron los fixtures al contrato de IDs y se asociaron tests a IDs de dominio/externos, conversión de stats, validaciones PokéAPI, validación del trainer, serialización de IDs, repositorios de trainer, FK PostgreSQL, request/response HTTP y wiring. Suite del paquete nuevo: 42 tests, 0 fallos/errores. JaCoCo incluye solo `com/betwarrior/pokemon/**`: 98.22% de instrucciones; ninguna clase incluida bajo 90%. Build Docker normal exitoso.
- **Persistencia y fecha:** PostgreSQL guarda ahora todas las propiedades del agregado, incluyendo genética, stats base, metadata, movimientos y objeto equipado. `CaptureDateProvider` genera la fecha en la capa de dominio/orquestación; el esquema no la genera. Se agregó prueba del mapeo completo al repositorio R2DBC y `DOCKER.md` con pasos de ejecución.
- **Sesiones 0–1:** Inspección del repo, definición de reglas de trabajo y alineación con el desafío técnico.
- **Sesión 2:** Cierre de Bloque 0 (`domain.model` y reglas/servicios puros en verde con `./mvnw`) y fijación de Java `11.0.33.1.1-amzn` en `.sdkmanrc`. Próximo paso: commitear Bloque 0 y arrancar **Slice 1**.
