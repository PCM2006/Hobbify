# HTTPS local y publicación

Las ramas `feat/certificado` de backend y frontend conservan `main`. Las copias aisladas están en `/Users/irenelandivar/.codex/worktrees/certificado/`. También incorporan las mejoras locales existentes de HU-06/HU-08 (recomendaciones, listado de inscripciones y horario), sin modificar sus archivos originales.

## Instalación local

Requiere Java 21, Node, PostgreSQL y las credenciales locales habituales. No se versionan binarios, claves privadas ni certificados. El instalador descarga Caddy 2.11.9 del sitio oficial a `.local/https/bin/`.

En el backend:

```sh
sh scripts/install-https.sh
```

En el frontend hermano:

```sh
npm ci
npm run build:https
```

El modo de producción usa `.env.production` con `VITE_API_URL=/api/v1`. Vite incorpora este valor al compilar: si lo cambias, vuelve a compilar. El modo `npm run dev` usa HTTPS en 5173; `npm run dev:http` mantiene el modo HTTP anterior.

Crea `hobbify/.env` a partir de `hobbify/example.env` y completa las credenciales de tu base. Si ya tienes una configuración local, puedes copiar ese `.env` a este worktree: no se incluye en Git. En una terminal, desde la raíz del backend:

```sh
sh hobbify/run-https-local.sh
```

En otra terminal, también desde la raíz del backend:

```sh
sh scripts/https-local.sh
```

Abre **https://localhost:8443**. `http://localhost:8081` redirige conservando ruta y parámetros. El proxy sirve los archivos compilados y envía `/api/*` a `127.0.0.1:8088`. El puerto HTTP habitual 8080 queda disponible para la copia de desarrollo anterior. `HOBBIFY_BACKEND` y `HOBBIFY_FRONTEND_DIST` permiten cambiar ese destino y la ubicación de `dist` sin editar código. Las rutas de React se pueden abrir directamente o recargar.

El perfil `proxy` limita Spring a loopback, confía únicamente en cabeceras reenviadas desde loopback y marca `JSESSIONID` como `Secure`, conservando `HttpOnly`, `SameSite=Lax` y CSRF. No actives ese perfil para acceder directamente por HTTP. El arranque sin perfil conserva su configuración previa.

## Desarrollo con npm run dev

Después de la instalación inicial de la autoridad local, usa dos terminales:

```sh
# Backend, desde la raíz de Hobbify:
sh hobbify/run-https-local.sh
```

```sh
# Frontend, desde Hobbify-Frontend-:
npm run dev
```

Abre **https://localhost:5173**. Vite sirve HTTPS directamente y recarga los cambios de React al guardar. Sus llamadas a `/api/*` pasan al backend 8088 por loopback; el navegador utiliza un único origen HTTPS. El perfil y el script permiten los orígenes 5173 y 8443. Si el backend estaba arrancado con la configuración anterior, reinícialo para cargar ambos orígenes.

No necesitas ejecutar Caddy ni compilar `dist` para este modo una vez instalada la autoridad. El script del frontend emite un certificado de 30 días para `localhost` usando esa misma autoridad; al arrancar renueva si queda menos de un día. Las claves quedan en `.local/https`, excluidas de Git y del servidor de archivos. La versión compilada en 8443 sigue siendo independiente y usa Caddy.

Para ejecutar las pruebas HTTPS contra Vite en un puerto desechable: `HOBBIFY_DEV_API_TARGET=http://127.0.0.1:8087 npm run dev -- --port 5177`, backend con origen `https://localhost:5177`, base desechable y `E2E_BASE_URL=https://localhost:5177`. Para repetir las pruebas HTTP anteriores, usa `npm run dev:http`.

## Confianza del certificado local

Caddy genera la CA y el certificado de `localhost` dentro de `.local/https/data/caddy/`. La CA local se instaló en el llavero del usuario con autorización explícita. En otro equipo, después de iniciar Caddy, el propietario debe autorizar la instalación de su propia CA. En macOS:

```sh
security add-trusted-cert -r trustRoot \
  -k "$HOME/Library/Keychains/login.keychain-db" \
  .local/https/data/caddy/pki/authorities/local/root.crt
```

Conserva esa carpeta: contiene la clave privada de la CA. No publiques ni compartas sus claves. Caddy renueva los certificados mientras está ejecutándose. La configuración local elimina HSTS de las respuestas para conservar el acceso a los puertos HTTP de desarrollo en `localhost`.

