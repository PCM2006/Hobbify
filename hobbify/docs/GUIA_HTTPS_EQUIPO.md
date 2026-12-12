# Hobbify: ejecutar el proyecto con HTTPS en otra computadora

Esta guía permite que cada integrante ejecute Hobbify en **su propia computadora**, con `npm run dev` y **https://localhost:5173**. `localhost` se refiere al equipo donde se abre el navegador.

Cada equipo genera su propia autoridad certificadora local (CA) y sus certificados. Descargar el código no instala esa confianza en el navegador: el propietario de cada computadora debe autorizarla una vez. No hay que copiar la autoridad ni las claves privadas de Irene.

## 0. Antes de compartir el código: publicar las ramas

Al preparar esta guía, `feat/certificado` todavía no estaba publicada en ninguno de los dos repositorios. Quien mantiene los repositorios debe subirla antes de que los demás intenten clonarla. Estos comandos se ejecutan en el equipo que ya tiene los cambios:

```sh
git -C /ruta/a/Hobbify push -u origin feat/certificado
git -C /ruta/a/Hobbify-Frontend- push -u origin feat/certificado
```

No hace falta fusionar con `main` para probar HTTPS. Las instrucciones siguientes usan `feat/certificado` en ambos repositorios.

## 1. Preparar herramientas y carpetas

Instala Git, Java/JDK **21**, **Node.js 24 LTS** con npm, PostgreSQL y OpenSSL. PostgreSQL debe disponer de `btree_gist`, `pg_trgm` y `unaccent`; Flyway aplica las migraciones al arrancar.

Comprueba las herramientas en la misma terminal donde ejecutarás el proyecto:

```sh
git --version
java -version
node --version
npm --version
openssl version
node -e "require('node:child_process').execFileSync('openssl',['version'],{stdio:'inherit'})"
```

La última comprobación es importante en Windows: que OpenSSL funcione en una terminal diferente no garantiza que Node lo encuentre. Si no funciona, agrega la carpeta que contiene `openssl.exe` al `PATH` y vuelve a abrir la terminal. También puedes usar Git Bash para el frontend si esa comprobación funciona allí.

Clona los dos repositorios **uno al lado del otro**, conservando estos nombres:

```sh
git clone --branch feat/certificado https://github.com/PCM2006/Hobbify.git Hobbify
git clone --branch feat/certificado https://github.com/AdriBc16/Hobbify-Frontend-.git Hobbify-Frontend-
```

La estructura debe ser:

```text
proyectos/
├── Hobbify/
│   └── hobbify/pom.xml
└── Hobbify-Frontend-/
    └── package.json
```

Si los repositorios ya existen, desde cada uno ejecuta `git fetch origin` y `git switch feat/certificado`. Guarda tus cambios pendientes antes de cambiar de rama. Si Git indica que la rama está ocupada en un worktree, usa ese checkout o libera primero la rama allí cuando no tenga cambios pendientes.

## 2. Configurar PostgreSQL

En pgAdmin o `psql`, crea una base **vacía** llamada `hobbify`, perteneciente a tu usuario de desarrollo.

Dentro de `Hobbify/hobbify`, crea `.env` a partir de `example.env` **solo si todavía no existe**:

macOS/Linux:

```sh
cp example.env .env
```

Windows PowerShell:

```powershell
Copy-Item example.env .env
```

Edita `.env` con tus propias credenciales, sin subirlo a Git:

```dotenv
SPRING_DATASOURCE_URL=jdbc:postgresql://localhost:5432/hobbify
SPRING_DATASOURCE_USERNAME=tu_usuario
SPRING_DATASOURCE_PASSWORD=tu_clave
HOBBIFY_FRONTEND_ORIGINS=https://localhost:5173,https://localhost:8443
```

Si tu PostgreSQL usa otro puerto, cambia la URL. No copies las contraseñas de otra persona. El usuario debe tener permisos para las migraciones y extensiones requeridas.

## 3. Generar la autoridad local: una sola vez

Primero prepara la compilación inicial del frontend, desde `Hobbify-Frontend-`:

```sh
npm ci
npm run build:https
```

La compilación inicial permite arrancar Caddy para crear la CA. Después podrás desarrollar con Vite sin mantener Caddy abierto.

### macOS o Linux

Desde la raíz de `Hobbify`:

```sh
sh scripts/install-https.sh
sh scripts/https-local.sh
```

Espera a que Caddy indique que obtuvo el certificado de `localhost`. En ese momento existirán:

```text
Hobbify/.local/https/data/caddy/pki/authorities/local/root.crt
Hobbify/.local/https/data/caddy/pki/authorities/local/root.key
```

Puedes detener Caddy con `Ctrl+C`. Para generar la CA no hace falta que el backend esté iniciado; la API empezará a responder después del paso 5.

### Windows: PowerShell

El instalador `.sh` actual admite macOS/Linux. En Windows descarga el binario oficial con estos comandos, desde la raíz de `Hobbify`:

