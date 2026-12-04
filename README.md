# Laboratorio de microservicios con Spring Boot

Demo didáctica con tres servicios que se comunican a través de un **API Gateway** protegido con **JWT**:

```
                    ┌──────────────────────────────┐
   Navegador  ────► │  api-gateway        :8080     │
  (frontend)        │  · sirve index.html           │
                    │  · valida el token JWT        │
                    │  · enruta /auth/** y /api/**  │
                    └───────────┬──────────┬────────┘
                                │          │
                 /auth/**       │          │   /api/microserviceA/**
                                ▼          ▼
                    ┌────────────────┐  ┌──────────────────┐
                    │ Login  :8081   │  │ microserviceA    │
                    │ H2 + BCrypt    │  │ :8082            │
                    │ emite el JWT   │  │ "MICROSERVICIO A"│
                    └────────────────┘  └──────────────────┘
```

1. El frontend pide usuario y contraseña a **Login**.
2. Login valida las credenciales contra **H2** y devuelve un **JWT** firmado.
3. El frontend llama al **Gateway** con `Authorization: Bearer <token>`.
4. El Gateway verifica firma, emisor y expiración. Si el token es válido, reenvía la petición a **Microservice A**; si no, responde `401`.

---

## 1. Estructura del repositorio

| Carpeta | Puerto | Responsabilidad |
|---|---|---|
| `Login/Login` | `8081` | Autenticación, usuarios en H2 y emisión del JWT |
| `api-gatewat/api-gatewat` | `8080` | Punto de entrada, frontend estático, validación del JWT y enrutamiento |
| `microserviceA/microserviceA` | `8082` | Devuelve `MICROSERVICIO A` |
| `microserviceB/microserviceB` | — | Proyecto existente, no se usa en este laboratorio |

> El nombre de la carpeta es `api-gatewat` (tal como estaba creada); el `spring.application.name` sí es `api-gateway`.

---

## 2. Requisitos

- **JDK 17 o superior** (el proyecto está compilado con Java 17).
- No necesitas instalar Maven: cada proyecto trae su **Maven Wrapper** (`mvnw.cmd` / `mvnw`).
- PowerShell, CMD, Bash o la terminal de tu IDE.

### ⚠️ Revisa tu `JAVA_HOME`

En esta máquina, por ejemplo, `JAVA_HOME` apunta a un **JDK 8**: Maven lo usa aunque `java` del PATH sea 17.
Si pasa eso verás errores como:

- `class, interface, or enum expected` en los `record` (al compilar).
- `Unable to load the mojo 'run' in the plugin ... class file version 61.0 ... only recognizes class file versions up to 52.0` (al ejecutar `spring-boot:run`).

La forma más simple de evitarlo es arrancar con **`start-all.cmd`** (ver sección 3), que detecta un JDK 17+ y lo usa aunque `JAVA_HOME` esté mal.

Comprueba y ajusta la variable **solo para la terminal actual**:

```powershell
java -version        # debe decir 17 o superior
mvn -version         # si tienes Maven instalado, debe usar Java 17

$env:JAVA_HOME = "C:\Program Files\Microsoft\jdk-17.0.20.101-hotspot"   # ajusta la ruta
```

En CMD:

```bat
set JAVA_HOME=C:\Program Files\Microsoft\jdk-17.0.20.101-hotspot
```

En Bash (Git Bash / WSL):

```bash
export JAVA_HOME="/c/Program Files/Microsoft/jdk-17.0.20.101-hotspot"
```

---

## 3. Cómo arrancar los tres servicios

### Opción rápida: `start-all.cmd` (recomendada)

Desde la raíz del repositorio, haz doble clic en **`start-all.cmd`** o ejecútalo:

```bat
start-all.cmd
```

El script:

1. Busca un **JDK 17+** (primero `JAVA_HOME`, luego el `java` del PATH y por último las carpetas de instalación habituales).
2. Avisa si los puertos 8080, 8081 o 8082 ya están ocupados.
3. Abre **tres ventanas** (Login → Microservice A → Gateway) ya configuradas con ese JDK.

Cuando terminen de arrancar, abre **http://localhost:8080**. Para detenerlos, pulsa `Ctrl+C` en cada ventana.

> No hace falta tocar `JAVA_HOME`: el script lo define solo dentro de cada ventana.
> Funciona aunque PowerShell tenga bloqueada la ejecución de scripts (`.ps1`), porque es un `.cmd`.

### Opción manual: tres terminales

Abre **tres terminales** (el orden de arranque no es crítico, pero lo más cómodo es Login → Microservice A → Gateway) y recuerda ajustar `JAVA_HOME` en cada una (sección 2).

### Terminal 1 — Login (8081)

```powershell
cd Login\Login
.\mvnw.cmd spring-boot:run
```

### Terminal 2 — Microservice A (8082)

```powershell
cd microserviceA\microserviceA
.\mvnw.cmd spring-boot:run
```

### Terminal 3 — API Gateway (8080)

```powershell
cd api-gatewat\api-gatewat
.\mvnw.cmd spring-boot:run
```

Cuando los tres estén arriba, abre en el navegador:

