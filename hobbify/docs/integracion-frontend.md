# Referencia para integrar Hobbify

El frontend React/Vite obtiene los datos públicos y de sesión desde la API. `AppDataContext` centraliza los datos compartidos y Descubrir consulta el endpoint de búsquedas paginado. El [contrato OpenAPI](../openapi.yaml) describe los endpoints disponibles.

## Cuentas y perfil empresarial

- Usa la misma URL de host en ambos servicios durante el desarrollo. El origen permitido por defecto es `http://localhost:5173` y la API está en `http://localhost:8080/api/v1`.
- La cuenta de demostración y el modo empresa del prototipo se derivan de datos locales y de la URL. Al integrar, usa `GET /auth/me` para obtener la identidad y el tipo de cuenta. Las rutas privadas requieren sesión con cookie y las escrituras requieren CSRF. Envía `credentials: 'include'` y renueva el token después del login o logout.
- `GET /empresas/me` entrega el perfil propio. `PUT /empresas/me/presentacion` recibe los tres campos del formulario «Editar página» y conserva los datos de contacto. La respuesta contiene el perfil actualizado con el ID de la empresa.
- `GET /empresas/{id}` devuelve el perfil y sus publicaciones visibles. El prototipo usa el nombre como clave en `/organizadores/:name` y en los seguimientos. El futuro adaptador debe usar el ID empresarial para relacionar publicaciones, perfiles y seguimientos, y usar el nombre solo para mostrarlo.

| Campo del prototipo | Campo de presentación en la API |
| --- | --- |
| `profile.name` | `nombreComercial` |
| `profile.description` | `descripcion` |
| `profile.color` | `colorPrincipal` en hexadecimal, con `#522bb8` como valor de lectura cuando la empresa carece de color guardado |

## Búsquedas y paginación

Usa `GET /api/v1/busquedas` para descubrir publicaciones sin iniciar sesión. Ejemplo:

```text
/api/v1/busquedas?q=ceramica&tipo=taller&ciudad=La%20Paz&page=0&size=9
```

- `q`: busca coincidencias parciales o aproximadas en título, nombre de empresa y etiquetas; también busca texto parcial en la descripción. Tolera errores pequeños a partir de tres caracteres mediante `pg_trgm` (similitud mínima de 0,5). Prioriza la similitud; luego destacadas, fecha de publicación e ID descendentes.
- `nombre`: limita la coincidencia parcial o aproximada al título de la publicación.
- `etiquetas`: nombres de categorías asociadas. Repite el parámetro para exigir varias: `etiquetas=arte&etiquetas=ceramica`. Cada etiqueta debe encontrar una coincidencia parcial o aproximada. Las categorías existentes actúan como etiquetas; no hace falta crear otra relación.
- Los filtros se combinan: `tipo` (`lugar`, `taller`, `charla`), `categoriaId` (ID exacto), `precio` (`gratis`, `pago`), `ciudad`, `destacada` y `modalidad` (`presencial`, `virtual`, `hibrida`, solo talleres y charlas). La ciudad también consulta la ubicación del evento.
- `page` comienza en **0** y `size` admite **1 a 100**, con valores predeterminados **0 y 9**. Los parámetros inválidos devuelven `400`.
- Los textos ignoran tildes, mayúsculas y espacios en los extremos. `%` y `_` se interpretan literalmente. Solo se devuelven publicaciones en estado `publicada`.

La respuesta contiene `content` (publicaciones con sus categorías), `page`, `size`, `totalElements`, `totalPages`, `first` y `last`. Una página fuera de rango devuelve `content: []` y conserva los totales. Sin resultados, `totalPages` es 0 y `last` es `true`.

```json
{
  "content": [],
  "page": 0,
  "size": 9,
  "totalElements": 0,
  "totalPages": 0,
  "first": true,
  "last": true
}
```

Lee `content` para renderizar las tarjetas y usa `last` para deshabilitar el botón siguiente. Al cambiar filtros, vuelve a `page=0`. El catálogo anterior `GET /api/v1/publicaciones` conserva su respuesta en lista y ahora también busca por similitud en etiquetas; para paginar, utiliza `/busquedas`.

## Correspondencia con las pantallas del prototipo

| Pantalla o acción | Correspondencia para el backend |
| --- | --- |
| Publicar o editar un plan | El formulario usa `title`, `description`, `type`, `category`, `date`, `place`, `capacity` y `price`. Mapear a los datos comunes de la publicación y al detalle de su tipo. El servidor obtiene el organizador de la sesión. |
| Tipos y fechas | El backlog y V1 reconocen lugares, talleres y charlas. El prototipo también muestra `Evento` y `Experiencia`, y su formulario deja fuera `Lugar`. Acordar la clasificación antes de exponer esos valores. El formulario tiene una fecha de calendario y V1 requiere inicio con hora y zona para talleres y charlas. |
| Descubrir y filtrar | La ruta usa `q`, `cat`, `type` y `price`. El prototipo selecciona una categoría por plan. V1 admite varias etiquetas y el selector puede enviar una sola por ID mientras la pantalla siga con selección única. |
| Ficha y cupos | La ficha necesita el ID de la publicación, el ID de la empresa y el cupo disponible. Usar los conteos del servidor al integrar, para evitar sumar dos veces las inscripciones cuando el contexto cargue los datos reales. |
| Inscribirse y Mis entradas | El formulario de demostración pide nombre y correo. La inscripción real se asocia a la cuenta autenticada y el servidor comprueba apertura, duplicados y cupos. La pantalla puede mostrar el título, la fecha o el horario y el estado devuelto. |
| Inscritos y Excel | La tabla muestra nombre, correo y estado. La API debe agregar fecha de inscripción y aplicar el alcance empresarial previsto en el backlog. La descarga debe incluir todos los registros que correspondan al alcance elegido. |
| Favoritos, seguidos, intereses y métricas | El contexto usa IDs para favoritos, nombres de organizaciones para seguidos y etiquetas visibles para intereses. Usar IDs persistentes para las tres relaciones. El servidor calcula las métricas y la unicidad de las visitas. |
| Precios | El prototipo muestra precios en Bs y simula reservas. El flujo de cobro corresponde a la ampliación y se integrará con la pasarela de terceros. |

## Catálogo de desarrollo con 20 planes

Ejecuta `seed-eventos.sql` sobre una base de desarrollo con las empresas `Taller Barro Vivo` y `Club Lente Sur` y las categorías `cerámica` y `fotografía urbana` ya cargadas. Completa el catálogo hasta 20 publicaciones sin reemplazar las existentes y admite ejecuciones repetidas. Descubrir solicita 9 resultados por página: 9 en la primera, 9 en la segunda y 2 en la tercera. La URL del frontend numera desde `page=1`; la API numera desde `page=0`.
