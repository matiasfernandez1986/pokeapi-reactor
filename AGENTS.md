# Instrucciones para agentes

## Límites de arquitectura

- Mantener el dominio en `com.betwarrior.pokemon.domain` y libre de dependencias de Spring, HTTP y `skaro.pokeapi`.
- No modificar el paquete legado `skaro.pokeapi`. Traducir sus recursos y errores en `infrastructure` a modelos propios.
- Mantener los casos de uso reactivos y no bloqueantes; no usar `.block()` en código de producción.
- Hacer que memoria y PostgreSQL respeten las mismas reglas de negocio y aislamiento por entrenador.
- Conservar invariantes de genética, origen, objeto y slot. La evolución es opcional y, si se implementa, debe preservar lo exigido en `PLAN.md`.

## Cambios y cierre

- Mantener los cambios acotados al comportamiento solicitado y su documentación.
- Para cambios funcionales, agregar pruebas significativas de dominio/caso de uso, persistencia y HTTP donde correspondan.
- El criterio de cierre del proyecto exige al menos 90% de cobertura en las clases alcanzadas y ejecución con Java 11.
- No marcar como implementada una función, prueba, publicación o validación que no se haya realizado.

## Fuentes de estado y diseño

- `PLAN.md` contiene el alcance acordado, los criterios de salida y el estado de cada slice.
- `BITACORA.md` contiene el historial de decisiones, iteraciones y verificaciones.
- `README.md` es la guía de uso y mantenimiento para quienes reciben el proyecto.