**http://localhost:8080**

También puedes generar los `.jar` y ejecutarlos:

```powershell
.\mvnw.cmd -DskipTests package
java -jar target\Login-0.0.1-SNAPSHOT.jar
java -jar target\microserviceA-0.0.1-SNAPSHOT.jar
java -jar target\api-gatewat-0.0.1-SNAPSHOT.jar
```

---

## 4. Usuarios de prueba

Se crean automáticamente al arrancar Login (contraseñas guardadas con **BCrypt**):

| Usuario | Contraseña | Rol | Claims del token |
|---|---|---|---|
| `admin` | `admin123` | `ADMIN` | `sub=admin`, `role=ADMIN` |
| `usuario` | `usuario123` | `USER` | `sub=usuario`, `role=USER` |

Consola de H2: **http://localhost:8081/h2-console**

| Campo | Valor |
|---|---|
| JDBC URL | `jdbc:h2:mem:logindb` |
| Usuario | `sa` |
| Password | *(vacío)* |

> La base es **en memoria**: los usuarios se recrean cada vez que arranca Login.

---

## 5. Endpoints

| Método | URL | Token | Descripción |
|---|---|---|---|
| `POST` | `http://localhost:8080/auth/login` | No | Login a través del Gateway |
| `POST` | `http://localhost:8081/auth/login` | No | Login directo al servicio |
| `GET` | `http://localhost:8080/api/microserviceA` | **Sí** | Devuelve `MICROSERVICIO A` |
| `GET` | `http://localhost:8080/api/microserviceA/info` | **Sí** | JSON con datos y usuario autenticado |
| `GET` | `http://localhost:8081/auth/health` | No | Health check de Login |
| `GET` | `http://localhost:8082/` | No | Acceso directo a A (solo para depurar) |

### Prueba rápida con PowerShell

```powershell
# 1. Login (a través del gateway)
$body = @{ username = "admin"; password = "admin123" } | ConvertTo-Json -Compress
$login = Invoke-RestMethod -Method Post `
    -Uri "http://localhost:8080/auth/login" `
    -ContentType "application/json" `
    -Body $body

$login.token

# 2. Sin token -> 401
try { Invoke-RestMethod "http://localhost:8080/api/microserviceA" }
catch { "Sin token: $($_.Exception.Response.StatusCode.value__)" }

# 3. Con token -> MICROSERVICIO A
Invoke-RestMethod "http://localhost:8080/api/microserviceA" `
    -Headers @{ Authorization = "Bearer $($login.token)" }

# 4. Información extra (usuario y rol que agregó el gateway)
Invoke-RestMethod "http://localhost:8080/api/microserviceA/info" `
    -Headers @{ Authorization = "Bearer $($login.token)" } | ConvertTo-Json
```

### Prueba rápida con curl (Bash / Linux / macOS)

```bash
TOKEN=$(curl -s -X POST http://localhost:8080/auth/login \
  -H "Content-Type: application/json" \
  -d '{"username":"admin","password":"admin123"}' \
  | sed -E 's/.*"token":"([^"]+)".*/\1/')

