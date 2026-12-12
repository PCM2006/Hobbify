# Verificación de HTTPS y criterios de aceptación

Fecha: 12 de diciembre de 2026, America/La_Paz. Ramas: `feat/certificado` en ambos repositorios. Alcance: HU-01 a HU-18 del backlog; HU-19/HU-20 (pasarela y pago) están expresamente fuera del MVP y no se consideran implementadas ni verificadas.

## Resultado

- Backend: **61 pruebas, 0 fallos, 0 errores y 0 omitidas**.
- Frontend: **8 pruebas unitarias correctas**, compilación de producción correcta.
- Chrome + backend real por HTTPS: **31 recorridos correctos** (15 de Sprint 1/2, 7 de HU06/HU08 y 9 de HTTPS/HU09/HU10/HU16/HU18).
- Repetición final con CA local instalada: **sin `ignoreHTTPSErrors`, sin `E2E_LOCAL_CA_FILE` y sin desactivar la validación TLS**. Node recibió su CA mediante `NODE_EXTRA_CA_CERTS`; Chrome utilizó la confianza de macOS.
- Certificado: cadena completa verificada con `security verify-cert`, hostname `localhost`, vigencia y conexión TLS comprobados; `curl` conecta sin `--insecure` ni CA adicional después de instalar la confianza.
- Redirección 308 desde `http://localhost:8081`, conservando ruta y parámetros, hacia `https://localhost:8443`.
- Cookies reales de sesión con `Secure`, `HttpOnly`, `SameSite=Lax`; cambio de identificador al autenticar; logout invalida la sesión. CSRF y rechazo de origen ajeno comprobados.
- Sin errores de ejecución del navegador ni contenido mixto. Las peticiones de la API en los recorridos HTTPS mantuvieron el mismo origen. Las rutas privadas y públicas admiten carga directa y recarga.

Estos resultados acreditan los criterios enumerados y las condiciones probadas; no sustituyen pruebas de carga ni la aceptación del equipo. No se ha desplegado un dominio público.

## Matriz por historia

| HU | Criterios verificados | Evidencia |
| --- | --- | --- |
| 01 Inicio | Explicación del servicio; accesos a talleres, lugares, charlas y búsqueda; navegación anónima y móvil sin desbordamiento. | Sprint12 E2E. |
| 02 Registro/login | Registro de ambos roles; panel correspondiente; sesión tras recarga; validación, duplicados y credenciales incorrectas; permisos, aislamiento y logout. | Sprint12AcceptanceTests + Sprint12 E2E + HTTPS E2E. |
| 03 Catálogo | Cada tipo muestra sus publicaciones, resumen y enlace; mensaje de catálogo vacío. | BusquedaIntegrationTests + Sprint12 E2E. |
| 04 Ficha | Título, descripción, empresa, etiquetas, ubicación/modalidad, fecha/horario, inscripción y costo; enlace al organizador. | Sprint12AcceptanceTests + Sprint12 E2E. |
| 05 Búsqueda | Texto en títulos/descripciones combinado con tipo y varias etiquetas; filtros en URL; limpieza y estado sin coincidencias. | BusquedaIntegrationTests + Sprint12AcceptanceTests + Sprint12 E2E. |
| 06 Recomendaciones | Bloque separado de lugares visibles; prioridad por etiquetas/intereses; alternativa de lugares recientes sin coincidencias. | 4 pruebas unitarias de recomendaciones + 5 recorridos HU06. |
| 07 Inscripción | Registro gratuito con sesión y apertura/cupo; una sola inscripción; estado persistente; cierre/no aplica; rechazo de publicación propia. | Sprint12AcceptanceTests + Sprint12 E2E + HTTPS E2E. |
| 08 Mis inscripciones | Solo las de la cuenta; título, tipo, fecha u horario real, estado, enlace a ficha; vacío con acceso al catálogo. | InscripcionesDetalleTests + HU06/HU08 E2E. |
| 09 Favoritos | Guardar/quitar desde ficha; unicidad, persistencia tras recarga, listado propio y aislamiento. | HTTPS E2E con comprobaciones UI y API. |
| 10 Seguimiento | Seguir/dejar de seguir desde perfil; persistencia, listado, enlaces a perfiles/publicaciones e independencia entre cuentas. | HTTPS E2E con comprobaciones UI y API. |
| 11 Panel empresa | Login empresarial abre panel con accesos a publicación, publicaciones propias y perfil. | Sprint12 E2E + HTTPS E2E. |
| 12 Perfil empresa | Guardar nombre/presentación y contactos; perfil público expone los datos guardados y publicaciones visibles, sin borradores. | Sprint12AcceptanceTests + Sprint12 E2E. |
| 13 Publicar | Formularios por tipo, campos obligatorios, fechas y modalidad; empresa propietaria; publicación visible en su sección. | Sprint12AcceptanceTests + Sprint12 E2E. |
| 14 Etiquetas | Selección múltiple del catálogo sin duplicados; persistencia y visualización en ficha pública. | Sprint12AcceptanceTests + Sprint12 E2E. |
| 15 Publicaciones propias | Solo las de la empresa; título, tipo, fecha de publicación, ficha y estado de inscripción; vista privada de borradores. | Sprint12AcceptanceTests + Sprint12 E2E. |
| 16 Visitas | Contador inicial cero; abrir ficha pública registra una vez por cuenta o sesión anónima; sesiones distintas de la misma cuenta no duplican; consulta privada/listado/borradores no cuentan. | 4 VisitasAcceptanceTests + HTTPS E2E con navegador anónimo y contador empresarial. |
| 17 Inscritos | Nombre, correo, fecha y estado; listado vacío; solo empresa propietaria, rechazo de cuenta personal/empresa ajena. | InscritosEmpresaTests + Sprint12AcceptanceTests + Sprint12 E2E. |
| 18 Excel | Descarga individual y consolidada; columnas y filas completas; incluye canceladas; vacío con encabezados; permisos; 33 filas por publicación y 66 en consolidado sin truncamiento por página. | InscritosEmpresaTests (9 casos) + 3 descargas reales validadas como XLSX en HTTPS E2E. |

