# Personal Finance Management

Aplicación web para registrar ingresos y gastos personales con privacidad por cuenta, resumen mensual y visualización de datos. El proyecto utiliza Java 21, Spring Boot 3.3.5, Maven, Spring MVC, Thymeleaf, PostgreSQL y Liquibase.

> **Estado del producto:** KRONOS Finance incluye autenticación multiusuario, panel mensual/anual, lienzo mensual para ingresos y gastos, catálogo de datos fijos reutilizables, lista mensual con tiendas, compras futuras y préstamos. Los importes de los meses preparados se conservan como snapshots cuando se modifican los datos fijos.

## Arquitectura

El código sigue una separación por responsabilidades:

- `domain`: tipos y reglas de negocio sin dependencias de persistencia.
- `application`: casos de uso y puertos de salida.
- `infrastructure`: adaptadores JPA, seguridad y configuración técnica.
- `presentation`: controladores MVC y formularios de entrada.

El esquema mantiene usuarios y categorías como propietarios explícitos. Los movimientos se consultan mediante agregaciones PostgreSQL acotadas por usuario y periodo. Las listas mensuales, compras, préstamos, presupuestos y recurrencias tienen tablas relacionales.

El acceso se protege con Spring Security, contraseñas BCrypt, sesiones y CSRF habilitado. El propietario se obtiene del principal autenticado; no se acepta un identificador de usuario enviado por el navegador. Esto facilita la privacidad desde el diseño, pero no constituye por sí solo una certificación de cumplimiento del RGPD.

## Requisitos

- JDK 21.
- Maven 3.9+ (también se incluye Maven Wrapper).
- Docker Desktop si se desea iniciar PostgreSQL localmente mediante Compose. Para desarrollo también se puede usar H2 sin Docker.

## Desarrollo local

Consulta [`DESARROLLO-LOCAL.md`](DESARROLLO-LOCAL.md) para instrucciones detalladas de inicio y cierre en Windows/PowerShell. Por defecto se usa PostgreSQL con Liquibase; para iniciar rápidamente con H2 persistente en `./data/`, ejecuta:

```powershell
.\mvnw.cmd spring-boot:run "-Dspring-boot.run.profiles=h2"
```

El perfil `h2` es solo para desarrollo: usa Hibernate para actualizar el esquema y no ejecuta las migraciones Liquibase de PostgreSQL.

1. Copia `.env.example` a `.env` y define una contraseña local única en `POSTGRES_PASSWORD` y `SPRING_DATASOURCE_PASSWORD`. Compose publica PostgreSQL solo en `127.0.0.1:5434` para evitar conflictos con servicios ya presentes y no exponer la base a otros equipos de la red.
2. Inicia PostgreSQL:

   ```powershell
   docker compose up -d postgres
   ```

3. Las propiedades locales tienen valores predeterminados alineados con Compose. Si cambiaste los valores, exporta `SPRING_DATASOURCE_URL`, `SPRING_DATASOURCE_USERNAME` y `SPRING_DATASOURCE_PASSWORD` en la sesión.
4. Ejecuta las migraciones y la aplicación:

   ```powershell
   .\mvnw.cmd spring-boot:run
   ```

   También se puede utilizar `mvn spring-boot:run`.
5. Abre `http://localhost:8080/register` para crear una cuenta. La aplicación crea categorías personales iniciales para esa cuenta.

Con la configuración predeterminada, Liquibase aplica las migraciones PostgreSQL al iniciar y Hibernate valida el esquema. El perfil `h2` usa un archivo local persistente y `ddl-auto=update`; sus datos son independientes de PostgreSQL.

## Movimientos y planificación mensual

