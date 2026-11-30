# Consultar el detalle de un ejemplar

```bash
curl -i http://localhost:8080/api/v1/trainers/11111111-1111-4111-8111-111111111111/pokemons/{pokemon-id}
```

La respuesta incluye el propietario (`ownerTrainerId`), toda la información individual persistida: especie e ubicación de almacenamiento, slot, stats base, IVs, EVs, naturaleza, habilidad, género, shiny, movimientos, objeto equipado y metadata de origen (OT, Poké Ball, fecha, nivel inicial y área). No calcula stats finales: el agregado solo conserva el nivel inicial.

`trainerId` en la ruta acota la consulta a una colección, pero no verifica la identidad del solicitante. Para producción, el propietario debe derivarse de una identidad autenticada y autorizarse en el servidor.

Nombre, tipos y sprite son datos de presentación del catálogo de especie. La consulta los resuelve desde la copia local y, si falta, el adaptador puede consultarlos en PokéAPI y guardarlos para lecturas posteriores.

## Degradación del enriquecimiento

La metadata del ejemplar proviene de nuestra persistencia y es la parte autoritativa del detalle. Si falla la consulta remota a PokéAPI cuando hay un miss local, el endpoint responde igualmente con esa metadata y `speciesName`, `types` y `sprite` en `null`. El cliente puede mostrar el detalle y omitir la presentación de especie. Este trade-off prioriza la disponibilidad de los datos propios sobre la completitud de presentación. Los errores de lectura o escritura del catálogo local se propagan; solo los errores remotos se degradan mediante `SpeciesEnrichmentUnavailableException`.

Errores HTTP:

- `400 Bad Request`: el identificador no es un UUID válido.
- `404 Not Found`: no existe un ejemplar con ese identificador.
- `200 OK`: se encontró el ejemplar, aunque el enriquecimiento de especie no esté disponible.
