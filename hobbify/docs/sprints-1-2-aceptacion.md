# Aceptación de Sprints 1 y 2

Referencia funcional: `Product Backlog.docx`, historias y tablas «Sprint Backlog 1» y «Sprint Backlog 2». Alcance: 12 historias, 58 puntos. No se incluyen las historias complementarias del Sprint 3 ni una integración de pagos.

| HU | Sprint | Criterios cubiertos | Comprobación |
| --- | --- | --- | --- |
| HU-02 | 1 | Registro personal/empresa, login y recuperación de sesión; gestión por rol, datos por propietario, borradores privados, reseñas de archivadas ocultas y logout real. | API: registro/login por ambos roles, credenciales/validación/duplicados, CSRF y aislamiento. Navegador: registro de ambos roles, panel empresarial, sesión tras recarga, restricción de rol, cierre y retorno al plan. |
| HU-11 | 1 | Login empresarial abre panel con accesos a creación, publicaciones propias y perfil. | Recorrido de registro y panel empresarial. |
| HU-12 | 1 | Guardado de nombre, descripción y todos los contactos; ficha enlaza al perfil público con publicaciones visibles. | API de perfil/propiedad. Recorrido de edición y consulta anónima de perfil, Instagram/Facebook y publicaciones, sin borradores. |
| HU-13 | 1 | Formulario por lugar/taller/charla, validación de fechas y ubicación/modalidad, configuración de inscripción y asociación con la empresa de sesión. | API parametrizada de tres tipos, errores de datos y lugar ajeno; navegador: lugar, taller presencial, charla virtual y borrador. |
| HU-14 | 1 | Selección múltiple del catálogo sin duplicados; todas las etiquetas guardadas aparecen en la ficha. | API devuelve dos etiquetas aunque reciba una repetida; navegador crea y consulta ambas. |
| HU-03 | 2 | Catálogo público por tipo, tarjetas con resumen/enlace y mensaje vacío. | Suite de búsqueda por tipo y recorrido de los tres catálogos vacíos; catálogo con publicaciones reales. |
| HU-04 | 2 | Ficha pública con título, descripción, empresa, todas las etiquetas, ubicación/modalidad, inicio/fin u horario, inscripción y costo. | Detalles de API por tres tipos y dirección de lugar vinculado; navegador consulta lugar, horario, etiquetas, apertura y enlace al perfil. |
| HU-05 | 2 | Búsqueda en título/descripción; texto combinado con tipo y varias etiquetas; limpieza y recuperación de resultados vacíos. | Suite de búsqueda existente, caso específico de descripción y etiquetas; recorrido de búsqueda con filtros conservados en URL. |
| HU-01 | 2 | Inicio explica el servicio, ofrece accesos visibles a tres tipos y buscador, sin exigir cuenta. | Recorrido público de inicio y tres catálogos; comprobación móvil sin desbordamiento. |
| HU-15 | 2 | Listado exclusivo de la empresa con título, tipo, fecha de publicación, estado de inscripción y enlaces a ficha/gestión. | API de aislamiento y datos; navegador verifica fecha de publicación, «Sin publicar», apertura y vista privada de borrador. |
| HU-07 | 2 | Inscripción gratuita con sesión, apertura y cupo; lugares incluidos; acción cerrada deshabilitada, registro único y estado existente. | API por tres tipos, duplicados, cierre/no aplica y cupo; navegador inscribe en lugar y conserva estado después de recargar. |
| HU-17 | 2 | Desde Mis publicaciones se abre lista de nombre, correo, fecha y estado; solo propietario; estado vacío explícito. | Suite de inscritos existente y caso de lugar; navegador consulta participante y lista vacía, rechaza cuenta personal y empresa ajena. |

## Verificación del backend

`Sprint12AcceptanceTests` contiene 23 casos de aceptación. Las suites anteriores agregan 32: arranque/migraciones (1), búsqueda (23) e inscritos/Excel (8).

Ejecutar sobre PostgreSQL **de pruebas vacío**, sin datos de desarrollo, con las extensiones de las migraciones disponibles:

```sh
cd hobbify
sh ./mvnw -o clean test \
  -Dspring.datasource.url=jdbc:postgresql://localhost:5432/hobbify_pruebas \
  -Dspring.datasource.username=USUARIO_DE_PRUEBAS \
  -Dspring.datasource.password=CLAVE_DE_PRUEBAS
```

Omitir `-o` en una instalación que todavía necesita resolver dependencias. Los casos de búsqueda hacen afirmaciones sobre el catálogo total y requieren una base aislada. Las fixtures se limpian o revierten al terminar.

## Verificación del frontend

El repositorio frontend incluye `tests/sprint12.e2e.cjs`, con 15 recorridos en navegador que consumen la API real. Requiere Playwright y Chromium o Chrome instalado. El runner acepta `PLAYWRIGHT_MODULE_PATH` para usar una instalación externa de Playwright, sin agregar dependencias al producto.

```sh
npm run build
npm test
E2E_ALLOW_WRITES=1 E2E_BASE_URL=http://localhost:5177 \
  E2E_API_URL=http://localhost:8087/api/v1 \
  E2E_BROWSER_CHANNEL=chrome npm run test:e2e
```

Para esos recorridos, arrancar el backend en 8087 y el frontend en 5177 (`VITE_API_URL=http://localhost:8087/api/v1`). Configurar `HOBBIFY_FRONTEND_ORIGINS=http://localhost:5177`. Ambos servicios deben usar el host `localhost` para compartir la cookie. Preparar una base temporal distinta de la de pruebas Java, con migraciones aplicadas y solamente estas etiquetas:

```sql
INSERT INTO public.categorias(nombre) VALUES ('Arte'), ('Comunidad');
```

El runner crea empresas, una cuenta personal y publicaciones. `E2E_ALLOW_WRITES=1` es obligatorio; ejecutarlo únicamente contra una base desechable. Requiere catálogo inicialmente vacío. `E2E_OUTPUT_DIR` permite elegir la carpeta de capturas; por defecto usa `/private/tmp/hobbify-hu12-e2e`. Las capturas y datos de ejecución no se versionan.

## Contratos y límites del alcance

- Detalle público: `GET /publicaciones/{id}`, solo estado `publicada`; el resto devuelve 404.
- Detalle propio: `GET /publicaciones/mias/{id}`, empresa propietaria, incluido borrador/archivada.
- El perfil público devuelve detalles completos de sus publicaciones; conserva los campos anteriores y agrega los necesarios para las tarjetas.
- No se requieren migraciones nuevas: V1 ya admite inscripciones de lugares y múltiples categorías.
- Las publicaciones con precio muestran el importe y la moneda; el MVP no simula ni confirma pagos.
- Las estimaciones y la planificación del Word no se modifican. Esta matriz registra implementación y comprobaciones técnicas; la aceptación del incremento por el equipo mantiene su proceso habitual.

## Resultado de la verificación del 10/12/2026

Backend: 55 pruebas correctas, 0 fallos, 0 errores y 0 omitidas en PostgreSQL aislado. Frontend: compilación correcta, 4 pruebas HTTP correctas y 15 recorridos de aceptación en Chrome sin errores de ejecución del navegador. Se inspeccionaron las capturas de inicio móvil, ficha de lugar inscrito, perfil público y listado de inscritos. Las bases y los servicios temporales se eliminaron o detuvieron al finalizar.
