# Ejecutar y detener la aplicación en local

Guía para Windows y PowerShell con PostgreSQL local mediante Docker Compose. Necesitas **Java 21** y **Docker Desktop** iniciado. PostgreSQL guarda los datos en un volumen de Docker para que tus registros de prueba sigan disponibles después de cerrar la aplicación o parar la base de datos.

## Primera vez

Abre PowerShell en la carpeta del proyecto:

```powershell
cd C:\Users\rodri\Documents\workspace\personal-finance-management
```

Si todavía no existe `.env`, créalo desde el ejemplo e inicia PostgreSQL:

```powershell
if (-not (Test-Path .env)) { Copy-Item .env.example .env }
docker compose up -d postgres
docker compose ps
```

La configuración local usa la base `personal_finance`, el usuario `finance_app` y el puerto `5434`. Copia `.env.example` a `.env` y establece una contraseña local única en `POSTGRES_PASSWORD` y `SPRING_DATASOURCE_PASSWORD`. Docker Compose enlaza el puerto únicamente a `127.0.0.1`.

## Iniciar la aplicación

Con PostgreSQL en marcha, ejecuta:

```powershell
.\mvnw.cmd spring-boot:run
```

No actives el perfil `h2`: el comando anterior utiliza PostgreSQL. Liquibase crea o actualiza el esquema al iniciar. Mantén abierta la ventana de PowerShell y visita <http://localhost:8080/register> para crear tu usuario; después inicia sesión en <http://localhost:8080/login>.

## Cerrar y volver a iniciar

Para cerrar la aplicación, pulsa **Ctrl+C** en la ventana donde se está ejecutando. Esto no detiene ni borra PostgreSQL.

Para detener PostgreSQL sin borrar tus datos:

```powershell
docker compose stop postgres
```

La siguiente vez, desde la carpeta del proyecto:

```powershell
docker compose up -d postgres
.\mvnw.cmd spring-boot:run
```

`docker compose down` también conserva el volumen. **No uses `docker compose down -v`** si quieres conservar los datos: `-v` elimina el volumen y la base de datos de pruebas.

## Credenciales y conexión

Los valores iniciales están en `.env.example`. Puedes cambiarlos antes de crear la base de datos. Si ya existe el volumen, cambiar `POSTGRES_USER` o `POSTGRES_PASSWORD` en `.env` no modifica automáticamente las credenciales de la base ya inicializada.

Si cambias las credenciales o la URL, configura también las variables para la aplicación en la misma ventana de PowerShell:

```powershell
$env:SPRING_DATASOURCE_URL = "jdbc:postgresql://localhost:5434/personal_finance"
$env:SPRING_DATASOURCE_USERNAME = "finance_app"
$env:SPRING_DATASOURCE_PASSWORD = "tu-contraseña-local"
.\mvnw.cmd spring-boot:run
```

La aplicación se conecta a `localhost:5434`; el contenedor PostgreSQL escucha internamente en el puerto `5432`.

## Alternativa sin Docker

Si tienes PostgreSQL instalado directamente en Windows, crea una base y usuario locales y establece `SPRING_DATASOURCE_URL`, `SPRING_DATASOURCE_USERNAME` y `SPRING_DATASOURCE_PASSWORD` con tus valores antes de ejecutar `.\mvnw.cmd spring-boot:run`.

Para pruebas rápidas también está disponible el perfil H2, que es independiente de PostgreSQL:

```powershell
.\mvnw.cmd spring-boot:run "-Dspring-boot.run.profiles=h2"
```

## Ejecutar las pruebas

```powershell
.\mvnw.cmd verify
```

Las pruebas de integración PostgreSQL con Testcontainers requieren Docker en ejecución.
