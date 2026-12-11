# Registro de implementación

**Proyecto:** Personal Finance Management  
**Ubicación:** `C:\Users\rodri\Documents\workspace\personal-finance-management`  
**Versión configurada:** `1.0.0`  
**Stack configurado:** Java 21, Spring Boot 3.3.5, Maven, Spring MVC, Thymeleaf, Spring Security, JPA, PostgreSQL y Liquibase  
**Fecha de esta ejecución:** 9 de diciembre de 2026

Este documento deja constancia de los archivos y pasos implementados y de las comprobaciones realizadas durante la creación de la base del proyecto. Describe evidencia observada, no una certificación de producción ni funcionalidades que aún no estén implementadas.

## 1. Inspección inicial y creación

- Se comprobó la ruta de destino antes de escribir archivos.
- La carpeta `personal-finance-management` no existía.
- En el directorio padre había otros proyectos; no se modificaron.
- Se creó el nuevo directorio de proyecto en la ruta solicitada.
- Se detectaron JDK 21, Maven 3.9.11 y Docker Desktop en el equipo.
- Se comprobó que ya había servicios PostgreSQL usando los puertos 5432 y 5433. Para evitar interferir con ellos, Docker Compose publica el PostgreSQL de este proyecto en el puerto 5434.

## 2. Estructura y archivos creados

### Build e infraestructura

- `pom.xml`: proyecto Maven JAR con Spring Boot 3.3.5, Java 21 y dependencias web, Thymeleaf, Security, JPA, Validation, Actuator, Liquibase, PostgreSQL, Lombok, MapStruct, JUnit, Mockito/Spring Test y Testcontainers.
- `mvnw`, `mvnw.cmd`, `.mvn/wrapper/`: Maven Wrapper generado con Maven Wrapper Plugin 3.3.4; descarga Maven 3.9.11.
- `Dockerfile`: build multi-stage Maven/Java 21 y runtime Java 21 JRE con usuario no root.
- `docker-compose.yml`: PostgreSQL 16 Alpine, almacenamiento nombrado persistente, puerto configurable y health check.
- `.dockerignore`, `.gitignore`, `.env.example`.
- `application.yml`, `application-dev.yml`, `application-prod.yml`: perfiles, URL/credenciales por variables, HikariCP, Hibernate en `validate`, zona horaria, puerto Render, headers reenviados, cookies y Actuator.
- `README.md`: instalación, ejecución local, configuración Neon/Render y alcance pendiente.

### Migración y modelo persistente

- `src/main/resources/db/changelog/db.changelog-master.yaml`
- `src/main/resources/db/changelog/changes/001-initial-schema.sql`

La migración inicial crea las tablas:

- `users`, `categories`, `financial_movements`
- `budgets`, `stores`, `products`
- `shopping_trips`, `shopping_trip_items`
- `recurring_expenses`, `recurring_expense_occurrences`
- `shopping_lists`, `shopping_list_items`
- `loans`, `loan_transactions`

Se incluyeron claves foráneas, importes `NUMERIC`, restricciones `CHECK`, índices y restricciones `UNIQUE` para ocurrencias recurrentes, presupuestos, correo y relaciones de compra. Cada compra tiene una referencia única a un movimiento financiero, y los movimientos separan tipo, clasificación del gasto y marcador de gasto hormiga. La migración se ejecuta al arrancar; no se utiliza `ddl-auto=create` ni `update`.

### Código Java

La estructura sigue una separación por paquetes:

- `domain.movement`: tipos y reglas de dominio de los movimientos financieros.
- `application`: servicios de registro, consulta y resumen, junto con puertos.
- `infrastructure.persistence`: entidades JPA, repositorios y adaptadores.
- `infrastructure.security` / `infrastructure.config`: autenticación, seguridad y configuración regional.
- `presentation`: controladores MVC y formularios.

Se implementaron el dominio de `FinancialMovement`, enums para tipo/clasificación/método de pago, registro de cuentas, registro y búsqueda paginada de movimientos y consultas agregadas para el resumen mensual. Las consultas de estadísticas restringen explícitamente el usuario y el periodo.

### Vistas y recursos web

- Páginas Thymeleaf de inicio de sesión, registro, dashboard, lista y formulario de movimientos.
- Fragmento de navegación compartido.
- Estilos responsive en `src/main/resources/static/css/app.css`.
- Dashboard con indicadores mensuales y gráficos Chart.js de ingresos/gastos y gastos por categoría.
- Formularios localizados en español con validación y controles de accesibilidad básicos.

### Pruebas

- `FinancialMovementTest`: comprueba que se rechacen importes no positivos, gastos sin clasificación y marcadores de gasto hormiga incompatibles con ingresos.
- `DashboardServiceTest`: comprueba balances, tasa de ahorro, clasificación y el caso de ingresos iguales a cero.
- `PostgresPersistenceIntegrationTest`: preparado con Testcontainers para comprobar migración, persistencia/agregaciones con separación entre usuarios y protección de rutas sin autenticar. Esta clase se omitió al no poder inicializarse Testcontainers en este entorno de Docker Desktop.

## 3. Funcionalidad que quedó implementada

En esta iteración la aplicación permite:

