# BITACORA.md — Bitácora Técnica de Arquitectura y Avance

## 1. Avance por Bloques y Slices

- [x] **Inspección inicial:** Maven + Java 11 (`11.0.33.1.1-amzn` vía SDKMAN) + Spring Boot 2.4.3 + Reactor 3.4.2 +
  JUnit 5/Mockito/AssertJ/StepVerifier; `skaro.pokeapi` intacto; detectada clase previa `CapturePokemonUseCase`.
- [x] **Bloque 0 — Dominio base:** Modelos inmutables y reglas de genética, estadísticas, naturaleza, movimientos,
  objeto equipado, metadata de captura/OT, capacidades en `StorageLocation`, inyección explícita de `PokemonId` y tests
  `Given / When / Then` en verde con `./mvnw`.
- [x] **Slice 1 — Captura + Persistencia Dual y Docker:** Captura por IDs numéricos de PokéAPI con verificación de
  especie, habilidad, movimientos, Poké Ball, ítem y ubicación; catálogo local de trainers con UUID, seed de desarrollo
  y FK desde el ejemplar; puertos/caso de uso, persistencias In-Memory y PostgreSQL, endpoint WebFlux, Docker y
  documentación. Verificados JUnit del paquete `com.betwarrior.pokemon` (42 tests, 0 fallos) y cobertura JaCoCo 98.22%;
  `skaro.pokeapi` excluido. Build Docker normal exitoso y requests HTTP Docker con trainer válido/inválido verificados.
- [x] **Slice 2 — Consulta de Equipo Activo y Baúl:** Listado de Baúl y listado de Equipo Activo enriquecido con datos
  de especie desde PokéAPI, persistencia dual, endpoint HTTP y tests `Given / When / Then`; suite completa verde y
  cobertura >=90% en clases alcanzadas.
- [x] **Iteración intermedia — Catálogo local de datos externos de especie:** Persistencia dual y adaptador local-first
  implementados. Las clases nuevas del catálogo alcanzan 100% de líneas e instrucciones. Integración PostgreSQL: 7
  tests, 0 fallos/errores. Suite completa limpia: 98 tests, 0 fallos/errores/omitidos. JaCoCo del paquete: 98.56% de
  instrucciones y 98.63% de líneas; sin clases por debajo del 90% de instrucciones.
- [x] **Iteración — Catálogos locales de recursos de captura:** Asociaciones de habilidades/movimientos añadidas al
  catálogo de especie; ítems (ID/nombre/categoría) y áreas (ID/nombre) en catálogos dedicados. Adaptador traducido,
  carga local-first ante miss, upsert y adaptadores In-Memory/PostgreSQL. Los registros de especie preexistentes sin
  relaciones se hidratan una vez desde PokéAPI.
- [x] **Slice 3 — Detalle de ejemplar:** Consulta por `PokemonId`, metadata técnica/genética/de origen, repositorios
  duales, endpoint HTTP y degradación tipada del enriquecimiento remoto. Suite completa: 118 tests, 0
  fallos/errores/omitidos; PostgreSQL/Testcontainers: 8 tests; JaCoCo: 97.76% de instrucciones en el paquete, ninguna
  clase bajo 90%.
- [x] **Slice 4 — Traslado entre Equipo Activo y Baúl:** `PATCH /api/v1/trainers/{trainerId}/pokemons/{id}/location`, primer slot libre,
  conservación del agregado y traslado atómico en ambas persistencias. Captura adaptada para reutilizar huecos y
  compartir la protección de slots. Suite limpia: 160 tests, 0 fallos/errores/omitidos; PostgreSQL/Testcontainers: 22
  tests; JaCoCo 98.05% de instrucciones y 99.02% de líneas, ninguna clase bajo 90%.
- [x] **Iteración — Colecciones por entrenador:** `Pokemon` distingue propietario actual del OT; `{trainerId}` en la ruta delimita captura, equipo, baúl, detalle y traslado. Capacidades/slots son por propietario y PostgreSQL usa FK y unicidad
  `(owner_trainer_id, location, slot)`. Los registros existentes migran explícitamente a Ash, sin inferir desde OT.
  Suite completa: 175 tests, 0 fallos/errores/omitidos; PostgreSQL/Testcontainers: 24 tests; JaCoCo: ninguna clase
  alcanzada debajo de 90% de instrucciones.
