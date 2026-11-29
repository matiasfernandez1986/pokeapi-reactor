# Levantar la aplicación con Docker

Este repositorio incluye un `docker-compose.yml` con dos servicios: la aplicación WebFlux y PostgreSQL. Compose
construye la imagen de la aplicación y espera a que PostgreSQL responda al healthcheck antes de iniciarla.

## Requisitos

- Docker Engine con Docker Compose v2 (`docker compose`).
- Acceso a internet al construir la imagen y consultar PokéAPI.

## Iniciar

Desde la raíz del repositorio:

```bash
docker compose up --build
```

La aplicación queda disponible en `http://localhost:8080`. El servicio usa persistencia PostgreSQL (
`app.persistence.mode=postgres`) y carga `schema.sql` al iniciar.

Para detener los servicios:

```bash
docker compose down
```

Para detenerlos y borrar también los datos persistidos de PostgreSQL:

```bash
docker compose down -v
```

## Crear un Pokémon

Los ejemplos de requests y respuestas están en las [guías de API](docs/README.md): [captura](docs/0-capturePokemon.md)
y [consultas de Equipo Activo y Baúl](docs/1-team-and-box.md). Desde otra terminal, ejecuta los `curl` contra la
aplicación.

El servicio PostgreSQL publica el puerto `5432` para inspección o conexiones desde el host. Las credenciales de
desarrollo definidas en Compose son `pokemon` / `pokemon` para la base `pokemon`.
