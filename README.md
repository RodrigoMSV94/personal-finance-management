# Personal Finance Management

Aplicación web para registrar ingresos y gastos personales con privacidad por cuenta, resumen mensual y visualización de datos. El proyecto utiliza Java 21, Spring Boot 3.3.5, Maven, Spring MVC, Thymeleaf, PostgreSQL y Liquibase.

> **Estado del producto:** esta primera base ejecutable implementa registro e inicio de sesión, aislamiento de movimientos, alta de ingresos/gastos, consultas paginadas y agregados mensuales del panel. Compras, listas, préstamos, recurrencias, presupuestos y mantenimiento de categorías/establecimientos están reflejados parcialmente en el esquema inicial, pero aún no disponen de casos de uso y pantallas completos. No se consideran funcionalidades terminadas.

## Arquitectura

El código sigue una separación por responsabilidades:

- `domain`: tipos y reglas de negocio sin dependencias de persistencia.
- `application`: casos de uso y puertos de salida.
- `infrastructure`: adaptadores JPA, seguridad y configuración técnica.
- `presentation`: controladores MVC y formularios de entrada.

El esquema mantiene usuarios y categorías como propietarios explícitos. Los movimientos se consultan mediante agregaciones PostgreSQL acotadas por usuario y periodo. Compras, listas, préstamos, presupuestos y recurrencias tienen tablas relacionales para evolucionar sin usar relaciones polimórficas.

El acceso se protege con Spring Security, contraseñas BCrypt, sesiones y CSRF habilitado. El propietario se obtiene del principal autenticado; no se acepta un identificador de usuario enviado por el navegador. Esto facilita la privacidad desde el diseño, pero no constituye por sí solo una certificación de cumplimiento del RGPD.

## Requisitos

- JDK 21.
- Maven 3.9+ (también se incluye Maven Wrapper).
- Docker Desktop si se desea iniciar PostgreSQL localmente mediante Compose.

## Desarrollo local

1. Copia `.env.example` a `.env` y cambia la contraseña local. Compose publica PostgreSQL en el puerto `5434` para evitar conflictos con servicios ya presentes en `5432` y `5433`.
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

Liquibase aplica las migraciones al iniciar. Hibernate está configurado en modo `validate`; no crea ni modifica automáticamente el esquema.

## Pruebas y compilación

```powershell
.\mvnw.cmd clean verify
```

Las pruebas unitarias actuales comprueban reglas del movimiento y los cálculos del dashboard. Las dependencias de Testcontainers están preparadas, pero todavía no se han añadido pruebas de integración PostgreSQL, migraciones o aislamiento multiusuario.

## Configuración de Neon

Configura las variables de entorno de la aplicación con credenciales almacenadas fuera del repositorio. Usa el endpoint pooled de Neon para tráfico habitual y exige SSL en la URL JDBC, por ejemplo:

```text
SPRING_DATASOURCE_URL=jdbc:postgresql://<host-pooled>/<database>?sslmode=require
SPRING_DATASOURCE_USERNAME=<usuario>
SPRING_DATASOURCE_PASSWORD=<secreto>
```

Cuando la estrategia de conexión de Neon requiera una conexión directa para Liquibase, configura adicionalmente `SPRING_LIQUIBASE_URL`, `SPRING_LIQUIBASE_USER` y `SPRING_LIQUIBASE_PASSWORD`. El ejemplo anterior es orientativo: no se incluyen credenciales reales.

## GitHub y Render

1. Publica el proyecto en un repositorio GitHub privado o público según tus necesidades de privacidad.
2. En Render, crea un **Web Service** desde el repositorio y selecciona Docker como runtime.
3. Añade `SPRING_PROFILES_ACTIVE=prod` y las variables de conexión Neon indicadas arriba.
4. Render define `PORT`; la aplicación escucha en `0.0.0.0` y utiliza `8080` si no existe `PORT`.
5. Configura `/actuator/health` como health check. El endpoint público no revela detalles internos.
6. La imagen no depende del sistema de archivos local para almacenar datos de negocio. Las sesiones seguras se activan en el perfil `prod`.

El Dockerfile realiza una compilación Maven en una etapa separada y empaqueta el JAR en una imagen JRE Java 21. La compilación de la imagen omite pruebas; la validación debe ejecutarse antes con `mvn clean verify`. No se ha verificado un despliegue real en Render ni una conexión a Neon.

## Localización

La interfaz está en español y utiliza `es-ES`, fechas de calendario y zona `Europe/Madrid`. Los importes se expresan en euros. Las fechas de movimiento son `LocalDate`; las marcas de auditoría se almacenan con zona horaria en PostgreSQL.

## Alcance pendiente

Antes de considerar el sistema un gestor financiero completo faltan, como mínimo, los casos de uso, pantallas y pruebas para compras detalladas y listas mensuales, préstamos y pagos parciales, presupuestos, recurrencias idempotentes, analítica histórica y CRUD de categorías/establecimientos. El esquema por sí solo no implementa estos comportamientos.