- [x] **Iteración — Vista compuesta completa del equipo:** `GET /team` devuelve IVs, EVs, naturaleza, habilidad, género,
  shiny, movimientos, objeto equipado y metadata de captura/origen junto con la presentación de especie. Se conservó el
  filtrado por entrenador y orden por slot; el fallo de enriquecimiento remoto continúa fallando el listado completo.
  `WebTestClient` verifica el payload; suite completa: 175 tests, 0 fallos/errores/omitidos; PostgreSQL/Testcontainers:
  24 tests. JaCoCo: `PokemonSummaryResponse` 94.58% de instrucciones y `GetTeamUseCase` 100%; `git diff --check` limpio.
- [ ] **Slice 5 (Bonus) — Evolución en Equipo Activo:** Validación de evolución directa (simple o ramificada), habilidad
  válida de la especie destino y conservación de identidad, genética, objeto, historial y slot, persistencia dual,
  endpoint HTTP y tests.
- [x] **Documentación obligatoria (`README.md`):** Reemplazada la guía heredada del cliente por documentación del
  sistema de gestión de ejemplares: alcance implementado, arquitectura y dependencias, trade-offs, configuración,
  ejecución local/Docker, contratos y ejemplos HTTP, errores y mantenimiento. Cotejada con los requisitos de README y
  evaluación del PDF. La evolución sigue identificada como bonus pendiente.
- [ ] **Entrega pública:** Publicar/acordar el enlace al repositorio público de GitHub; no se publicó desde esta
  iteración.

---

## 2. Decisiones y Trade-offs

- **Arquitectura hexagonal/DDD en `com.betwarrior.pokemon`:** `domain.model` (Java 11 puro), `domain.service` (puertos
  reactivos y servicios de dominio), `domain.usecase` (orquestación), `infrastructure` (adaptadores y persistencia) y
  `app` (WebFlux, DTOs, mappers, manejo de errores y `@Configuration`).
- **Identidad del propietario — alcance de la consigna y trade-off:** El PDF pide gestionar colecciones por entrenador,
  pero no especifica autenticación/autorización. `{trainerId}` en la ruta selecciona actualmente la colección y no verifica quién
  realiza la solicitud; cualquier cliente podría cambiar el UUID. Para producción, autenticar con OIDC/JWT, mapear una
  identidad verificada a `TrainerId` y obtener el propietario del principal del servidor. No confiar en el path variable como credencial; CORS tampoco reemplaza autorización. La autenticación queda como evolución fuera del alcance funcional
  implementado.
- **Aislamiento de `skaro.pokeapi`:** Sin tocar el paquete legado; traducción encapsulada en `infrastructure` hacia
  tipos de `domain.model`.
- **Persistencia dual por interfaz:** Los casos de uso solo conocen puertos reactivos. En `infrastructure` conviven un
  repositorio *thread-safe* en memoria y otro reactivo sobre PostgreSQL (R2DBC) orquestado con `Dockerfile` y
  `docker-compose.yml`, seleccionables por perfil/propiedad.
- **Flujo 100% reactivo y Java 11 fijo:** Prohibido `.block()` en `src/main`; entorno fijado en `11.0.33.1.1-amzn` vía
  `.sdkmanrc`.
- **Persistencia de datos externos:** Traducir y guardar solo los campos externos que las reglas actuales consumen,
  mediante adaptadores detrás de puertos. No persistir DTOs crudos ni crear una caché genérica sin política explícita.
  Para captura se guardan especie/relaciones de habilidades y movimientos, ítems (nombre/categoría) y áreas (nombre).
- **Consistencia de catálogos externos:** La lectura es local-first con carga bajo demanda ante miss; la respuesta
  espera el guardado local. Esto hace durable la copia antes de completar una lectura exitosa, pero no sincroniza
  cambios posteriores de PokéAPI: un hit puede quedar obsoleto indefinidamente hasta un refresh explícito. Por eso el
  comportamiento actual no garantiza convergencia eventual con el proveedor. Cada recurso se guarda con upsert
  idempotente, pero la carga de varios recursos no es una transacción conjunta: si falla una validación, otros recursos
  consultados en paralelo pueden haber quedado guardados. Se priorizan disponibilidad de lectura y menor latencia frente
  a frescura. Si se requiere convergencia eventual, definir un refresco periódico o explícito, su frecuencia/máxima
  antigüedad y el comportamiento ante fallo remoto; una política posible es servir la copia anterior y reintentar el
  refresh. TTL e invalidación automática quedan fuera del alcance actual.