1. Registrar una cuenta con correo, nombre y contraseña validada.
2. Guardar la contraseña mediante BCrypt.
3. Crear categorías iniciales específicas para cada cuenta.
4. Iniciar y cerrar sesión con Spring Security y CSRF habilitado.
5. Registrar ingresos y gastos con importe, fecha, categoría, método de pago, notas y clasificación; los gastos admiten el indicador independiente de gasto hormiga.
6. Consultar movimientos propios por mes, tipo y paginación.
7. Calcular en la base de datos importes agregados para el dashboard y desgloses por categoría.
8. Mostrar un resumen mensual, con balance y tasa de ahorro protegida frente a división por cero.
9. Ejecutar migraciones Liquibase durante el arranque.
10. Configurar y construir una imagen Docker apta para el perfil `prod` y preparada para variables de entorno de Render/Neon.

La edición y eliminación de movimientos, y el CRUD de categorías, todavía no están implementados. La presencia de tablas en la migración no significa que el módulo correspondiente ya tenga casos de uso o interfaz.

## 4. Secuencia de validación y evidencia

### Maven y pruebas

Se ejecutó `mvn -B clean verify` desde el directorio del proyecto. Resultado observado:

- Compilación con `javac` y `release 21`: satisfactoria.
- Empaquetado JAR `target/personal-finance-management-1.0.0.jar`: satisfactorio.
- 5 pruebas unitarias: aprobadas, sin fallos ni errores.
- 3 pruebas de integración Testcontainers: omitidas porque Testcontainers no pudo reconocer un entorno Docker válido por la respuesta que recibió del named pipe de Docker Desktop. Por tanto, las pruebas de integración con Testcontainers no se consideran aprobadas.

También se ejecutó `.\mvnw.cmd -version`; confirmó Maven Wrapper 3.9.11 y Java 21.

### PostgreSQL local y aplicación

- Se inició PostgreSQL mediante Docker Compose y la migración Liquibase se aplicó correctamente al ejecutar la imagen de la aplicación en la misma red Docker.
- Hibernate inicializó el modelo en modo `validate`.
- Para evitar conflictos con servicios ya presentes en los puertos 5432 y 5433, se configuró la publicación de Compose en 5434.
- Se verificó el endpoint `/actuator/health` y obtuvo HTTP 200 con `{"status":"UP"}`.
- Las páginas `/login` y `/register` respondieron HTTP 200.
- Se ejecutó un recorrido HTTP de humo: registro de una cuenta de prueba, inicio de sesión, lectura de una categoría inicial, creación de un gasto y renderizado del dashboard. Las respuestas observadas fueron HTTP 200.
- La cuenta de prueba y sus datos fueron eliminados explícitamente de la base de desarrollo después del recorrido. Se conservó el volumen nombrado de PostgreSQL.
- Se detuvieron los contenedores temporales de aplicación y PostgreSQL al terminar la validación.

Algunos intentos iniciales de arranque desde el proceso Maven en Windows fallaron al conectar con el puerto PostgreSQL 5432 ocupado por otro servicio. No se modificó ni detuvo ese servicio ajeno. La validación satisfactoria se hizo en la red Docker de Compose.

### Docker

- `docker build --tag personal-finance-management:local .`: completado correctamente.
- Se inició la imagen construida con `SPRING_PROFILES_ACTIVE=prod` y PostgreSQL local en la red Docker.
- La migración y la inicialización de JPA terminaron correctamente en el contenedor.
- Se verificaron health check HTTP 200 y página de login HTTP 200.

## 5. Límites y pendientes conocidos

No se implementaron aún los casos de uso, controladores, vistas ni pruebas completas para:

- Edición y eliminación de ingresos/gastos.
- Gestión de categorías y establecimientos.
- Compras detalladas, catálogo completo de productos y movimiento financiero transaccional asociado.
- Listas de compra mensuales y comparación de planificación con compras.
- Préstamos, intereses, pagos parciales, concurrencia de saldo y movimientos financieros asociados.
- Gastos recurrentes, generación idempotente y recuperación de ocurrencias pendientes.
- Presupuestos, barras de progreso, límites y comparación entre meses.
- Análisis avanzado, evolución de seis meses, gastos por establecimiento, tendencias y alertas verificables.
- Exportación de información y eliminación completa de cuenta.
- Pruebas de integración PostgreSQL activas, pruebas de seguridad multiusuario y pruebas de transacciones.

Tampoco se probó visualmente la interfaz con dispositivos o viewports reales. El CSS incluye breakpoints responsive, pero esto no equivale a una comprobación de navegador en escritorio/tablet/móvil.

Neon y Render no se verificaron: no se proporcionaron credenciales, despliegue ni servicio externo. La documentación y la configuración solo dejan preparada la conexión y el despliegue.

## 6. Cómo repetir las comprobaciones

Desde PowerShell:

```powershell
Set-Location 'C:\Users\rodri\Documents\workspace\personal-finance-management'
.\mvnw.cmd clean verify
docker compose up -d postgres
docker build --tag personal-finance-management:local .
```

La aplicación local usa PostgreSQL en `localhost:5434` por defecto. Los valores locales son solo para desarrollo; antes de usar datos reales se debe sustituir la contraseña de ejemplo y configurar secretos fuera del repositorio. Al finalizar:

```powershell
docker compose down
```

Ese comando detiene y elimina el contenedor, pero mantiene el volumen nombrado de datos. No usar `docker compose down --volumes` si se quiere conservar la base local.
