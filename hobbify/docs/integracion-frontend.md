# Referencia para integrar Hobbify

El frontend React/Vite obtiene los datos públicos y de sesión desde la API. `AppDataContext` centraliza los datos compartidos y Descubrir consulta el endpoint de búsquedas paginado. El [contrato OpenAPI](../openapi.yaml) describe los endpoints disponibles.

## Cuentas y perfil empresarial

- Usa la misma URL de host en ambos servicios durante el desarrollo. El origen permitido por defecto es `http://localhost:5173` y la API está en `http://localhost:8080/api/v1`.
- La identidad y el rol se obtienen del servidor. Usa `GET /auth/me` para obtener la identidad y el tipo de cuenta. Las rutas privadas requieren sesión con cookie y las escrituras requieren CSRF. Envía `credentials: 'include'` y renueva el token después del login o logout.
- `GET /empresas/me` entrega el perfil propio. `PUT /empresas/me/presentacion` recibe los tres campos del formulario «Editar página» y conserva los datos de contacto. La respuesta contiene el perfil actualizado con el ID de la empresa.
- `GET /empresas/{id}` devuelve el perfil y los detalles completos de sus publicaciones publicadas, incluidas categorías, precio, fechas y ubicación. La ruta `/organizadores/:name` recibe el ID empresarial. No requiere sesión.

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

## Consulta pública y gestión privada

Inicio, catálogo, búsqueda, fichas y perfiles de empresa se pueden visitar sin cuenta. Las acciones privadas y el panel siguen requiriendo sesión.

- `GET /publicaciones/{id}` solo entrega publicaciones publicadas; borradores y archivadas devuelven `404`.
- `GET /publicaciones/mias/{id}` entrega cualquier estado exclusivamente a la empresa propietaria; cuenta personal: `403`, otra empresa: `404`.
- `GET /publicaciones/mias` devuelve exclusivamente publicaciones de la empresa de la sesión. Usa `publicadaEn` para la fecha de publicación y `inscripcion` para apertura; `inicioEn` es la fecha de actividad.
- El formulario admite `lugar`, `taller` y `charla`. Para lugares pide ciudad y dirección; para actividades, inicio, modalidad y ubicación o enlace según modalidad. El fin, si se indica, debe ser posterior al inicio.
- Los tres tipos admiten `inscripcion`: `abierta`, `cerrada` o `no_aplica`, y cupo máximo opcional. Los lugares también admiten registro gratuito. Las etiquetas se eligen del catálogo común, sin duplicados, y se muestran todas en la ficha.
- `POST /inscripciones` conserva la identidad de la sesión, apertura, precio y cupo del servidor. El duplicado devuelve `409`; el frontend vuelve a consultar la inscripción existente y muestra su estado, sin crear otro registro.
- El MVP confirma inscripciones gratuitas. El modelo conserva los datos de precio para publicaciones de pago, pero la interfaz informa que el pago no está disponible y no simula un cobro.
- Inscritos y XLSX mantienen la verificación de empresa activa y propiedad; el listado muestra nombre, correo, fecha y estado.

La matriz de aceptación y las verificaciones están en [Sprints 1 y 2](sprints-1-2-aceptacion.md).

## Catálogo de desarrollo con 20 planes

Ejecuta `seed-eventos.sql` sobre una base de desarrollo con las empresas `Taller Barro Vivo` y `Club Lente Sur` y las categorías `cerámica` y `fotografía urbana` ya cargadas. Completa el catálogo hasta 20 publicaciones sin reemplazar las existentes y admite ejecuciones repetidas. Descubrir solicita 9 resultados por página: 9 en la primera, 9 en la segunda y 2 en la tercera. La URL del frontend numera desde `page=1`; la API numera desde `page=0`.