- **Cobertura mínima del 90% y DoD por slice:** Ningún slice se cierra ni se sube con menos del 90% de cobertura en las
  capas alcanzadas. Cada slice exige caso de uso reactivo, puertos + adaptadores In-Memory y PostgreSQL, recurso WebFlux
  y tests `Given / When / Then` (colaboración/`StepVerifier`, persistencia/adaptadores y `WebTestClient`).

---

## 3. Riesgos y Puntos de Atención

- Evitar que DTOs o errores crudos de `skaro.pokeapi` crucen hacia `domain` o `app`.
- Mantener paridad de comportamiento y errores entre In-Memory y PostgreSQL (R2DBC).
- El lock PostgreSQL todavía serializa escrituras entre colecciones, aunque cada propietario ya tiene capacidad y slots
  independientes.
- El endpoint de equipo expone genética, origen, estado individual y presentación de especie en una vista compuesta.
- Conservar slot, genética, objeto e historial al evolucionar un ejemplar (Bonus).
- Mantener cada commit y slice acotado para defender cada decisión con claridad.

---

## 4. Registro de Sesiones

- **Límites de entrega y verificación final (2026-11-30):** Se consolidaron en README y PLAN las exclusiones y
  limitaciones conocidas: autenticación/autorización y administración de entrenadores, evolución (bonus), refresco y
  réplica completa de PokéAPI, progresión/cálculo de stats finales, persistencia de In-Memory, serialización de
  escrituras PostgreSQL, operación productiva y publicación pendiente. Se volvió a construir la imagen Docker con Java
  11 y se ejecutaron los ocho grupos del smoke HTTP contra PostgreSQL; todos pasaron. Se eliminaron después los
  contenedores y la red temporal. Esta verificación cubre el recorrido HTTP documentado, no sustituye la suite completa.

- **Iteración de documentación (2026-11-30):** README reescrito y cotejado con `Desafío Técnico Betwarrior Java
  Developer.pdf`. Incluye el alcance obligatorio implementado, evolución identificada como bonus pendiente,
  arquitectura, decisiones y alternativas, requisitos, modos de ejecución, endpoints/ejemplos, errores y guía de
  mantenimiento. En la iteración siguiente, `AGENTS.md` se depuró como instrucciones estables y se agregó un cotejo
  HTTP secuencial en `docs/http-smoke-test.sh`, asociado desde README. Se parametrizaron los puertos de Compose para
  levantar un proyecto desechable separado y sin volumen. La primera corrida reveló una ambigüedad de beans en
  `PokemonSpeciesPort`; se marcó el decorador persistente local-first como `@Primary`. Build Docker exitoso y smoke HTTP
  completo contra R2DBC/PostgreSQL: listas vacías, aislamiento de entrenadores, validación, captura/asignación, equipo,
  baúl, detalle, errores HTTP, traslados, slots y límites llenos. El proyecto temporal fue eliminado sin tocar una base
  persistente. El smoke requiere conectividad con PokéAPI para la carga inicial del catálogo. Queda pendiente acordar/
  publicar el enlace de GitHub.

- **Vista compuesta de Equipo Activo:** Se amplió `PokemonSummaryResponse` con genética, estado individual, movimientos,
  objeto y metadata de captura/origen; se documentó el contrato en `docs/1-team-and-box.md`. Pruebas focalizadas: 8,
  todas verdes. Suite completa con Docker y sockets: 175 tests, 0 fallos/errores/omitidos; PostgreSQL/Testcontainers
  incluido. JaCoCo: DTO 94.58% de instrucciones, caso de uso 100%. En esta configuración `LocalDate` se serializa como
  arreglo `[año, mes, día]`.

- **Contraste con la consigna y próximas iteraciones:** Slices 1–4 están implementados, las colecciones por entrenador
  están incorporadas y la vista compuesta del equipo está completada. El README ya está documentado; resta la entrega
  pública. La evolución sigue siendo opcional. Las capacidades de 6 y 30 son decisiones del proyecto: el PDF exige
  límites, pero no fija esos números.