Para verificar la cadena sin cambiar la confianza del sistema:

```sh
curl --cacert .local/https/data/caddy/pki/authorities/local/root.crt \
  https://localhost:8443/api/v1/auth/csrf
```

## Preparado para publicar

El archivo `deploy/https/Caddyfile` sirve frontend y API bajo un mismo dominio y usa certificados públicos automáticos. No contiene `tls internal`. Todavía requiere un dominio real apuntando al servidor, puertos 80/443 accesibles, almacenamiento persistente para los certificados y el proceso de backend en esa misma máquina. No se ha publicado ningún dominio.

Compila el frontend con `npm run build:https`, inicia Spring con el perfil `proxy` y el origen público permitido, y ejecuta Caddy en el servidor con:

```sh
export HOBBIFY_DOMAIN=hobbify.tudominio.com
export HOBBIFY_TLS_EMAIL=administracion@tudominio.com
export HOBBIFY_FRONTEND_DIST=/ruta/absoluta/al/frontend/dist
export HOBBIFY_BACKEND=127.0.0.1:8080
caddy run --config deploy/https/Caddyfile --adapter caddyfile
```

Configura `HOBBIFY_FRONTEND_ORIGINS=https://hobbify.tudominio.com` en el proceso de Spring. El navegador mantiene HTTPS hasta Caddy; Caddy y Spring se comunican dentro de la misma máquina por loopback. Esta configuración no está planteada para enviar HTTP entre servidores distintos. El servicio y su arranque automático se configuran según el sistema del servidor cuando exista ese alojamiento.

## Verificación reproducible

Usa siempre bases desechables. Las pruebas Java de catálogo necesitan una base vacía. Las pruebas de navegador crean cuentas e inscripciones y requieren `E2E_ALLOW_WRITES=1`.

```sh
cd hobbify
sh ./mvnw test \
  -Dspring.datasource.url=jdbc:postgresql://localhost:5432/hobbify_https_java \
  -Dspring.datasource.username=USUARIO_PRUEBAS \
  -Dspring.datasource.password=CLAVE_PRUEBAS
```

Para las pruebas E2E, arranca otra instancia de backend con `SPRING_PROFILES_ACTIVE=proxy`, una base distinta inicialmente vacía y `SERVER_PORT=8087`. Inserta únicamente las etiquetas Arte y Comunidad y ejecuta Caddy con `HOBBIFY_BACKEND=127.0.0.1:8087`. Usa Playwright y Chrome instalados. `PLAYWRIGHT_MODULE_PATH` acepta la ruta de una instalación externa, como en las suites anteriores.

Desde el frontend, con la CA ya instalada y confiable para Chrome:

```sh
export NODE_EXTRA_CA_CERTS=/ruta/al/backend/.local/https/data/caddy/pki/authorities/local/root.crt
export E2E_ALLOW_WRITES=1
export E2E_BASE_URL=https://localhost:8443
export E2E_API_URL=https://localhost:8443/api/v1
export E2E_BROWSER_CHANNEL=chrome
npm test
npm run build:https
npm run test:e2e
npm run test:e2e:hu06-hu08
npm run test:e2e:https
```

Las tres suites se ejecutan en ese orden; la primera requiere catálogo vacío. `NODE_EXTRA_CA_CERTS` añade la CA únicamente a los clientes Node de prueba. No se configura `ignoreHTTPSErrors` cuando se omite `E2E_LOCAL_CA_FILE`, por lo que Chrome debe confiar realmente en el certificado.

En un entorno de pruebas sin CA instalada, `E2E_LOCAL_CA_FILE` ofrece una alternativa limitada exclusivamente a `https://localhost`: primero verifica cadena, hostname y vigencia con Node; luego permite esa CA sin instalar en los contextos desechables de Playwright. Esa alternativa no acredita la confianza del sistema. La comprobación final de esta entrega se ejecutó sin esa opción.

La matriz de aceptación y los resultados están en [certificado-aceptacion.md](certificado-aceptacion.md).

Referencias: [Caddy HTTPS automático](https://caddyserver.com/docs/automatic-https), [Spring detrás de un proxy](https://docs.spring.io/spring-boot/how-to/webserver.html#howto.webserver.use-behind-a-proxy-server).