curl -i http://localhost:8080/api/microserviceA
curl -i -H "Authorization: Bearer $TOKEN" http://localhost:8080/api/microserviceA
curl -i -H "Authorization: Bearer $TOKEN" http://localhost:8080/api/microserviceA/info
```

Respuestas esperadas:

```
GET /api/microserviceA  (sin token)   -> 401 Unauthorized
GET /api/microserviceA  (con token)   -> 200 "MICROSERVICIO A"
```

---

## 6. Cómo funciona la validación del token

### Login firma el token

`Login/.../security/JwtService.java` crea un JWT **HS256** con:

```json
{
  "iss": "login-service",
  "sub": "admin",
  "role": "ADMIN",
  "iat": 1796412000,
  "exp": 1796415600
}
```

El claim `exp` se calcula con `app.jwt.expiration-minutes` (60 minutos por defecto).

### El Gateway lo valida

`api-gatewat/.../security/JwtAuthenticationFilter.java` es un `GlobalFilter` que se ejecuta antes del enrutamiento:

1. Si la ruta **no** empieza por `/api/`, deja pasar (`/auth/**`, `index.html`, CSS, JS).
2. Si es `/api/**`, exige `Authorization: Bearer <token>`.
3. Verifica la **firma** con el mismo secreto, el **issuer** (`login-service`) y la **expiración**.
4. Si algo falla, responde `401` con un JSON explicativo.
5. Si es válido, agrega `X-Auth-User` y `X-Auth-Role` a la petición y la reenvía.
6. `StripPrefix=2` convierte `/api/microserviceA/info` en `/info` antes de llamar al microservicio.

Microservice A **no valida el token**: confía en que el Gateway ya lo hizo. En un entorno real, el microservicio solo debe ser accesible desde la red interna.

### Configuración compartida

| Propiedad | Login | Gateway |
|---|---|---|
| Secreto | `app.jwt.secret` (`application.properties`) | `app.jwt.secret` (`application.yml`) |
| Emisor | `app.jwt.issuer=login-service` | `app.jwt.issuer=login-service` |
| Duración | `app.jwt.expiration-minutes=60` | — |

Los dos secretos **deben ser idénticos** y tener **al menos 32 caracteres** (256 bits) para HS256.
Si cambias uno, cambia el otro y reinicia ambos servicios.

### Rutas del Gateway

En `api-gatewat/api-gatewat/src/main/resources/application.yml`:

```yaml
spring:
  cloud:
    gateway:
      server:
        webflux:
          routes:
            - id: login-service
              uri: http://localhost:8081
              predicates:
                - Path=/auth/**
            - id: microservice-a
              uri: http://localhost:8082
              predicates:
                - Path=/api/microserviceA/**
              filters:
                - StripPrefix=2
```

> **Importante:** este proyecto usa Spring Boot **4.2** y Spring Cloud **2026.0.0** (Gateway **5.1**).
> En Gateway 5.x las rutas van bajo `spring.cloud.gateway.server.webflux.routes`, no bajo `spring.cloud.gateway.routes` como en versiones anteriores.

---

## 7. Archivos principales

### Login

| Archivo | Función |
|---|---|
| `controller/AuthController.java` | `POST /auth/login` y `GET /auth/health` |
| `service/AuthService.java` | Valida usuario/contraseña y genera la respuesta |
| `security/JwtService.java` | Crea y firma el JWT |
| `security/PasswordConfig.java` | Bean de `BCryptPasswordEncoder` |
| `model/User.java` | Entidad JPA |
| `repository/UserRepository.java` | Acceso a H2 |
| `config/DataInitializer.java` | Crea `admin` y `usuario` al arrancar |
| `exception/GlobalExceptionHandler.java` | Errores 400/401 en JSON uniforme |
| `application.properties` | Puerto, H2, secreto y expiración |

### API Gateway

| Archivo | Función |
|---|---|
| `security/JwtAuthenticationFilter.java` | Valida el JWT antes de enrutar |
| `config/JwtProperties.java` | Lee `app.jwt.*` |
| `config/CorsConfig.java` | CORS para un frontend en otro origen |
| `application.yml` | Rutas, puerto y secreto |
| `static/index.html` | Interfaz del laboratorio |
| `static/app.js` | Login, almacenamiento del token y llamadas |
| `static/styles.css` | Estilos |

### Microservice A

| Archivo | Función |
|---|---|
| `controller/MicroserviceAController.java` | `GET /` y `GET /info` |
| `application.properties` | Puerto 8082 |

---

## 8. Problemas comunes

| Síntoma | Causa / solución |
|---|---|
| `class, interface, or enum expected` al compilar | Maven está usando JDK 8. Usa `start-all.cmd` o apunta `JAVA_HOME` a un JDK 17+. |
| `Unable to load the mojo 'run' ... class file version 61.0 ... up to 52.0` | Maven está usando JDK 8 (`JAVA_HOME`). Usa `start-all.cmd`, o ejecuta `set JAVA_HOME=C:\Program Files\Microsoft\jdk-17.0.20.101-hotspot` antes de `mvnw.cmd`, o configura el SDK del proyecto en 17 si usas un IDE. |
| `401` al llamar `/api/microserviceA` | Falta el header `Authorization: Bearer <token>` o el token expiró. Vuelve a iniciar sesión. |
| `401 Token inválido o firma incorrecta` | El secreto o el issuer del Gateway no coinciden con los de Login. |
| El frontend dice “No se pudo conectar con el gateway” | Alguno de los tres servicios no está arrancado. Revisa los puertos 8080, 8081 y 8082. |
| `Port 8080 was already in use` | Otro proceso ocupa el puerto. Ciérralo o cambia `server.port`. |
| `ERR_CONNECTION_REFUSED` en `/auth/login` | Login no está arriba en el 8081. |
| El token expiró | Dura 60 minutos. Cambia `app.jwt.expiration-minutes` si quieres otra duración. |
| Los usuarios desaparecen | H2 está en memoria; se recrean en cada arranque de Login. |

---

## 9. Siguientes pasos para seguir aprendiendo

1. **Service Discovery**: añadir Eureka Server y registrar Login y Microservice A para usar `lb://login-service` en lugar de URLs fijas.
2. **Spring Cloud Config**: centralizar `application.yml` y los secretos.
3. **Roles y autorización**: exigir `role=ADMIN` para ciertas rutas (por ejemplo, con un filtro que lea el claim `role`).
4. **Tokens asimétricos (RS256)**: Login firma con una clave privada y el Gateway valida con la pública (JWK Set), sin compartir secretos.
5. **Refresh tokens** y revocación.
6. **Docker Compose** para levantar los tres servicios con un comando.
7. **Observabilidad**: Actuator, Micrometer, logs correlacionados y trazas.
8. **HTTPS** y despliegue de los microservicios en una red privada, exponiendo solo el Gateway.
9. **Rate limiting** y circuit breaker en el Gateway.

> Este laboratorio usa H2 en memoria y un secreto compartido en el código únicamente para que sea fácil de entender y ejecutar. No lo uses tal cual en producción.