- **Refactor arquitectónico — unidad de trabajo de almacenamiento (Slice 4):** Se retiraron `saveCaptured`, `moveTo` y
  `StorageAssignment` de `PokemonRepository`. Eran métodos específicos de negocio que ocultaban la secuencia
  lectura/decisión/escritura dentro de infraestructura. Ahora `CapturePokemonUseCase` y `MovePokemonUseCase` leen
  mediante `StorageSession`, aplican `PokemonStorageService` e insertan o actualizan dentro de `StorageUnitOfWork`. El
  puerto garantiza una vista consistente y commit/rollback; no decide destino ni slot. PostgreSQL conserva transacción
  R2DBC `READ COMMITTED` y lock de tabla; memoria usa un permiso de escritura y una copia que solo publica al completar
  sin error. Trade-off: dos interfaces nuevas y escrituras serializadas sobre los 36 slots globales. Suite completa
  `./mvnw clean test` con Java 11 y Docker: 162 tests, 0 fallos/errores/omitidos; PostgreSQL/Testcontainers: 23 tests;
  JaCoCo 97.90% de instrucciones, ninguna clase bajo 90%. Captura: 97.41%; traslado: 100%; servicio de almacenamiento:
  100%; repositorio In-Memory: 95.12%; PostgreSQL: 97.45%. El contrato compartido verifica rollback en ambos
  adaptadores. Guía en `docs/3-pokemon-transfer.md`.
- **Cierre Slice 4:** Implementado en `feat/slice-4`. Reglas acordadas: primer slot libre, sin reordenar otros
  ejemplares, equipo vacío permitido y rechazo de traslado redundante. La captura reutiliza huecos y la persistencia
  dual mantiene atomicidad ante concurrencia. El costo es serializar escrituras sobre el almacenamiento global de 36
  slots. La verificación más reciente figura en la entrada del refactor arquitectónico.
- **Cierre Slice 3:** Verificada suite completa con `./mvnw test`: 118 tests, 0 fallos/errores/omitidos. PostgreSQL real
  con Testcontainers: 8 tests, 0 fallos. JaCoCo para `com/betwarrior/pokemon/**`: 97.76% de instrucciones y ninguna
  clase bajo 90%. La prueba de hidratación de especies antiguas cubre el refresco de relaciones ausentes; los fallos del
  proveedor externo se tipifican y degradan solo en el detalle.
- **Slice 3 — implementación:** Agregados `findById`, `GetPokemonDetailUseCase`, respuesta detallada y
  `GET /api/v1/trainers/{trainerId}/pokemons/{id}`. El miss de especie usa el catálogo local-first; el miss puede hidratarse desde PokéAPI y
  guardarse localmente. Solo el fallo remoto se degrada a presentación nula; fallos de acceso/escritura al catálogo
  local se propagan. Guía y trade-off registrados en `docs/2-pokemon-detail.md`, `PLAN.md` y esta bitácora. Los tests
  focalizados pasaron antes de completar la verificación integral registrada arriba.
- **Decisión arquitectónica — detalle degradable (Slice 3):** El ejemplar persistido es la fuente autoritativa para
  genética, estado y origen; esos campos se devuelven aunque no esté disponible el enriquecimiento de especie. Se
  reutiliza `PokemonSpeciesPort`: primero consulta el catálogo local y, ante miss, consulta PokéAPI y persiste los datos
  traducidos. Un error remoto tipado como `SpeciesEnrichmentUnavailableException` degrada el detalle:
  nombre/tipos/sprite quedan nulos. Los errores de lectura/escritura local del catálogo se propagan. Se prioriza
  disponibilidad de los datos propios frente a completitud de presentación. Trade-off: el cliente debe tolerar campos de
  presentación opcionales. No se calculan stats finales porque solo se conserva el nivel inicial y el desafío no pide
  nivel actual ni stats derivados.
