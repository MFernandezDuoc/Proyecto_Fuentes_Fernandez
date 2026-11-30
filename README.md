# PanalSuite Mobile

Aplicación Android (Kotlin + Jetpack Compose) para gestionar tickets de PanalSuite, conectada a un microservicio Spring Boot que persiste los datos en **MySQL de Laragon**.

---

## El caso

Panalbit está migrando desde su plataforma de mesa de ayuda hacia **PanalSuite**, una plataforma de gestión de tickets. Hoy esas operaciones se hacen desde la web, lo que limita la gestión cuando el usuario está en terreno o no tiene un computador a mano.

El entregable es un **MVP académico** que permite operar desde el teléfono: autenticación, bandeja de tickets, nuevas solicitudes, cambios de estado, comentarios, evidencias, indicadores, administración de usuarios, perfil y ajustes.

---

## Integrantes

| | |
|---|---|
| **Martín Fuentes** | [MFuentesDuoc](https://github.com/MFuentesDuoc) |
| **Martín Fernández** | [MFernandezDuoc](https://github.com/MFernandezDuoc) |

---

## Funcionamiento de la app

### Pantallas

| Pantalla | Qué hace |
|---|---|
| **Acceso** | Login con usuario y contraseña. Recuerda el último usuario. |
| **Bandeja** | Lista de tickets con filtros por estado, prioridad y texto. Se actualiza desde el servidor. |
| **Detalle del ticket** | Muestra descripción, comentarios, evidencias e historial. Permite cambiar de estado, comentar y adjuntar evidencia. |
| **Nueva solicitud** | Formulario validado que crea un ticket en la base de datos. |
| **Indicadores** | Métricas calculadas sobre los tickets (abiertos, en progreso, resueltos, críticos, tiempo medio). |
| **Administración** | Crear usuarios y activar/desactivar cuentas. |
| **Perfil** | Datos del usuario autenticado y rol. |
| **Ajustes** | Tema, prioridad por defecto y datos de contacto (DataStore). |

### Roles

`SOLICITANTE`, `RESOLUTOR`, `SUPERVISOR`, `GERENCIA` y `ADMINISTRADOR`. Cada rol ve distinto: los resolutores pueden cambiar estados, supervisores y gerencia ven indicadores, y solo administrador gestiona usuarios.

### Cuentas de prueba

Contraseña para todas: **`1234`**

| Usuario | Rol |
|---|---|
| `solicitante` | Solicitante |
| `resolutor` | Resolutor |
| `supervisor` | Supervisor |
| `gerencia` | Gerencia |
| `admin` | Administrador |

### Modo offline (solo lectura)

La app intenta siempre hablar con el microservicio y MySQL de Laragon:

- Cada vez que se abre la bandeja, los usuarios o los indicadores, primero se consulta el servidor.
- Si el servidor no responde, las **lecturas** muestran la última copia guardada en el teléfono (`SharedPreferences` / `LocalStore`) y aparece el aviso "Mostrando datos guardados...".
- Las **escrituras** (crear ticket, cambiar estado, comentar, crear usuario, etc.) **no se simulan**: si el backend está apagado, la operación falla con un mensaje claro para no dar por guardado algo que no está en MySQL.
- Al volver a conectar el servidor, el botón de refrescar vuelve a traer los datos reales de MySQL.

> La caché es solo una copia de emergencia. Si necesitas partir de cero, borra los datos de la app desde Android Studio o desde Ajustes del teléfono.

---

## Arquitectura

```mermaid
flowchart LR
    A[App Android<br/>Kotlin + Compose + MVVM] -->|Retrofit / HTTP| B[Microservicio Spring Boot<br/>:8080 /api]
    B -->|JDBC / JPA| C[(MySQL de Laragon<br/>puerto 3306)]
    A -->|cache| D[(LocalStore en el teléfono)]
    A -.si falla la red.-> D
```

```mermaid
flowchart TD
    1[El usuario toca 'Crear solicitud'] --> 2[ViewModel valida el formulario]
    2 --> 3[PanalSuiteRepository]
    3 --> 4[PanalRemoteApi - Retrofit]
    4 --> 5[POST /api/tickets]
    5 --> 6[PanalService guarda en JPA]
    6 --> 7[(MySQL: tabla tickets)]
    7 --> 8[Respuesta success + ticket]
    8 --> 9[LocalStore actualiza la caché]
    9 --> 10[La interfaz muestra el ticket]
```

### Capas

- **App (MVVM):** `model` → `repository` → `viewmodel` → `ui`.
- **Backend (Spring Boot):** `web` (controladores) → `service` (lógica y JSON) → `repository` (JPA) → `model` (entidades).
- **Persistencia:** MySQL 8 de Laragon, base `panalsuite`, usuario `panalsuite`.

### Tecnologías

| Tecnología | Función |
|---|---|
| Kotlin, Jetpack Compose, Material 3 | Interfaz móvil |
| ViewModel + StateFlow | Gestión de estado |
| DataStore / SharedPreferences | Preferencias y caché local |
| Retrofit + OkHttp | Cliente HTTP hacia el microservicio |
| Spring Boot 3.3 + JPA/Hibernate | Microservicio REST y persistencia |
| MySQL 8 (Laragon) | Base de datos |
| Gradle / Maven Wrapper | Construcción de app y backend |

---

## Endpoints del microservicio

Base URL: `http://localhost:8080/api`

| Método | Endpoint | Descripción |
|---|---|---|
| GET | `/health` | Estado del servicio y conteo de registros |
| POST | `/auth/login` | Inicia sesión (username, password) |
| GET | `/tickets` | Lista todos los tickets |
| POST | `/tickets` | Crea un ticket (CRUD - Create) |
| POST | `/tickets/{id}/status` | Cambia el estado (CRUD - Update) |
| POST | `/tickets/{id}/comments` | Agrega un comentario |
| POST | `/tickets/{id}/evidences` | Agrega una evidencia |
| GET | `/users` | Lista usuarios |
| POST | `/users` | Crea un usuario |
| POST | `/users/{id}/active` | Activa/desactiva un usuario |

Formato de respuesta: `{ "success": true, "data": ... }` o `{ "success": false, "message": "..." }`.

---

## Instrucciones para usar el proyecto

### 1. Requisitos

- **Laragon** con MySQL corriendo (puerto 3306).
- **JDK 21** (para el backend y para compilar la app).
- **Android Studio** con emulador o dispositivo físico.
- No necesitas Maven instalado: el proyecto trae su Maven Wrapper.

> En Windows, el comando `java` puede apuntar a un acceso directo roto de Oracle (`C:\Program Files\Common Files\Oracle\Java\javapath\java.exe`). Si `run-backend.cmd` se cierra o Gradle dice `JAVA_HOME is not set`, define el JDK 21 antes de abrir la terminal:
>
> ```powershell
> $env:JAVA_HOME = "C:\Program Files\Java\jdk-21"
> $env:PATH = "$env:JAVA_HOME\bin;$env:PATH"
> java -version   # debe mostrar 21.x
> ```
>
> El `mvnw.cmd` del backend ya intenta detectar automáticamente `C:\Program Files\Java\jdk-21`. Para compilar desde la terminal (`gradlew`) también necesitas `JAVA_HOME`; en Android Studio revisa **Settings → Build, Execution, Deployment → Build Tools → Gradle → Gradle JDK** y selecciona el JDK 21.

### 2. Preparar la base de datos

Tienes dos opciones:

**Opción A — script (recomendado):**

1. Abre una terminal en `backend/panalsuite-service`.
2. Ejecuta `setup-db.cmd`.
3. Escribe la contraseña de `root` de tu MySQL de Laragon (si no tiene contraseña, presiona **Enter**).

Eso crea la base `panalsuite` y el usuario `panalsuite` / contraseña `panalsuite`. Las tablas las crea Spring Boot automáticamente la primera vez que arranca, y se cargan 5 usuarios y 10 tickets de ejemplo.

> Los scripts usan la ruta típica `C:\laragon\bin\mysql\mysql-8.4.3-winx64\bin\mysql.exe`. Si tu Laragon trae otra versión de MySQL, ajusta esa ruta en `setup-db.cmd`, `hydrate-db.cmd` y en los comandos de este README, o agrega la carpeta `bin` de tu MySQL al `PATH`.

**Opción B — phpMyAdmin:**

1. Crea la base de datos `panalsuite` (utf8mb4).
2. Crea el usuario `panalsuite` con contraseña `panalsuite` y dale todos los permisos sobre esa base.

> Si no recuerdas la contraseña de `root`, en Laragon puedes cambiarla desde el menú de MySQL / phpMyAdmin (Usuarios → root → Cambiar contraseña), o crear directamente un usuario nuevo y usar sus credenciales en el paso 3.

**Comprobar que la base existe y tiene datos** (con Laragon encendido):

```powershell
$mysql = "C:\laragon\bin\mysql\mysql-8.4.3-winx64\bin\mysql.exe"
& $mysql -h localhost -P 3306 -u panalsuite -ppanalsuite -e "SHOW TABLES FROM panalsuite; SELECT COUNT(*) FROM panalsuite.tickets; SELECT COUNT(*) FROM panalsuite.app_users;"
```

Deben aparecer las tablas `app_users`, `tickets`, `ticket_comments`, `ticket_evidences` y `ticket_history`. Si recién creaste la base, el `SELECT` fallará porque las tablas aún no existen: es normal. Arranca el backend una vez (paso 4) para que Hibernate las cree y `DataSeeder` cargue los 5 usuarios y 10 tickets de ejemplo; después repite la comprobación.

### 3. Configurar credenciales del backend

Por defecto se usa `panalsuite` / `panalsuite` en `localhost:3306`. Si usas otros datos, define variables de entorno antes de arrancar:

```powershell
$env:PANALSUIT_DB_USER = "tu_usuario"
$env:PANALSUIT_DB_PASSWORD = "tu_contraseña"
$env:PANALSUIT_DB_URL = "jdbc:mysql://localhost:3306/panalsuite?createDatabaseIfNotExist=true&serverTimezone=UTC"
```

También puedes editar directamente `backend/panalsuite-service/src/main/resources/application.properties`.

### 4. Arrancar el microservicio

Con Laragon/MySQL encendido. El wrapper busca JDK 21 automáticamente en `C:\Program Files\Java\jdk-21`; si tu JDK está en otra ruta, define `JAVA_HOME` antes de arrancar.

```powershell
cd backend\panalsuite-service
.\run-backend.cmd
```

La primera vez descarga Maven y las dependencias, así que puede tardar unos minutos. Cuando termine de arrancar verás `Tomcat started on port 8080` y `Started PanalSuiteServiceApplication`.

Verifica en el navegador o en otra terminal:

```powershell
Invoke-WebRequest -UseBasicParsing http://localhost:8080/api/health
```

Debe responder con `"success": true` y los conteos reales, por ejemplo:

```json
{"success":true,"data":{"status":"UP","tickets":10,"users":5}}
```

> Los conteos cambian si ejecutaste `hydrate-db.cmd` (por ejemplo `tickets: 110`, `users: 25`).

Si el puerto 8080 está ocupado, cambia `server.port` en `application.properties` y actualiza `BACKEND_BASE_URL` en `app/build.gradle.kts`.

### 4.5 Hidratar la base de datos (opcional)

> Ejecuta esto **después** del paso 4, cuando el backend ya arrancó al menos una vez y Hibernate creó las tablas.

Si quieres que las tablas se vean más pobladas para la demo, ejecuta desde `backend/panalsuite-service`:

```powershell
.\hydrate-db.cmd
```

Por defecto agrega **100 tickets y 20 usuarios** aleatorios, con comentarios, evidencias e historial de cambios distribuidos al azar. También acepta cantidades personalizadas:

```powershell
.\hydrate-db.cmd 60 12   # 60 tickets y 12 usuarios
```

El script es **idempotente**: los registros que crea llevan el prefijo `HYD-`, por lo que al volver a ejecutarlo reemplaza los anteriores en vez de duplicarlos. Los 5 usuarios y 10 tickets originales (`U-…`, `C-…`) no se tocan.

También puedes pegar `hydrate-db.sql` en phpMyAdmin; sin cambios usa los valores por defecto (100 tickets y 20 usuarios). Si quieres otras cantidades, agrega estas líneas al inicio del archivo (antes del `CALL` final):

```sql
SET @hyd_tickets = 60;
SET @hyd_users = 12;
```

Las credenciales del script se toman de `PANALSUIT_DB_HOST`, `PANALSUIT_DB_PORT`, `PANALSUIT_DB_USER` y `PANALSUIT_DB_PASSWORD` (por defecto `localhost:3306` y `panalsuite/panalsuite`).

### 5. Conectar la app

La URL ya viene configurada para emulador en `app/build.gradle.kts`:

```kotlin
buildConfigField("String", "BACKEND_BASE_URL", "\"http://10.0.2.2:8080/api/\"")
```

- **Emulador:** déjala como está (`10.0.2.2` = localhost de la máquina). No uses `localhost` ni `127.0.0.1` dentro del emulador, porque apuntan al propio Android.
- **Dispositivo físico:** reemplaza `10.0.2.2` por la IP de tu PC en la misma red WiFi (por ejemplo `192.168.1.20`) y permite el puerto 8080 en el Firewall de Windows.

Para conocer la IP de tu PC:

```powershell
ipconfig | Select-String "IPv4"
```

El manifest ya incluye `INTERNET` y `usesCleartextTraffic="true"` para permitir HTTP. Después de cambiar la URL, vuelve a sincronizar Gradle y ejecuta la app de nuevo.

### 6. Ejecutar la app

1. Abre la carpeta del proyecto en Android Studio.
2. Sincroniza Gradle y ejecuta el módulo `app` en el emulador.
3. Entra con cualquiera de las cuentas de prueba (contraseña `1234`). El login ahora se valida contra la tabla `app_users` del backend, no contra datos simulados.

La bandeja consulta el backend cada vez que se abre. Si ya tenías una versión anterior instalada con datos de demostración en caché, pulsa el botón de refrescar o borra los datos de la app para forzar la primera descarga desde MySQL.

### 7. Probar la integración en vivo

1. Entra como `solicitante` y crea una solicitud nueva.
2. Abre phpMyAdmin/HeidiSQL → base `panalsuite` → tabla `tickets`: el registro debe estar ahí.
3. Entra como `resolutor`, abre el ticket y cambia el estado; agrega comentario y evidencia (tablas `ticket_history`, `ticket_comments`, `ticket_evidences`).
4. Entra como `admin`, crea un usuario y desactívalo; revisa la tabla `app_users`.
5. En la bandeja elige un estado y/o prioridad y toca **Aplicar filtros**; la lista y el contador `X de Y ticket(s)` deben cambiar sin recargar la pantalla.
6. Apaga el backend y vuelve a abrir la bandeja: se muestran los datos en caché con el aviso "Mostrando datos guardados..." (modo respaldo de lectura). Intenta crear un ticket con el backend apagado: debe mostrar un error de conexión, no un éxito simulado.

---

## Solución de problemas

| Síntoma | Causa probable | Solución |
|---|---|---|
| `No se pudo conectar con el backend` en la app | Backend apagado, IP/URL incorrecta o firewall | Arranca `run-backend.cmd`, abre `/api/health`; en emulador usa `10.0.2.2` |
| `Access denied for user 'panalsuite'` | Credenciales o base inexistentes | Ejecuta `setup-db.cmd` o ajusta `PANALSUIT_DB_URL`, `PANALSUIT_DB_USER`, `PANALSUIT_DB_PASSWORD` |
| `Access denied` aunque la base existe | El usuario `panalsuite` ya existía con otra contraseña | Ejecuta `ALTER USER 'panalsuite'@'localhost' IDENTIFIED BY 'panalsuite';` como `root` y vuelve a arrancar |
| `JAVA_HOME is not set` o `run-backend.cmd` se cierra | `java` del PATH roto o falta JDK 21 | Define `JAVA_HOME=C:\Program Files\Java\jdk-21` y agrega `%JAVA_HOME%\bin` al PATH |
| La app sigue mostrando datos de demostración | Caché vieja de una versión anterior | Pulsa refrescar; si persiste, borra los datos de la app o desinstálala |
| `/api/health` responde `tickets: 0` | Tablas recién creadas y sin seed | Reinicia el backend para que `DataSeeder` cargue los datos, o ejecuta `hydrate-db.cmd` |
| El backend no arranca | Java distinto de 21 o puerto 8080 ocupado | Usa JDK 21 o cambia `server.port` en `application.properties` |
| MySQL no escucha en 3306 | Laragon detenido | Abre Laragon → Start All y verifica el puerto 3306 |

---

## Estado del proyecto

Ya implementado: interfaz Material 3, formularios validados, navegación, ViewModels, almacenamiento local, roles, microservicio Spring Boot, base de datos MySQL activa, CRUD completo y caché offline.

Pendiente de la instrucción completa (se trabaja en la siguiente etapa): consumo de una **API externa** adicional, cobertura de **pruebas unitarias ≥ 80%** y generación del **APK firmado** con `.jks`.
