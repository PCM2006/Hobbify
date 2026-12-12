# Hobbify

Hobbify conecta a personas con talleres, lugares de reunión y charlas relacionados con sus intereses.

## Backend local

Necesitas Java 21 y un servidor PostgreSQL con las extensiones `btree_gist`, `pg_trgm` y `unaccent` disponibles. Usa pgAdmin o `psql` para crear una base **vacía** llamada `hobbify`, con tu usuario de desarrollo como propietario. Flyway aplica el esquema en el primer arranque, así que basta con crear la base.

Desde la raíz del repositorio, abre PowerShell y entra al módulo.

```powershell
cd hobbify
```

Desde `hobbify/`, crea tu archivo `.env` junto a `pom.xml`. Si ya tienes un `.env`, edita ese archivo.

```powershell
Copy-Item -LiteralPath example.env -Destination .env
```

Rellena `SPRING_DATASOURCE_USERNAME` y `SPRING_DATASOURCE_PASSWORD` con las credenciales de PostgreSQL de la cuenta propietaria de la base. Ajusta `SPRING_DATASOURCE_URL` si usas otro puerto o nombre de base. Guarda el archivo en UTF-8 con formato `CLAVE=valor`, sin comillas alrededor del valor. Para escribir una barra invertida literal, usa `\\`. Git ignora `.env`.

Arranca el backend desde `hobbify/`.

```powershell
.\run-local.cmd
```

Spring Boot carga `.env` tanto con `.\run-local.cmd` como con `.\mvnw.cmd spring-boot:run`. Si lo ejecutas desde IntelliJ, usa la carpeta `hobbify/` como directorio de trabajo. Las variables de entorno del proceso tienen prioridad sobre los valores del archivo.

En macOS o Linux, desde la raíz del repositorio ejecuta `./hobbify/run-local.sh`. Este script entra al módulo y usa Maven para compilar antes de arrancar.

En IntelliJ, selecciona la configuración compartida **Hobbify local** y ejecútala con Java 21. Esta configuración ejecuta `spring-boot:run` desde el módulo Maven y prepara las clases y las dependencias antes del arranque. Si faltan dependencias en el editor, recarga `hobbify/pom.xml` desde la ventana Maven (**Reload All Maven Projects**).

En Windows, puedes fijar el JDK de Hobbify creando `.mvn/java-home.local` dentro de `hobbify/`. Escribe la ruta absoluta a la carpeta del JDK 21 en una sola línea y sin comillas. Tanto `.\mvnw.cmd` como `.\run-local.cmd` usan esa ruta. Git ignora este archivo local. Comprueba el JDK activo con `.\mvnw.cmd -version`.

El servidor web usa el puerto 8080 por defecto. El mensaje `Started HobbifyApplication` confirma que arrancó y la aplicación sigue ejecutándose en la terminal.

Para ejecutar la prueba de arranque, apunta la configuración a una base de desarrollo o pruebas y ejecuta `.\mvnw.cmd test` desde `hobbify/`.

Las migraciones viven en `hobbify/src/main/resources/db/migration/`. Flyway registra cada versión en `public.flyway_schema_history`. Si ya ejecutaste manualmente el SQL original en otra base, crea una base nueva para esta configuración. Los cambios posteriores del esquema se incorporan mediante nuevas migraciones.

## Arquitectura

El backend usa Spring MVC para exponer la API REST. El frontend se encarga de las vistas y consume las respuestas JSON.

- `controller` recibe las solicitudes HTTP y delega en los servicios.
- `model` contiene las cuentas, los perfiles y los datos que intercambia la aplicación.
- `service` aplica las reglas de negocio y coordina los repositorios.
- `repository` realiza las consultas a PostgreSQL.
- `config` configura la seguridad y el acceso desde frontend.

## Autenticación

El [contrato OpenAPI](hobbify/openapi.yaml) describe el registro de usuarios y empresas, el inicio de sesión, la consulta de la cuenta propia y el cierre de sesión.

1. Solicita `GET /api/v1/auth/csrf` antes del primer POST o PUT. Usa el `headerName` y el `token` de la respuesta como cabecera de esas solicitudes.
2. Registra una cuenta con `POST /api/v1/auth/registro` e inicia sesión con `POST /api/v1/auth/login`. La respuesta incluye el tipo de cuenta (`USUARIO` o `EMPRESA`).
3. Usa `GET /api/v1/auth/me` para recuperar la cuenta de la sesión. Pide un token CSRF nuevo después de iniciar sesión y después de cerrar sesión con `POST /api/v1/auth/logout`.

Desde frontend, envía las peticiones con `credentials: 'include'` para conservar la cookie de sesión. En local usa `localhost` en ambos servicios. Si frontend usa un origen diferente de `http://localhost:5173`, configura `HOBBIFY_FRONTEND_ORIGINS` en `.env` con los orígenes permitidos separados por comas.

## Perfil de empresa

- `GET /api/v1/empresas/me` devuelve los datos del perfil de la empresa autenticada.
- `PUT /api/v1/empresas/me` guarda el nombre comercial, la descripción y los datos públicos de contacto. Envía la cookie de sesión y el token CSRF. Incluye los campos opcionales que quieras conservar, porque omitirlos los limpia.
- `PUT /api/v1/empresas/me/presentacion` guarda solo el nombre comercial, la descripción y el color de portada. Usa la misma sesión y token CSRF.
- `GET /api/v1/empresas/{id}` devuelve `perfil` y `publicaciones` sin exigir inicio de sesión. Usa como `id` el que devuelve el perfil privado. Las publicaciones se listan de la más reciente a la más antigua.

