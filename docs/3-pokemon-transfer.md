# Trasladar un ejemplar entre Equipo Activo y Baúl

```bash
curl -i -X PATCH http://localhost:8080/api/v1/trainers/11111111-1111-4111-8111-111111111111/pokemons/{pokemon-id}/location \
  -H 'Content-Type: application/json' \
  -d '{"location":"ACTIVE_TEAM"}'
```

Para enviarlo al Baúl, usar `{"location":"BOX"}`. El destino es obligatorio.

La respuesta `200 OK` contiene `id`, `ownerTrainerId`, `speciesId`, `location` y `slot`, con la ubicación ya persistida. Los slots empiezan en cero: 0–5 para el Equipo Activo y 0–29 para el Baúl.

`trainerId` delimita la colección sobre la que opera el traslado, pero no autentica al solicitante. La API aún no autentica ni autoriza al solicitante; para producción, obtener el propietario de una identidad autenticada y validar la pertenencia en el servidor.

## Reglas acordadas

- Se asigna el primer slot libre del destino, respetando la capacidad de 6 o 30 ejemplares.
- El slot de origen queda libre; los demás ejemplares conservan sus slots. Los listados siguen ordenados por slot.
- Se permite mover el último Pokémon del Equipo Activo y dejarlo vacío.
- Un traslado a la ubicación actual se rechaza. Repetir un traslado exitoso devuelve un error de dominio.
- Se conserva la identidad, especie, stats base, genética, habilidad, movimientos, objeto equipado y metadata de captura. Solo cambian ubicación y slot.
- La operación usa exclusivamente datos propios y no consulta PokéAPI.

Errores HTTP, siguiendo el manejo de errores del proyecto:

- `400 Bad Request`: ID inválido, cuerpo ausente/malformado, destino ausente/desconocido, destino lleno o traslado redundante.
- `404 Not Found`: el ejemplar no existe.

## Consistencia y concurrencia

`MovePokemonUseCase` y `CapturePokemonUseCase` ejecutan la secuencia de lectura, decisión y escritura dentro de `StorageUnitOfWork`. Leen mediante `StorageSession`, aplican las reglas puras de `PokemonStorageService` y luego actualizan o insertan. `PokemonRepository` conserva solo las consultas generales y `save`; no tiene métodos específicos para capturar o trasladar.

**Por qué se separó:** `saveCaptured` y `moveTo` mantenían la atomicidad, pero hacían que el repositorio conociera dos operaciones de negocio y ocultaban su secuencia. La unidad de trabajo expresa únicamente una garantía técnica: una vista estable y confirmación conjunta de las escrituras. Las decisiones sobre destino, capacidad y slot permanecen visibles en el dominio. Su costo es un puerto y una sesión adicionales; se justifica porque ambas operaciones deben coordinar lecturas y escrituras concurrentes.

En memoria, la unidad de trabajo toma un permiso de escritura, opera sobre una copia y publica el resultado completo solo si termina bien; un error descarta la copia. PostgreSQL usa una transacción R2DBC con aislamiento `READ COMMITTED` y `LOCK TABLE pokemon IN SHARE ROW EXCLUSIVE MODE` antes de leer la ocupación. Esto serializa las escrituras incluso entre varias instancias de la aplicación; las consultas ordinarias pueden continuar. El resultado se entrega al completar la transacción, y un fallo revierte los cambios y libera el lock. El traslado ejecuta un `UPDATE` limitado a `location` y `slot`.

El segmento `{trainerId}` identifica la colección objetivo; el entrenador original de captura permanece como metadata independiente. Los slots y capacidades se aplican dentro de cada colección. PostgreSQL conserva un lock de tabla, que prioriza claridad y consistencia a costa de serializar escrituras de distintas colecciones; si aumenta la carga, conviene pasar a locks por colección manteniendo el contrato atómico.

## Ajuste de captura

Después de un traslado pueden quedar huecos. Usar el conteo como próximo slot podía seleccionar uno ocupado, por ejemplo con slots 0 y 2 ocupados y conteo 2.

La captura elige y guarda el primer slot libre del equipo, o del baúl si el equipo está lleno, dentro de la misma unidad de trabajo que el traslado. La validación de recursos externos ocurre antes de entrar en la sección protegida.

## Verificación

Un contrato de pruebas compartido se ejecuta contra In-Memory y PostgreSQL real con Testcontainers. Cubre ambos sentidos, huecos, destino lleno, ausencia, redundancia, conservación íntegra del agregado, capturas posteriores a un traslado y operaciones simultáneas. También hay pruebas del caso de uso con `StepVerifier`, del endpoint con `WebTestClient` y de rollback PostgreSQL ante un fallo de inserción.