## Cambios y compatibilidad

HTTPS se añade en Caddy y en un perfil de Spring (`proxy`), con la API por el mismo origen. No hay migraciones nuevas. El desarrollo HTTP conserva su configuración sin ese perfil. La instalación local usa HTTPS 8443, redirección HTTP 8081 y backend 8088 para dejar libres 5173 y 8080 del entorno anterior.

Se conservaron en la rama nueva los ajustes locales existentes de HU06/HU08: recomendaciones, nombre/listado de Inscripciones y horario del lugar en la API. No se modificaron sus archivos originales. La verificación encontró HU16 incompleta y se añadió registro idempotente usando la tabla y los índices existentes, hash SHA-256 del identificador de sesión anónima y contador en el listado empresarial. No se almacena el identificador de sesión en claro.

`main` conserva sus referencias iniciales: backend `b2d107a`, frontend `3deab1c`. Tampoco se alteraron las otras ramas ni sus cambios sin guardar.

## Aislamiento y evidencia

Las suites Java y E2E usaron dos bases distintas dentro de una instancia PostgreSQL temporal exclusiva en 127.0.0.1:5547. Las pruebas que crean usuarios, publicaciones o inscripciones no se ejecutaron contra la base habitual. Antes de conectar el servicio final a esa base se compararon versiones y checksums de Flyway: idénticos a los del entorno probado. El arranque final no necesitó migraciones.

Los logs y capturas de la ejecución final se conservan localmente, fuera de Git:

- [61 pruebas Java](../../.local/https/evidence/backend-tests-final.log).
- [15 recorridos Sprint 1/2](../../.local/https/evidence/trusted-sprint12.log).
- [7 recorridos HU06/HU08](../../.local/https/evidence/trusted-hu68.log).
- [9 recorridos HTTPS](../../.local/https/evidence/trusted-https.log).
- [Vista móvil](../../.local/https/evidence/trusted-sprint12/inicio-movil.png).
- [Inscritos](../../.local/https/evidence/trusted-sprint12/inscritos.png).
- [Visitantes únicos](../../.local/https/evidence/trusted-https/visitas-unicas.png).
- [Excel individual](../../.local/https/evidence/trusted-https/individual.xlsx), [consolidado](../../.local/https/evidence/trusted-https/consolidado.xlsx) y [vacío](../../.local/https/evidence/trusted-https/vacio.xlsx).

Instalación, comandos de arranque, CA y publicación futura: [https.md](https.md).

## Desarrollo por HTTPS con Vite

`npm run dev` ahora sirve **https://localhost:5173** directamente, con la API por el mismo origen y recarga automática por WSS. Se verificaron 8 pruebas unitarias, la compilación de producción, los 9 recorridos de `https-flows.e2e.cjs` sobre Vite y una base desechable, cookies Secure/HttpOnly/SameSite, rechazo de origen ajeno y bloqueo de las claves privadas por HTTPS y por el modo HTTP opcional. Chrome comprobó el certificado sin excepciones de TLS. La autoridad local existente se reutiliza; Firefox requiere confiar en ella por separado.

La prueba de desarrollo detectó la creación de dos sesiones anónimas en cargas simultáneas de React StrictMode. La primera carga de ficha pública ahora espera una única obtención compartida de sesión/CSRF. Los recorridos comprobaron que las visitas de una sesión anónima no se duplican tras la carga y la recarga. Las descargas Excel individual, consolidada y vacía también pasaron; su espera en el runner admite la generación en frío.

El log de esta ejecución está en `.local/https/evidence/dev-https-e2e.log`, fuera de Git. Las pruebas E2E utilizaron únicamente la base `hobbify_dev_https_20261212` de la instancia temporal, no la base habitual.