Consulta la [referencia de integración](hobbify/docs/integracion-frontend.md) para ver cómo se corresponden los datos del prototipo con la API y el backlog.

## Búsquedas

La búsqueda pública paginada está en `GET /api/v1/busquedas?tipo=taller&page=0&size=9`. Acepta los tipos `lugar`, `taller` y `charla`, además de filtros por texto, etiquetas, categoría, precio, ciudad y modalidad. Devuelve `content` y los totales de paginación. Consulta el contrato OpenAPI para ver todos los parámetros.

Si al cambiar de rama aparece un `NoSuchMethodError` en `BusquedaService`, detén el backend y ejecuta `sh ./mvnw clean spring-boot:run` desde `hobbify/` (en Windows, `.\mvnw.cmd clean spring-boot:run`). La compilación limpia elimina las clases de ramas anteriores. Si lo ejecutas desde IntelliJ, detén la ejecución antes de limpiar y vuelve a iniciarla después.

## Pruebas en Postman

Arranca el backend e importa la [colección de pruebas](hobbify/postman/Hobbify.postman_collection.json) en Postman. En la colección, comprueba que `baseUrl` apunta al backend local y ejecuta **Run collection** con una iteración y el orden original.

Cada ejecución registra una cuenta personal y una empresa ficticias en la base configurada y edita el perfil de esa empresa. Postman conserva la cookie y la colección renueva el token CSRF. Los estados `400`, `401`, `403` y `409` son resultados esperados en las solicitudes de validación y permisos.

Si la importación se bloquea, puedes ejecutar la misma colección con Newman desde `hobbify/` en otra terminal mientras el backend sigue activo.

```powershell
npx.cmd --yes newman@6.2.3 run .\postman\Hobbify.postman_collection.json
```

### Exportación de inscritos en Excel

1. Inicia sesión como empresa en Postman y conserva la cookie `JSESSIONID`. Usa el mismo host y puerto para cada solicitud.
2. Consulta `GET {{baseUrl}}/publicaciones/mias` y copia el `id` de una publicación propia. El `baseUrl` de la colección ya incluye `/api/v1`.
3. Para descargar por publicación, usa `GET {{baseUrl}}/empresas/me/publicaciones/12/inscritos.xlsx`, reemplazando `12` por el ID que copiaste. Para descargar el consolidado, usa `GET {{baseUrl}}/empresas/me/publicaciones/inscritos.xlsx`.
4. Envía cada `GET` con **Send and Download** y abre el `.xlsx`. El archivo debe incluir una fila por inscripción con la publicación, el nombre, el correo, la fecha y el estado. Si todavía no hay inscritos, verás solo los encabezados.

Para probar con datos, inscríbete en un taller gratuito desde otra sesión con una cuenta personal y vuelve a descargar con la sesión de empresa. Una empresa distinta recibe `404` si intenta exportar esa publicación. Las descargas `GET` usan la cookie de sesión.

## Inscritos y Excel en el panel de empresa

En **Gestiona tus eventos**, usa **Ver inscritos** para consultar nombre, correo, fecha de inscripción y estado. La lista incluye las inscripciones confirmadas, pendientes de pago y canceladas. Las fechas se muestran en hora de Bolivia. **Exportar a Excel** descarga todas las inscripciones de esa publicación; **Exportar todos los inscritos a Excel** descarga las de todas las publicaciones de la empresa. Incluso sin inscripciones se genera un archivo con encabezados.

El frontend envía la cookie de sesión tanto al consultar como al descargar. El backend comprueba que la cuenta sea una empresa activa y que la publicación le pertenezca. Las cuentas personales reciben `403` y las publicaciones ajenas o inexistentes devuelven `404`.

Una empresa no puede inscribirse en sus propias publicaciones: el backend devuelve `403` sin crear la inscripción y la ficha deshabilita el botón con el mensaje «No puedes inscribirte en tu propia publicación». Puede inscribirse en talleres de otras empresas.

- Lista: `GET /api/v1/empresas/me/publicaciones/{id}/inscritos`.
- Excel de una publicación: `GET /api/v1/empresas/me/publicaciones/{id}/inscritos.xlsx`.
- Excel de toda la empresa: `GET /api/v1/empresas/me/publicaciones/inscritos.xlsx`.

Después de incorporar estos cambios, reinicia el backend para cargar los endpoints y Apache POI. No requiere migraciones adicionales de base de datos.

## HTTPS

Para que otro integrante lo instale en su computadora, sigue la [guía de HTTPS para el equipo](hobbify/docs/GUIA_HTTPS_EQUIPO.md), con pasos para Windows, macOS, Linux y Firefox.

La rama `feat/certificado` incorpora HTTPS local en `https://localhost:8443` y configuración para publicar con dominio. Consulta [instalación, confianza del certificado y pruebas](hobbify/docs/https.md). El arranque HTTP habitual se conserva sin el perfil `proxy`.
