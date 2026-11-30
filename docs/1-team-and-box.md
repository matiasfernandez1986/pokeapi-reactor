# Consultar Equipo Activo y Baúl

Ambos endpoints son `GET`, no reciben body e incluyen el UUID del entrenador en la ruta. Las respuestas son arreglos JSON limitados a la colección indicada; si no hay ejemplares en la ubicación, se devuelve `[]`.

El trainerId selecciona la colección, pero no autentica al cliente. La autorización basada en una identidad OIDC/JWT queda fuera del alcance actual y sería necesaria antes de exponer la API en producción.

## Equipo Activo

```bash
curl -i http://localhost:8080/api/v1/trainers/11111111-1111-4111-8111-111111111111/pokemons/team
```

Cada ejemplar incluye su identidad y ubicación junto con información actual de especie consultada a PokéAPI: nombre, tipos, stats base y sprite frontal por defecto.

```json
[
  {
    "id": "c5df8e76-261f-46fc-a827-5c12b68e01d0",
    "speciesId": 25,
    "location": "ACTIVE_TEAM",
    "slot": 0,
    "speciesName": "pikachu",
    "types": ["electric"],
    "baseStats": {
      "HP": 35,
      "ATTACK": 55,
      "DEFENSE": 40,
      "SPECIAL_ATTACK": 50,
      "SPECIAL_DEFENSE": 50,
      "SPEED": 90
    },
    "sprite": "https://raw.githubusercontent.com/PokeAPI/sprites/master/sprites/pokemon/25.png"
  }
]
```

Los datos de especie pertenecen al summary de lectura y no se agregan al ejemplar persistido. Si PokéAPI falla o no devuelve la especie requerida, falla la consulta completa del equipo.

## Baúl

```bash
curl -i http://localhost:8080/api/v1/trainers/11111111-1111-4111-8111-111111111111/pokemons/box
```

El Baúl devuelve los ejemplares asignados a `BOX`, ordenados por slot. En esta consulta se devuelven los campos de lista del ejemplar sin llamar a PokéAPI.

```json
[
  {
    "id": "a83e39ca-236a-4db1-8a1d-3a72e7f8d29b",
    "speciesId": 133,
    "location": "BOX",
    "slot": 0
  }
]
```

Respuesta de ejemplo cuando la ubicación está vacía:

```json
[]
```