```powershell
New-Item -ItemType Directory -Force .local\https\bin | Out-Null
Invoke-WebRequest -Uri 'https://caddyserver.com/api/download?os=windows&arch=amd64&version=v2.11.9' -OutFile '.local\https\bin\caddy.exe'
Unblock-File '.local\https\bin\caddy.exe'
.\.local\https\bin\caddy.exe version
```

Para Windows ARM64 cambia `arch=amd64` por `arch=arm64`. Luego configura las ubicaciones para que la CA se guarde donde la espera el frontend:

```powershell
$env:XDG_DATA_HOME = Join-Path (Get-Location).Path '.local\https\data'
$env:XDG_CONFIG_HOME = Join-Path (Get-Location).Path '.local\https\config'
$env:HOBBIFY_FRONTEND_DIST = (Resolve-Path '..\Hobbify-Frontend-\dist').Path
$env:HOBBIFY_BACKEND = '127.0.0.1:8088'
.\.local\https\bin\caddy.exe run --config .\deploy\https\Caddyfile.local --adapter caddyfile
```

Espera a que se genere el certificado y detén Caddy con `Ctrl+C`. La CA estará en la misma ruta relativa del apartado macOS/Linux. Caddy respeta `XDG_DATA_HOME` para su almacenamiento. [Ubicaciones de Caddy](https://caddyserver.com/docs/conventions#data-directory).

## 4. Confiar en la CA de TU computadora: una sola vez

El archivo que se importa es **`root.crt`**, no `localhost.crt` ni ningún archivo `.key`. Al autorizar esta CA, el equipo o navegador confiará en los certificados que emita. Hazlo únicamente con la CA que acabas de generar para tu entorno.

### macOS: Chrome y Safari

Desde la raíz de `Hobbify`:

```sh
security add-trusted-cert -r trustRoot \
  -k "$HOME/Library/Keychains/login.keychain-db" \
  .local/https/data/caddy/pki/authorities/local/root.crt
```

Autoriza la operación si macOS lo solicita. Cierra completamente el navegador y vuelve a abrirlo.

### Windows: Chrome y Edge

Desde la raíz de `Hobbify`, en PowerShell:

```powershell
certutil.exe -user -addstore Root '.local\https\data\caddy\pki\authorities\local\root.crt'
```

Confirma la instalación cuando Windows muestre la solicitud. `-user` utiliza el almacén del usuario actual. Cierra completamente el navegador y vuelve a abrirlo. [Documentación de certutil](https://learn.microsoft.com/en-us/windows-server/administration/windows-commands/certutil#-addstore).

### Linux: Ubuntu/Debian

Desde la raíz de `Hobbify`:

```sh
sudo cp .local/https/data/caddy/pki/authorities/local/root.crt /usr/local/share/ca-certificates/hobbify-local.crt
sudo update-ca-certificates
```

Otras distribuciones usan un almacén diferente. Chrome/Chromium en Linux puede necesitar además la importación en su gestor de certificados: abre `chrome://settings/certificates`, busca las autoridades/certificados locales de confianza e importa el mismo `root.crt` para identificar sitios web. [Gestión de certificados en Chromium/Linux](https://chromium.googlesource.com/chromium/src.git/+/master/docs/linux/cert_management.md).

### Firefox: si no reconoce la CA del sistema

En cada perfil de Firefox que utilices:

1. Abre **Ajustes → Privacidad y seguridad**.
2. Busca **Certificados → Ver certificados**.
3. En **Autoridades**, pulsa **Importar**.
4. Selecciona `Hobbify/.local/https/data/caddy/pki/authorities/local/root.crt`.
5. Marca la confianza para **identificar sitios web** y confirma.
6. Cierra y vuelve a abrir Firefox.

Firefox puede reconocer las CA instaladas en el sistema; si no ocurre, la importación anterior añade directamente la CA concreta de Hobbify. [Autoridades locales en Firefox](https://support.mozilla.org/en-US/kb/setting-certificate-authorities-firefox).

## 5. Arranque diario: dos terminales

Estos son los pasos habituales después de la instalación inicial.

### Terminal 1: backend HTTPS

macOS/Linux, desde la raíz de `Hobbify`:

```sh
sh hobbify/run-https-local.sh
```

Windows PowerShell, desde la raíz de `Hobbify`:

```powershell
$env:SPRING_PROFILES_ACTIVE = 'proxy'
$env:SERVER_PORT = '8088'
$env:HOBBIFY_FRONTEND_ORIGINS = 'https://localhost:5173,https://localhost:8443'
Set-Location hobbify
.\mvnw.cmd spring-boot:run
```

Espera el mensaje `Started HobbifyApplication` y deja esa terminal abierta. El puerto del backend es **8088**. No hace falta activar TLS dentro de Java: Vite recibe HTTPS y se comunica con Java por loopback en la misma computadora.

### Terminal 2: frontend

Desde `Hobbify-Frontend-`, en una terminal donde Node encuentre OpenSSL:

```sh
npm run dev
```

La terminal debe mostrar:

```text
Local: https://localhost:5173/
```

Abre exactamente **https://localhost:5173**. Al guardar cambios, la página se actualiza automáticamente. No necesitas ejecutar Caddy ni `npm run build:https` en el trabajo diario con Vite.

`npm run dev` genera o reutiliza el certificado de `localhost` firmado por tu CA. Se renueva al arrancar cuando queda menos de un día de sus 30 días de vigencia. La CA se conserva: no hay que volver a importarla en cada arranque.

Para detener frontend o backend, pulsa `Ctrl+C` en su terminal. No arranques dos instancias en el mismo puerto.

## 6. Comprobar que funciona

Abre https://localhost:5173 y verifica:

1. La página carga sin advertencia de certificado.
2. Puedes crear una cuenta, iniciar sesión y recargar manteniendo la sesión.
3. Puedes cerrar sesión y entrar con una cuenta de empresa.
4. Los cambios del frontend se reflejan al guardar.

Para ver el certificado, abre la información de conexión a la izquierda de la dirección del navegador y consulta sus detalles. El certificado del sitio identifica `localhost`; su emisor debe corresponder a la CA local. El navegador puede abreviar el texto de la dirección: consulta la información de conexión para confirmar HTTPS.

Comprobación independiente desde la raíz del backend, sin omitir la validación TLS:

macOS/Linux:

```sh
curl --cacert .local/https/data/caddy/pki/authorities/local/root.crt https://localhost:5173/api/v1/categorias
```

Windows PowerShell:

```powershell
curl.exe --cacert '.local\https\data\caddy\pki\authorities\local\root.crt' 'https://localhost:5173/api/v1/categorias'
```

Debe devolver JSON. Esta comprobación verifica la cadena y el nombre usando la CA indicada; por sí sola no instala la confianza en el navegador.

## Problemas habituales

| Mensaje o síntoma | Qué revisar |
| --- | --- |
| `Remote branch feat/certificado not found` | Aún falta publicar la rama de ese repositorio; revisar el paso 0. |
| `Falta la autoridad local de Hobbify` | Completar el paso 3. Revisar que ambas carpetas sean hermanas y se llamen `Hobbify` y `Hobbify-Frontend-`. |
| `spawnSync openssl ENOENT` | Node no encuentra OpenSSL. Repetir la última comprobación del paso 1 en la terminal del frontend. |
| Advertencia `SEC_ERROR_UNKNOWN_ISSUER` o `ERR_CERT_AUTHORITY_INVALID` | Importar el `root.crt` generado en ESA computadora en el sistema/perfil correctos y reiniciar el navegador. |
| Advertencia de nombre del certificado | Abrir `https://localhost:5173`, no la IP o el nombre de otra computadora. |
| La web carga, pero la API devuelve `502` o no conecta | Arrancar el backend en 8088 y esperar `Started HobbifyApplication`. |
| La API devuelve `403` por origen | Arrancar con el perfil `proxy` y permitir `https://localhost:5173`; reiniciar Java tras cambiar variables. No desactivar CSRF. |
| El puerto está ocupado | Detener la instancia anterior de esa aplicación o usar otro puerto configurando también el origen permitido del backend. |
| Fallo de conexión con PostgreSQL | Revisar que el servicio esté iniciado, que la base exista y que las credenciales de `.env` sean propias y correctas. |
| `ClassNotFoundException: HobbifyApplication` en IntelliJ | Usar el comando Maven del paso 5; si se usa el IDE, sincronizar `hobbify/pom.xml` y recompilar antes de ejecutar. |

## Qué se comparte y qué se conserva localmente

Comparte el código y esta guía. Conserva `.local/` y `.env` fuera de Git. **No envíes `root.key`, `localhost.key` ni una copia de tu carpeta `.local` a tus compañeros.** Cada uno genera sus propios archivos. Si borras tu CA y generas otra, tendrás que confiar en la nueva y regenerar los certificados del frontend.

Esta guía es para desarrollo en cada computadora. Una publicación con dominio y certificado público permite que los visitantes usen HTTPS sin instalar la CA de desarrollo.

## Alcance de la verificación

Se probó generar una CA y un certificado nuevos en carpetas vacías con Node 24; OpenSSL verificó la firma y Node confirmó que el certificado identifica `localhost`. Esa prueba no instaló una nueva CA en el sistema.

El flujo de desarrollo con HTTPS, registro/login, cookies, recarga automática y exportación se comprobó en macOS con Chrome. Los pasos de Windows y Linux están documentados a partir de las herramientas del proyecto y la documentación de sus almacenes de certificados; no se han ejecutado nativamente en esos sistemas desde este entorno. [Versiones LTS de Node.js](https://nodejs.org/en/about/previous-releases).