- En **Movimientos**, añade ingresos/gastos y usa **Editar** para corregir sus datos. Los movimientos permanecen aislados por cuenta.
- En **Lista mensual**, cada mes tiene su propia lista de productos con cantidad, precio por unidad, total calculado, tienda y observaciones. Puedes copiar filas tabuladas desde Google Sheets para importarlas; el total se calcula como cantidad × precio unitario. Marca los productos comprados y usa **Registrar compras marcadas como gasto** solo si quieres incorporarlos también al registro financiero.
- En **Tiendas**, administra tu lista personal de supermercados y comercios; sus nombres aparecen como sugerencias al completar productos. Desactivar una tienda no cambia las listas anteriores.
- En **Datos fijos**, guarda una sola vez los ingresos fijos y gastos fijos o variables que quieras reutilizar. Editar un dato fijo solo cambia futuras reutilizaciones; los meses ya preparados conservan su propio concepto e importe.
- En **Plan mensual**, selecciona un mes y añade por separado ingresos fijos, gastos fijos y gastos variables desde los datos guardados. Puedes editar cada movimiento, confirmar uno o todos juntos y quitar del mes los que no vayas a utilizar. Quitar un movimiento confirmado no borra su registro financiero.
- Las tablas mensuales y de datos fijos se pueden contraer y filtrar por tipo de movimiento.
- El **Panel** permite alternar entre vista mensual y anual. El resumen anual compara ingresos y gastos mes a mes y muestra el balance del año y la distribución de gastos por categoría.
- En **Lista mensual**, usa las pestañas **Lista mensual** y **Tiendas** para organizar productos y tus supermercados o comercios en un mismo espacio.
- En **Préstamos**, registra si prestaste dinero o te lo prestaron, la persona, descripción, monto, número de cuotas, fecha y notas. Puedes editar los datos de cada préstamo; los préstamos son privados de tu cuenta.
- El formulario de inicio de sesión incluye **Mostrar/Ocultar** para revisar la contraseña antes de enviarla.

## Pruebas y compilación

```powershell
.\mvnw.cmd clean verify
```

Las pruebas cubren reglas del movimiento, cálculo de totales y flujos web mensuales con H2. Las pruebas PostgreSQL de Testcontainers requieren Docker en ejecución; si Docker no está disponible, se omiten.

## Configuración de Neon

Configura las variables de entorno de la aplicación con credenciales almacenadas fuera del repositorio. Usa el endpoint pooled de Neon para tráfico habitual y exige SSL en la URL JDBC, por ejemplo:

```text
SPRING_DATASOURCE_URL=jdbc:postgresql://<host-pooled>/<database>?sslmode=require
SPRING_DATASOURCE_USERNAME=<usuario>
SPRING_DATASOURCE_PASSWORD=<secreto>
```

Cuando la estrategia de conexión de Neon requiera una conexión directa para Liquibase, configura adicionalmente `SPRING_LIQUIBASE_URL`, `SPRING_LIQUIBASE_USER` y `SPRING_LIQUIBASE_PASSWORD`. El ejemplo anterior es orientativo: no se incluyen credenciales reales.

## GitHub y Render

Consulta [`DESPLIEGUE-RENDER.md`](DESPLIEGUE-RENDER.md) para el procedimiento paso a paso, las variables JDBC de Neon y las recomendaciones de seguridad.

1. Publica el proyecto en un repositorio GitHub privado o público según tus necesidades de privacidad.
2. En Render, crea un **Web Service** desde el repositorio y selecciona Docker como runtime.
3. Añade explícitamente `SPRING_PROFILES_ACTIVE=prod` y las variables de conexión Neon indicadas arriba. La imagen Docker también activa `prod` por defecto como protección adicional; no configures `dev` ni `h2` en Render.
4. Render define `PORT`; la aplicación escucha en `0.0.0.0` y utiliza `8080` si no existe `PORT`.
5. Configura `/actuator/health` como health check. El endpoint público no revela detalles internos.
6. La imagen no depende del sistema de archivos local para almacenar datos de negocio. El perfil `prod` habilita cookies de sesión `Secure`, `HttpOnly` y `SameSite=Lax`; confirma en los logs de inicio que Spring activa `prod`.

El Dockerfile realiza una compilación Maven en una etapa separada y empaqueta el JAR en una imagen JRE Java 21. La compilación de la imagen omite pruebas; la validación debe ejecutarse antes con `mvn clean verify`. No se ha verificado un despliegue real en Render ni una conexión a Neon.

## Localización

La interfaz está en español y utiliza `es-ES`, fechas de calendario y zona `Europe/Madrid`. Los importes se expresan en euros. Las fechas de movimiento son `LocalDate`; las marcas de auditoría se almacenan con zona horaria en PostgreSQL.

## Base de datos

PostgreSQL es la base de datos de desarrollo y producción recomendada. La conexión se configura con `SPRING_DATASOURCE_URL`, `SPRING_DATASOURCE_USERNAME` y `SPRING_DATASOURCE_PASSWORD`; Liquibase puede usar una conexión directa independiente mediante `SPRING_LIQUIBASE_URL`, `SPRING_LIQUIBASE_USER` y `SPRING_LIQUIBASE_PASSWORD`. El perfil opcional `h2` permite ejecutar localmente sin Docker, usando `./data/kronos-finance` como archivo de base de datos.
