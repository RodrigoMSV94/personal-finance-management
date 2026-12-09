# Ejecutar y detener la aplicación en local

Instrucciones para Windows y PowerShell. Necesitas **Java 21** y **Docker Desktop** iniciado.

## Primera vez

Abre PowerShell y entra en la carpeta del proyecto:

```powershell
cd C:\Users\rodri\Documents\workspace\personal-finance-management
```

Crea el archivo de variables local y arranca PostgreSQL:

```powershell
Copy-Item .env.example .env
docker compose up -d postgres
```

`Copy-Item` solo es necesario la primera vez. La base de datos queda guardada en un volumen de Docker y persiste aunque pares el contenedor.

## Iniciar la aplicación

Con PostgreSQL en marcha, ejecuta desde la carpeta del proyecto:

```powershell
.\mvnw.cmd spring-boot:run
```

Espera a que Spring Boot indique que la aplicación ha iniciado y abre:

- Aplicación: <http://localhost:8080>
- Crear una cuenta: <http://localhost:8080/register>
- Iniciar sesión: <http://localhost:8080/login>

Liquibase aplica las migraciones automáticamente al arrancar. Para utilizar la aplicación, mantén abierta esta ventana de PowerShell.

## Cerrar la aplicación

En la ventana donde se está ejecutando, pulsa **Ctrl+C**. Esto detiene la aplicación, pero deja PostgreSQL encendido.

Para detener también PostgreSQL:

```powershell
docker compose stop postgres
```

Los datos siguen guardados. La próxima vez, inicia PostgreSQL y la aplicación con:

```powershell
cd C:\Users\rodri\Documents\workspace\personal-finance-management
docker compose up -d postgres
.\mvnw.cmd spring-boot:run
```

Para detener los servicios de Compose sin borrar la base de datos también puedes usar:

```powershell
docker compose down
```

**No uses `docker compose down -v` para detener el proyecto:** la opción `-v` elimina el volumen y borra los datos locales de PostgreSQL.

## Configuración de la base de datos

La configuración predeterminada de desarrollo coincide con `.env.example`: PostgreSQL está en `localhost:5434`, la base de datos se llama `personal_finance` y las credenciales de ejemplo son `finance_app` / `change-me-locally`.

Si modificas usuario o contraseña en `.env`, `docker compose` los utilizará para PostgreSQL, pero PowerShell no carga ese archivo automáticamente para la aplicación. Define las variables en la misma ventana antes de arrancarla, por ejemplo:

```powershell
$env:SPRING_DATASOURCE_USERNAME = "finance_app"
$env:SPRING_DATASOURCE_PASSWORD = "tu-contraseña-local"
.\mvnw.cmd spring-boot:run
```

No uses las credenciales de ejemplo en un entorno accesible desde Internet.

## Ejecutar las pruebas

Desde la carpeta del proyecto:

```powershell
.\mvnw.cmd verify
```

Las pruebas PostgreSQL de Testcontainers necesitan Docker en ejecución.
