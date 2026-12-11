# Desplegar KRONOS Finance en Render con Neon

Esta guía configura el servicio web de Render para usar PostgreSQL de Neon. No guardes contraseñas en este archivo, en GitHub ni en el código.

## 1. Rotar la contraseña de Neon

La URL de conexión compartida en el chat incluía una contraseña. Rótala en Neon antes de desplegar:

1. Abre el proyecto en la consola de Neon.
2. Cambia o restablece la contraseña del rol correspondiente.
3. Usa únicamente la contraseña nueva en Render. No la pegues en GitHub ni en este archivo.

La URL anterior también usa el rol propietario `neondb_owner`. Para producción, crea un rol de aplicación separado y úsalo con permisos solo sobre la base de datos de KRONOS. Reserva el rol propietario para administración. Si usas un rol separado, sustituye el nombre de usuario de la tabla por el rol que creaste y configura los permisos necesarios para que Liquibase pueda aplicar migraciones.

## 2. Crear el Web Service

1. En Render, selecciona **New → Web Service** y conecta el repositorio `RodrigoMSV94/personal-finance-management`.
2. Selecciona la rama `develop`.
3. Elige **Docker** como runtime.
4. Usa `./Dockerfile` como Dockerfile Path y `.` como Docker Build Context Directory.
5. Deja Build Command y Start Command vacíos: el Dockerfile compila e inicia la aplicación.
6. Elige la región más cercana a la región `eu-central-1` de Neon.
7. Configura `/actuator/health` como Health Check Path.
8. Selecciona el plan y crea el servicio.

La imagen activa el perfil `prod` por defecto. Aun así, configúralo explícitamente como variable de entorno, como se indica abajo.

## 3. Configurar Environment Variables

En Render, abre el servicio → **Environment** → **Add Environment Variable** y agrega:

| Key | Value |
|---|---|
| `SPRING_PROFILES_ACTIVE` | `prod` |
| `SPRING_DATASOURCE_URL` | `jdbc:postgresql://ep-odd-morning-bg053izn-pooler.c-9.eu-central-1.aws.neon.tech/neondb?sslmode=require&channel_binding=require` |
| `SPRING_DATASOURCE_USERNAME` | El rol de aplicación de Neon. El usuario generado originalmente fue `neondb_owner`, pero es preferible usar un rol dedicado para la aplicación. |
| `SPRING_DATASOURCE_PASSWORD` | La contraseña nueva de ese rol, guardada como valor secreto en Render. |

La URL anterior convierte la URL de Neon al formato JDBC que Spring Boot necesita: empieza por `jdbc:postgresql://` y conserva `sslmode=require` y `channel_binding=require`.

En Render, marca `SPRING_DATASOURCE_PASSWORD` como **secret** si aparece esa opción. No la escribas en archivos versionados, comandos compartidos, capturas públicas ni logs.

### Liquibase y permisos de base de datos

La configuración de la aplicación permite que Liquibase use las mismas variables `SPRING_DATASOURCE_*`. Para una configuración inicial sencilla, el rol indicado en la tabla debe tener permisos suficientes para crear y actualizar el esquema.

Si quieres separar permisos, configura también `SPRING_LIQUIBASE_URL`, `SPRING_LIQUIBASE_USER` y `SPRING_LIQUIBASE_PASSWORD` con un rol de migración. La aplicación seguirá usando `SPRING_DATASOURCE_*`; Liquibase usará `SPRING_LIQUIBASE_*`. Guarda también las contraseñas de migración como secretos. No asumas que una URL pooled admite todos los comandos de migración: si Liquibase falla, usa la URL directa de Neon para `SPRING_LIQUIBASE_URL`.

## 4. Desplegar y comprobar

1. Guarda las variables de entorno y lanza el primer deploy.
2. Revisa los logs. Debes confirmar que Spring activa `prod`, Liquibase termina sin errores y el servidor inicia en el puerto proporcionado por Render.
3. Si el servicio está saludable, abre la URL `onrender.com`.
4. Crea una cuenta y prueba el inicio de sesión, el guardado de datos y su persistencia tras reiniciar o volver a desplegar.
5. No actives los perfiles `dev` ni `h2` en Render. H2 usa un archivo local que no es persistente en el filesystem gratuito de Render.

El endpoint de health check responde en `/actuator/health` y está configurado para no revelar detalles internos.

## 5. Seguridad y límites del plan gratuito

- Usa HTTPS y no desactives `SPRING_PROFILES_ACTIVE=prod`. Este perfil habilita cookies de sesión `Secure`, `HttpOnly` y `SameSite=Lax`.
- El registro de usuarios está abierto. Si la aplicación será solo para uso personal, desactiva o restringe el registro antes de publicar la URL.
- No despliegues datos financieros reales importantes en un servicio gratuito sin comprender sus límites y preparar una estrategia de copias de seguridad y recuperación.
- Los servicios gratuitos de Render pueden suspenderse por inactividad, y su filesystem es efímero. Mantén los datos en PostgreSQL, no en archivos locales.
- Neon Free tiene límites de uso y no ofrece las mismas prestaciones de disponibilidad y recuperación de sus planes de pago. Revisa los límites vigentes de Render y Neon antes del despliegue.

## Referencias oficiales

- [Render: despliegue gratuito y sus límites](https://render.com/docs/free)
- [Render: precios](https://render.com/pricing)
- [Neon: precios y límites](https://neon.com/pricing)
- [Neon: conexión a una base de datos](https://neon.com/docs/connect/connect-from-any-app)
