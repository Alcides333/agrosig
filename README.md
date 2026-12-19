# AgroSIG

**Sistema de inventario, ventas y fiados para tiendas agropecuarias rurales**, con un backend REST en Java/Spring Boot y una app móvil en React Native.

![Java 17](https://img.shields.io/badge/Java-17-ED8B00?logo=openjdk&logoColor=white)
![Spring Boot 3.3.5](https://img.shields.io/badge/Spring%20Boot-3.3.5-6DB33F?logo=springboot&logoColor=white)
![MySQL 8](https://img.shields.io/badge/MySQL-8-4479A1?logo=mysql&logoColor=white)

### En 30 segundos

- **109 pruebas unitarias** (JUnit 5 + Mockito), con **100 % de cobertura de línea en 5 de los 6 paquetes `servicio`** y 96,6 % en el de ventas. JaCoCo rompe el build si alguno baja de 70 %.
- **Aislamiento multi-tenant**: el usuario siempre sale del token JWT, todas las consultas filtran por él y un recurso ajeno responde 404, no 403.
- **Bloqueo pesimista en los abonos** (`SELECT … FOR UPDATE`): dos abonos simultáneos no pueden dejar el saldo inconsistente, y una anulación concurrente no puede borrar un abono.
- **Dashboard en 46,6 ms de promedio** con 5.010 ventas de un usuario (medido en local; la meta es menos de 2 s).
- **Monolito modular** con 8 módulos Maven y dependencias en una sola dirección, listo para separar módulos si algún día hace falta.

---

## El problema

El proyecto nace de una necesidad real: el negocio de un familiar que vende concentrado e insumos agropecuarios en la zona rural de Córdoba.

En los municipios rurales de Córdoba (Colombia), muchas tiendas agropecuarias que venden concentrado para pollos y cerdos, vacunas e insumos llevan el negocio en un **cuaderno**: qué hay en bodega, qué se vendió y, sobre todo, **quién quedó debiendo** ("el fiado"). Eso trae tres problemas concretos:

- No se sabe cuándo se va a acabar un producto hasta que ya no hay.
- Las cuentas de los fiados se pierden o se discuten, y no hay forma fácil de ver quién está atrasado.
- No hay una cifra clara de cuánto se vendió ni de cuánto se ganó.

El usuario tipo usa WhatsApp, no es técnico y tiene **señal de internet mala o inexistente**. Por eso la app usa textos sencillos, botones grandes y mensajes claros cuando no hay conexión, y tiene planeado un modo sin conexión.

## Estado del proyecto

| Área | Estado | Detalle |
|---|---|---|
| Backend: autenticación, inventario, ventas, compras, fiados y abonos, dashboard | ✅ Terminado | 109 pruebas unitarias, smoke test de 140 casos contra el backend real |
| Backend: reportes PDF | 📋 Planeado | Bloque (f) del plan |
| App: login y registro | ✅ Conectado a la API | |
| App: inventario, categorías y formulario de producto | ✅ Conectado a la API | |
| App: registrar venta (contado y fiado), historial, detalle y anulación | ✅ Conectado a la API | |
| App: dashboard | 🟡 A medias | La pantalla muestra **datos de ejemplo**; el endpoint `GET /api/dashboard/resumen` ya existe y está probado |
| App: reportes | 🟡 A medias | Gráfica con **datos de ejemplo** |
| App: registrar compra | 🟡 Maqueta | La pantalla existe pero **no envía nada al backend** |
| App: cartera de fiados y abonos | 🟡 Sin pantalla | La API está lista; falta la pantalla |
| Modo sin conexión (guardar sin señal y sincronizar después) | 📋 Planeado | Bloque (i) del plan |
| Despliegue en la nube | 📋 Planeado | Hoy solo corre en local |

> La app se actualizó a Expo SDK 58 y **todavía no se ha probado en un celular después de esa actualización**. Esa prueba y sus correcciones son el siguiente bloque.

## Funcionalidades del backend

- **Autenticación con JWT:** registro e inicio de sesión. Contraseñas con BCrypt y token con vigencia de 24 horas. Sin token, o con un token inválido o vencido, la respuesta es 401.
- **Aislamiento multi-tenant:** cada tienda solo ve sus propios datos. El id del usuario **siempre** sale del token, nunca de la URL ni del cuerpo de la petición. Todas las consultas filtran por usuario. Si se pide un recurso de otro usuario, la respuesta es **404 y no 403**, para no revelar que existe.
- **Inventario:**
  - Productos y categorías, con búsqueda y filtro por categoría.
  - Estado de stock calculado (`NORMAL`, `STOCK_BAJO`, `SIN_STOCK`) y lista de productos con stock bajo.
  - Desactivar en vez de borrar (borrado lógico).
- **Ventas de contado y fiadas:**
  - El precio se toma del producto, no del cliente. El costo de compra se guarda en cada ítem como costo histórico, para calcular la ganancia real.
  - Si no hay stock suficiente, responde 409 y se deshace toda la venta (`@Transactional`).
  - Una venta fiada crea su crédito en la misma transacción.
  - **Anulación:** devuelve el stock. Si el fiado no tiene abonos, también lo anula. Si ya tiene abonos, rechaza la anulación con 409.
- **Compras con rollback:**
  - El proveedor es opcional. Cada compra sube el stock y actualiza el costo del producto al último valor.
  - Primero se validan **todos** los ítems y solo después se toca el stock. Un ítem inválido en cualquier posición no deja cambios, además del rollback de la transacción.
- **Fiados y abonos:**
  - Cartera con filtro por estado y por cliente, y total pendiente consolidado.
  - Los abonos son **inmutables**: la entidad es `@Immutable` y el repositorio no tiene métodos para editar ni borrar.
  - El abono debe ser mayor que 0 y no puede superar el saldo.
  - **Bloqueo pesimista** (`PESSIMISTIC_WRITE`, `SELECT … FOR UPDATE`): dos abonos simultáneos no pueden pasar el chequeo de saldo con el mismo valor. Además, una anulación de venta no puede borrar un abono que llegue al mismo tiempo.
- **Job de fiados vencidos:**
  - Tarea `@Scheduled` diaria a las 7:00 a. m., hora de Bogotá.
  - Es un único `UPDATE` masivo, idempotente: la segunda ejecución marca 0.
  - Nunca toca fiados pagados ni anulados.
- **Dashboard:**
  - Ventas de hoy y del mes, ganancia estimada del mes y productos sin stock o con stock bajo.
  - Total que le deben al negocio, últimos 5 movimientos, número de alertas y ventas de los últimos 7 días.
  - Medido en local con 5.010 ventas de un usuario: **46,6 ms de promedio**; con unas 10.000 ventas en la tabla: **62,0 ms** (la meta es menos de 2 s).
- **Errores consistentes:**
  - Todas las respuestas usan el mismo formato: `exito`, `mensaje`, `datos` y `timestamp`.
  - Códigos: 400 por validación, 401 sin sesión, 404 si no existe, 409 si se viola una regla de negocio y 500 con un mensaje genérico, sin stack traces.
  - Los mensajes están en español sencillo ("El abono es mayor a lo que le deben: $ 70.000").

## Stack

**Backend** (`agrosig-backend/pom.xml`)

| Tecnología | Versión |
|---|---|
| Java | 17 |
| Spring Boot (Web, Data JPA, Security, Validation) | 3.3.5 |
| JJWT | 0.12.6 |
| MySQL (conector `mysql-connector-j`) | MySQL 8 |
| Flyway (`flyway-core`, `flyway-mysql`) | la que trae Spring Boot 3.3.5 |
| Lombok | la que trae Spring Boot 3.3.5 |
| JUnit 5 + Mockito (`spring-boot-starter-test`) | la que trae Spring Boot 3.3.5 |
| JaCoCo | 0.8.12 |

**App móvil** (`agrosig-mobile/package.json`)

| Tecnología | Versión |
|---|---|
| Expo SDK | ^58.0.19 |
| React Native | 0.88.0 |
| React | 19.3.0 |
| Expo Router | ~58.0.26 |
| TypeScript | ~6.0.3 |
| Zustand (estado) | ^4.5.2 |
| Axios (HTTP) | ^1.7.2 |
| React Hook Form + Zod (formularios y validación) | ^7.52.1 / ^3.23.8 |
| expo-secure-store (token) | ~58.0.2 |
| react-native-gifted-charts (gráficas) | ^1.4.22 |

Android mínimo: 7.0 (API 24), el mínimo que exigen Expo SDK 58 y React Native 0.88.

## Arquitectura

El backend es un **monolito modular**: una sola aplicación Spring Boot dividida en módulos Maven, cada uno con sus capas (controlador → servicio → repositorio → entidad) y sus DTOs. Las dependencias entre módulos van en **una sola dirección** y no hay ciclos (Maven los rechaza).

```mermaid
flowchart TD
    app["modulo-app<br/>arranque, dashboard,<br/>migraciones Flyway"]
    ventas["modulo-ventas"]
    compras["modulo-compras"]
    creditos["modulo-creditos<br/>(fiados, clientes, abonos, job)"]
    inventario["modulo-inventario<br/>(productos, categorías)"]
    usuarios["modulo-usuarios<br/>(registro, login)"]
    seguridad["modulo-seguridad<br/>(JWT, filtro, usuario autenticado)"]
    compartido["modulo-compartido<br/>(ApiRespuesta, excepciones, CORS)"]

    app --> ventas
    app --> compras
    app --> creditos
    app --> inventario
    app --> usuarios
    ventas --> inventario
    ventas --> creditos
    compras --> inventario
    creditos --> usuarios
    usuarios --> seguridad
    inventario --> seguridad
    seguridad --> compartido
```

*Por simplicidad, el diagrama no dibuja todas las flechas: todos los módulos de negocio dependen también de `modulo-seguridad` y `modulo-compartido`, y `modulo-app` depende de todos.*

**¿Por qué un monolito modular y no microservicios?**

- Es un proyecto de un solo desarrollador, con un MVP como meta. Los microservicios agregarían despliegues, red y consistencia distribuida sin un beneficio real en esta etapa.
- Una sola base de datos permite transacciones ACID simples. Por ejemplo, una venta fiada descuenta stock y crea el crédito en la misma transacción.
- Queda **preparado para separarse**: cada módulo tiene sus capas y sus tablas. `Credito` referencia la venta por `ventaId` (un `Long`), no por la entidad `Venta`. Separar un módulo exigiría reemplazar sus dependencias directas (por ejemplo, ventas → inventario) por llamadas entre servicios, pero los límites ya están marcados.

**App móvil:**
- Expo Router para la navegación por archivos.
- Un servicio por funcionalidad en `src/features/<modulo>/`.
- Todas las llamadas pasan por una sola instancia de Axios, que adjunta el token. La URL del backend sale de la variable `EXPO_PUBLIC_API_URL` y nunca está escrita en el código.
- El token se guarda solo en `expo-secure-store`.

## Cómo correrlo en local

### Requisitos

- JDK 17 o superior y Maven 3 (el proyecto no trae Maven Wrapper).
- MySQL 8, con el usuario `root`, que es el que usa `application.properties`.
- Node.js y npm.
- Para la app: Expo Go compatible con SDK 58 en un celular Android, en la misma red Wi-Fi que el computador.

### 1. Base de datos

La URL de conexión incluye `createDatabaseIfNotExist=true`, así que basta con tener MySQL corriendo. Si prefieres crearla a mano:

```sql
CREATE DATABASE agrosig_db CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
```

Al arrancar, Flyway crea las tablas con las migraciones `V1` a `V8`. Hibernate solo valida el esquema (`ddl-auto=validate`).

### 2. Variables de entorno del backend

```bash
cp agrosig-backend/.env.example agrosig-backend/.env
```

Completa `agrosig-backend/.env` con tus propios valores (este archivo está en `.gitignore`):

- `DB_PASSWORD`: la contraseña de tu MySQL local.
- `JWT_SECRET`: una cadena aleatoria de **al menos 32 caracteres**, porque se usa como clave HMAC. Por ejemplo, la salida de `openssl rand -hex 48`.

### 3. Backend

Spring no lee el `.env` por sí solo; hay que cargarlo en el entorno antes de arrancar.

**Windows (PowerShell):** el script carga el `.env`, verifica MySQL, compila y arranca:

```powershell
.\scripts\start-demo.ps1
```

**Linux / macOS:**

```bash
cd agrosig-backend
set -a; source .env; set +a
mvn -pl modulo-app -am install -DskipTests
cd modulo-app && mvn spring-boot:run
```

El backend queda en `http://localhost:8080`. Para comprobar que responde, este login con un usuario inexistente debe devolver 401:

```bash
curl -i -X POST http://localhost:8080/api/auth/login \
  -H "Content-Type: application/json" \
  -d '{"email":"nadie@ejemplo.com","contrasena":"NoExiste123*"}'
```

### 4. App móvil

```bash
cd agrosig-mobile
npm ci
cp .env.example .env
```

En `agrosig-mobile/.env`, pon la IP local de tu computador en `EXPO_PUBLIC_API_URL`, por ejemplo `http://192.168.1.100:8080`. En Windows, `scripts/ip-local.ps1` te muestra la línea exacta. Después:

```bash
npx expo start
```

y escanea el código QR con Expo Go.

### 5. Pruebas

```bash
cd agrosig-backend
mvn test          # pruebas unitarias + regla de cobertura JaCoCo
```

Con el backend corriendo, `scripts/smoke-test.ps1` (PowerShell) recorre el flujo completo contra la API real. `scripts/limpiar-smoke.ps1` borra después los usuarios de prueba que deja.

## Resumen de la API

Todas las rutas, salvo `/api/auth/**`, exigen `Authorization: Bearer <token>`. Formato de respuesta:

```json
{ "exito": true, "mensaje": "Venta registrada exitosamente", "datos": { }, "timestamp": "..." }
```

| Método | Ruta | Qué hace |
|---|---|---|
| POST | `/api/auth/registro` | Crea una cuenta y devuelve el token |
| POST | `/api/auth/login` | Inicia sesión y devuelve el token |
| GET | `/api/inventario/productos?search=&categoriaId=` | Lista productos con su estado de stock |
| GET | `/api/inventario/productos/stock-bajo` | Productos con stock bajo |
| GET | `/api/inventario/productos/{id}` | Detalle de un producto |
| POST / PUT / DELETE | `/api/inventario/productos[/{id}]` | Crear, editar o desactivar un producto |
| GET / POST / PUT / DELETE | `/api/inventario/categorias[/{id}]` | CRUD de categorías |
| POST | `/api/ventas` | Registra una venta de contado o fiada |
| GET | `/api/ventas?periodo=hoy\|semana\|mes` | Historial de ventas |
| GET | `/api/ventas/{id}` | Detalle de una venta |
| PATCH | `/api/ventas/{id}/anular` | Anula la venta y devuelve el stock |
| POST | `/api/compras` | Registra una compra (sube stock y actualiza costo) |
| GET | `/api/compras?desde=&hasta=&proveedorId=` | Historial de compras |
| GET | `/api/compras/{id}` | Detalle de una compra |
| GET / POST / PUT / DELETE | `/api/compras/proveedores[/{id}]` | CRUD de proveedores |
| GET | `/api/creditos?estado=&clienteId=` | Cartera de fiados con total pendiente |
| GET | `/api/creditos/{id}` | Detalle de un fiado |
| POST | `/api/creditos/{id}/pagos` | Registra un abono |
| GET | `/api/creditos/{id}/pagos` | Historial de abonos |
| GET / POST / PUT | `/api/creditos/clientes[/{id}]` | Clientes del negocio |
| GET | `/api/dashboard/resumen` | Cifras del dashboard |

La especificación completa está en [`docs/docs-md/AgroSIG_API_REST.md`](docs/docs-md/AgroSIG_API_REST.md).

## Calidad

- **109 pruebas unitarias** (JUnit 5 + Mockito) sobre las reglas de negocio de los servicios, con 0 fallos. Las pruebas que dependen de la fecha usan un `Clock` fijo: borde de medianoche en Bogotá frente a UTC, fin de mes, fin de año y 29 de febrero.
- **Regla de cobertura que rompe el build:** JaCoCo exige al menos **70 % de cobertura de línea** en cada paquete `servicio`. Si uno baja, `mvn test` falla y nombra el paquete.

| Módulo | Pruebas | Cobertura de línea del paquete `servicio` |
|---|---|---|
| modulo-inventario | 22 | 100 % (71/71) |
| modulo-ventas | 14 | 96,6 % (86/89) |
| modulo-creditos | 26 | 100 % (50/50) |
| modulo-compras | 20 | 100 % (67/67) |
| modulo-usuarios | 6 | 100 % (15/15) |
| modulo-app (dashboard) | 14 | 100 % (55/55) |
| modulo-seguridad | 7 | No tiene paquete `servicio`; se prueban el filtro JWT, el usuario autenticado y el manejo de errores de seguridad |
| modulo-compartido | 0 | — |

- **Smoke test de punta a punta** (`scripts/smoke-test.ps1`): 140 casos contra el backend y MySQL reales. Cubre aislamiento entre dos usuarios (404), acceso sin token (401), stock insuficiente (409), rollback de compras, abonos, anulaciones y las cifras exactas del dashboard.
- **Flyway:** el esquema evoluciona solo con migraciones versionadas (`V1`–`V8`). Una migración ya aplicada nunca se edita; cada cambio es una versión nueva.
- **Hook de pre-commit** (`scripts/hooks/pre-commit`): corre `mvn test` y `npx tsc --noEmit` y bloquea el commit si algo falla. Se activa una vez con `git config core.hooksPath scripts/hooks`.

## Cómo se desarrolló

- **Por bloques, con una rama por bloque.** Cada bloque se trabaja en `feat/<bloque>`, creada desde `main`, y yo lo integro a `main` después de revisarlo. El orden y el alcance de cada bloque están en [`docs/PLAN_DESARROLLO.md`](docs/PLAN_DESARROLLO.md).
- **Reglas del proyecto en `CLAUDE.md`.** Ahí están escritas las decisiones técnicas que resuelven las ambigüedades de la especificación (códigos HTTP, aislamiento multi-tenant, qué pasa al anular una venta con abonos, etc.), las convenciones de código y las pautas de experiencia de uso para el campo.
- **Desarrollo asistido por IA, con control.** Escribí la especificación (SRS, requisitos no funcionales, casos de uso, modelo de datos, API) y las reglas de `CLAUDE.md`, y tomé las decisiones de diseño. Buena parte del código la escribió **Claude Code** (asistente de programación de Anthropic) siguiendo esas reglas. Ningún bloque se integra sin pasar por:
  1. pruebas unitarias nuevas para las reglas de negocio que toca;
  2. el smoke test contra el backend real;
  3. una revisión automática del diff (seguridad/OWASP, aislamiento multi-tenant, transacciones, rendimiento), con un subagente definido en `.claude/agents/revisor.md`;
  4. mi revisión antes de integrar a `main`.
- **Registro honesto de cada bloque.** [`docs/PROGRESO.md`](docs/PROGRESO.md) anota qué se hizo, qué se probó de verdad, qué **no** se probó, qué hallazgos tuvo la revisión y qué decisiones o desviaciones quedaron pendientes.

## Siguientes pasos

1. **Prueba en celular** de la app con Expo SDK 58 y corrección de lo que aparezca.
2. **Terminar la app:** registrar compra conectada, pantalla de cartera con abonos y dashboard con datos reales.
3. **Reportes PDF** de ventas, inventario, cartera y ganancias.
4. **Modo sin conexión:** guardar ventas y compras en el celular y sincronizarlas al volver la señal, sin duplicados (id generado en el celular como clave de idempotencia).
5. **Seguridad y rendimiento:**
   - límite de intentos de login;
   - control de concurrencia en el stock;
   - paginación;
   - pruebas de carga con k6;
   - revisión contra el OWASP API Security Top 10.
6. **Despliegue:** backend y MySQL en la nube con HTTPS y app en Google Play (prueba interna).

## Autor

**Alcides Mejía**: Ingeniería de Sistemas, Universidad de Córdoba (Colombia).

- GitHub: [github.com/Alcides333](https://github.com/Alcides333)
- [LinkedIn: pendiente]

## Licencia

Proyecto de portafolio. El código es visible para su evaluación; todos los derechos reservados © 2026 Alcides Mejía.
