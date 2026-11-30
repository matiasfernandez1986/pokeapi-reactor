# Captura de ejemplares

`POST /api/v1/trainers/{trainerId}/pokemons` recibe identificadores, no nombres de recursos externos. Los IDs de especie, habilidad, movimiento, Poké Ball, ubicación y objeto son los IDs numéricos de PokéAPI. El propietario de la colección se identifica mediante `{trainerId}` en la ruta; `originalTrainerId` sigue representando únicamente al Entrenador Original (OT) del historial de captura. Ambos UUID se validan contra el catálogo local de entrenadores y pueden ser distintos.

**Alcance de seguridad:** según la consigna, este segmento de ruta permite seleccionar la colección, pero no autentica al solicitante ni demuestra que sea su propietario. No debe tratarse como credencial. Para producción, derivar `TrainerId` de una identidad autenticada (por ejemplo, OIDC/JWT) y autorizar esa pertenencia en el servidor.

En el seed de desarrollo están disponibles estos entrenadores:

| Entrenador | `trainerId` / `originalTrainerId` |
| --- | --- |
| Ash | `11111111-1111-4111-8111-111111111111` |
| Misty | `22222222-2222-4222-8222-222222222222` |

Durante la captura se consulta PokéAPI para comprobar que existe la especie; la habilidad y cada movimiento deben aparecer entre los recursos asociados con esa especie. La Poké Ball y el objeto se comprueban como recursos `item`, y la ubicación como `location-area`. Estos IDs se guardan numéricamente y no se persisten nombres localizados ni etiquetas del proveedor. Naturaleza y género siguen siendo conceptos propios del dominio (enums), y los stats base se guardan como snapshot para conservar la información usada al crear el ejemplar.

## Request

```json
{
  "speciesId": 25,
  "abilityId": 9,
  "individualValues": {"HP":12,"ATTACK":20,"DEFENSE":8,"SPECIAL_ATTACK":18,"SPECIAL_DEFENSE":11,"SPEED":25},
  "effortValues": {"HP":0,"ATTACK":0,"DEFENSE":0,"SPECIAL_ATTACK":0,"SPECIAL_DEFENSE":0,"SPEED":0},
  "nature": "JOLLY",
  "gender": "MALE",
  "shiny": false,
  "originalTrainerId": "11111111-1111-4111-8111-111111111111",
  "pokeballId": 4,
  "initialLevel": 5,
  "originLocationId": 1,
  "moveIds": [84]
}
```

Usar `/api/v1/trainers/11111111-1111-4111-8111-111111111111/pokemons` para asignar el ejemplar a la colección de Ash.

`equippedItemId` es opcional y, si está presente, debe ser un entero positivo (se envía su ID numérico de PokéAPI, nunca su nombre). `moveIds` admite de cero a cuatro IDs. Los seis IVs deben estar entre 0 y 31; los EVs, entre 0 y 252 por stat y 510 en total. Nivel: 1 a 100. Naturaleza: una de las 25 constantes del enum; género: `MALE`, `FEMALE` o `GENDERLESS`.

Los IDs externos son enteros de ruta de PokéAPI y pueden consultarse desde sus recursos; nombres de entrada ya no son aceptados. El `originalTrainerId` debe ser uno de los UUID registrados en `trainer`; un ID desconocido se rechaza con `400`. Si un ID externo no existe o la habilidad/movimiento no corresponde al Pokémon, también se rechaza la captura. El ejemplar se asigna automáticamente al equipo activo (hasta seis) o al baúl (hasta 30), en el primer slot libre.

La respuesta exitosa usa `201 Created` e incluye `id` (UUID interno del ejemplar), `speciesId`, `location` y `slot`. `400 Bad Request` indica payload o regla de dominio inválida; `502 Bad Gateway` indica indisponibilidad de PokéAPI.

Ejemplo de respuesta exitosa:

```json
{
  "id": "c5df8e76-261f-46fc-a827-5c12b68e01d0",
  "speciesId": 25,
  "location": "ACTIVE_TEAM",
  "slot": 0
}
```

Ejemplo de error de validación (`400 Bad Request`):

```json
{
  "error": "Unknown species id: 999999"
}
```

El repositorio en memoria y PostgreSQL inicializan el mismo catálogo pequeño de desarrollo. PostgreSQL conserva los entrenadores y el seed usa `ON CONFLICT DO NOTHING`, por lo que reiniciar no duplica filas. En una base existente, los ejemplares anteriores se asignan explícitamente a la colección inicial de Ash; esta migración no infiere propietario desde el OT. No hay todavía endpoint de alta de entrenadores.

> Nota de persistencia: `schema.sql` define el esquema para una base nueva. Una base existente con el esquema anterior requiere migración de columnas textuales a IDs y una FK desde `pokemon.original_trainer_id`; no se debe aplicar conversión automática de nombres sin resolverlos contra los catálogos.