- **Catálogos locales de recursos de captura:** Añadidas asociaciones de habilidad/movimientos al modelo/persistencia de
  especie; catálogos de ítems y áreas de ubicación con adaptadores In-Memory y R2DBC; la validación local-first conserva
  errores de dominio y persiste los recursos obtenidos. Se guardan únicamente campos usados por las reglas actuales. El
  esquema incluye columnas/tablas y migración idempotente para instalaciones existentes. Suite completa: 107 tests, 0
  fallos/errores/omitidos; PostgreSQL con Testcontainers: 8 tests, 0 fallos; JaCoCo del paquete: 98.10% de
  instrucciones, ninguna clase bajo 90%. La política actual no converge automáticamente con cambios del proveedor: las
  copias quedan vigentes hasta una actualización explícita.
- **Cierre de iteración — Catálogo local de especies:** Ejecutada con acceso a Docker/socket la integración PostgreSQL
  real: 7 tests, 0 fallos/errores. Suite completa limpia: 98 tests, 0 fallos/errores/omitidos. JaCoCo del paquete:
  98.56% instrucciones, 98.63% líneas, sin clases por debajo del 90% de instrucciones. Queda vigente el trade-off de
  frescura documentado: el catálogo es local-first y no se refresca automáticamente. La iteración planificada de
  catálogos de recursos de captura va antes del Slice 3.
- **Repriorización acordada:** Antes del Slice 3, extender el patrón de persistencia local a los recursos externos
  usados para validar capturas: asociaciones de habilidades/movimientos, Poké Balls, objetos y ubicaciones. Conservar la
  política local-first y limitar la copia a campos utilizados por las reglas actuales.
- **Cierre Slice 2 — Consultas de equipo y baúl:** Acordado mantener `Pokemon` como agregado y ubicar las proyecciones
  de lectura en `domain.model.summary`. `GetTeamUseCase` compone ejemplares persistidos con datos actuales de PokéAPI;
  `GetBoxUseCase` lista ejemplares sin enriquecer. Agregados puertos de lectura por ubicación, adaptadores
  In-Memory/PostgreSQL, traducción de especie (nombre, tipos, stats base y sprite principal) y endpoints `GET /team` y
  `GET /box`. Suite completa `./mvnw test`: 76 tests, 0 fallos, 0 errores, 0 omitidos. Casos cubiertos: equipo vacío y
  de seis ejemplares, ausencia y fallo de PokéAPI, consultas HTTP pobladas/vacías y filtro/orden/rehidratación en
  PostgreSQL. Cobertura de instrucciones de clases alcanzadas: casos de uso, controladores y response 100%; adaptador
  PokéAPI 99%; repositorio In-Memory 98.5%; PostgreSQL 94.7%; modelos summary 93.9% o superior.
- **Revisión Slice 1:** Añadidas pruebas `Given / When / Then` con `StepVerifier` para caso de uso y persistencias, y
  `WebTestClient` para creación exitosa, error de dominio y request inválido. Se corrigió el mapeo HTTP de errores de
  validación. Validación focalizada con Java 11: 9 tests, 0 fallos, 0 errores. Suite completa y cobertura pendientes.
- **Auditoría de tests y cierre Slice 1:** Se actualizaron los fixtures al contrato de IDs y se asociaron tests a IDs de
  dominio/externos, conversión de stats, validaciones PokéAPI, validación del trainer, serialización de IDs,
  repositorios de trainer, FK PostgreSQL, request/response HTTP y wiring. Suite del paquete nuevo: 42 tests, 0
  fallos/errores. JaCoCo incluye solo `com/betwarrior/pokemon/**`: 98.22% de instrucciones; ninguna clase incluida bajo
  90%. Build Docker normal exitoso.
- **Persistencia y fecha:** PostgreSQL guarda ahora todas las propiedades del agregado, incluyendo genética, stats base,
  metadata, movimientos y objeto equipado. `CaptureDateProvider` genera la fecha en la capa de dominio/orquestación; el
  esquema no la genera. Se agregó prueba del mapeo completo al repositorio R2DBC y `DOCKER.md` con pasos de ejecución.
- **Sesiones 0–1:** Inspección del repo, definición de reglas de trabajo y alineación con el desafío técnico.
- **Sesión 2:** Cierre de Bloque 0 (`domain.model` y reglas/servicios puros en verde con `./mvnw`) y fijación de Java
  `11.0.33.1.1-amzn` en `.sdkmanrc`. Próximo paso: commitear Bloque 0 y arrancar **Slice 1**.
