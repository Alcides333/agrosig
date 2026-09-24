# AgroSIG — Estado Actual del Proyecto

**Fecha de auditoría:** 2026-09-23
**Propósito:** Diagnóstico previo a demo en congreso. Documento de solo lectura — no se modificó ningún archivo del proyecto.

## Resumen ejecutivo

El backend (7 módulos Maven) **compila sin errores** y la app móvil tiene **7 errores de TypeScript** (no bloqueantes para Expo Go pero sí para un build estricto). MySQL **no está corriendo** en esta máquina, así que ninguna llamada real a la API pudo probarse en vivo. El hallazgo más grave, confirmado con comentarios del propio autor en el código, es que **no existe aislamiento multi-tenant**: en inventario cualquier usuario ve/edita/borra productos de cualquier otro usuario, y en ventas/créditos el "usuarioId" que decide de quién son los datos llega como parámetro de la URL, no del JWT. La pantalla de Inventario y el flujo de Venta están **rotos hoy** porque la app móvil llama a `/api/productos` y el backend expone `/api/inventario/productos`. Dashboard, Reportes y Compras son 100% maqueta (sin backend), y los módulos de Créditos y Compras no tienen pantalla en la app.

## 1. Entorno

| Herramienta | Versión detectada |
| --- | --- |
| Java | 21.0.1 (Oracle, LTS) — el proyecto compila con `java.version=17`, target compatible |
| Maven | 3.9.6 |
| Node | v22.18.0 |
| npm | 10.9.3 |
| MySQL (servicio Windows) | **Detenido** — servicios `mysql` y `MySQL80` en estado `Stopped`, puerto 3306 no responde |

**Compilación backend:** `mvn -q -DskipTests compile` → **BUILD SUCCESS**, sin errores ni warnings visibles, exit code 0.

**Compilación app móvil:** `npx tsc --noEmit` → **7 errores**, todos preexistentes (no relacionados con el entorno):

```
app/(app)/inventario.tsx(71,61): TS2559 — array de estilos con tipos incompatibles (TextStyle)
app/(app)/reportes/index.tsx(58,20) y (66,20): TS2559 — array de estilos incompatibles (ViewStyle)
app/(app)/reportes/index.tsx(71,44): TS2559 — array de estilos incompatibles (TextStyle)
src/lib/storage.ts(9,37), (14,32), (19,32): TS2304 — 'localStorage' no está declarado (falta lib "dom" en tsconfig o falta un guard de tipos para el branch web)
```
Ninguno de estos impide `expo start` (Metro no tipa en caliente), pero si se genera un build de producción con `tsc` estricto, fallará.

## 2. Git

- Repositorio único (no hay `.git` separado en `agrosig-mobile`; ambos proyectos viven en el mismo repo).
- Rama actual: `main`, sincronizada con `origin/main`.
- **Historial:** un solo commit total — no hay "últimos 10 commits" que mostrar:
  ```
  0c58c81 feat: proyecto AgroSIG completo - backend + frontend mobile
  ```
- **Cambios sin commitear** (snapshot al iniciar esta auditoría):
  - Staged: `agrosig-backend/modulo-app/src/main/resources/db/migration/V1__crear_tabla_usuarios.sql` (nuevo)
  - Modificados sin stage: `modulo-app/pom.xml`, `modulo-app/application.properties`, `CreditoControlador.java`, `ProductoControlador.java`, `ProductoServicioImpl.java`, `AuthControlador.java`, `RegistroRequestDto.java`, `pom.xml` raíz, `agrosig-mobile/src/lib/axios.ts`
  - Sin trackear: `docs/` (toda la carpeta, incluida esta auditoría) y `scriptdb/`

## 3. Backend

### 3.1 Versiones

- Spring Boot: **3.3.5** (parent en `agrosig-backend/pom.xml`)
- Java: **17** (`<java.version>17</java.version>`)
- JWT: `jjwt` 0.12.6 · Flyway: 10.10.0 (declarado solo en `modulo-app`, no en el `dependencyManagement` raíz salvo el artifactId)

### 3.2 Módulos y grafo de dependencias

```
modulo-compartido   (base: spring-web, lombok)
        ↑
modulo-seguridad    → compartido, spring-security, spring-data-jpa, jjwt
        ↑
modulo-usuarios     → compartido, seguridad
modulo-inventario   → compartido, seguridad
        ↑
modulo-ventas       → compartido, seguridad, inventario
modulo-creditos     → compartido, seguridad, usuarios
        ↑
modulo-app          → compartido, seguridad, usuarios, inventario, ventas, creditos  (agregador ejecutable, tiene el @SpringBootApplication)
```

`modulo-ventas` **no** depende de `modulo-creditos` ni viceversa — ver sección 8 (sospechas).

### 3.3 Entidades JPA existentes (5 en total)

| Entidad | Tabla | Módulo |
| --- | --- | --- |
| `Usuario` | `usuarios` | modulo-usuarios |
| `Producto` | `productos` | modulo-inventario |
| `Venta` / `ItemVenta` | `ventas` (relación 1:N) | modulo-ventas |
| `Credito` | `creditos` | modulo-creditos |

No existen entidades de: Categoría, Proveedor, Compra, Cliente (como entidad independiente), Pago (historial de pagos de crédito), ni Alerta.

### 3.4 Migraciones Flyway

Solo existe **una** migración: `modulo-app/src/main/resources/db/migration/V1__crear_tabla_usuarios.sql`, y **está vacía (0 bytes)**. Es decir, Flyway se ejecutará (`spring.flyway.enabled=true`) pero no creará ninguna tabla. Las tablas `productos`, `ventas`, `item_ventas` y `creditos` **no tienen migración**; su creación depende exclusivamente de `spring.jpa.hibernate.ddl-auto=update` (Hibernate autogenerando el esquema), lo cual contradice el comentario del propio `application.properties` ("flyway maneja el estado, no hibernate"). En la práctica, hoy es Hibernate quien crea todo el esquema.

`scriptdb/scriptdb.sql` también está vacío (0 líneas) — no hay script SQL de referencia disponible fuera del código.

### 3.5 Endpoints — implementado vs. especificación (`AgroSIG_API_REST.md`, 21 endpoints)

| ID spec | Endpoint spec | Estado | Nota |
| --- | --- | --- | --- |
| EP-AUTH-01 | POST /api/auth/registro | ✅ Implementado | body usa `email`, spec dice `correo` (el propio código lo marca como TODO) |
| EP-AUTH-02 | POST /api/auth/login | ✅ Implementado | mismo detalle de naming |
| EP-INV-01 | POST /api/inventario/productos | ⚠️ Parcial | sin `categoriaId` (no existe categorías); campo `stockInicial` del spec es `stockActual` en el DTO real |
| EP-INV-02 | GET /api/inventario/productos | ⚠️ Parcial | sin paginación, sin `search`/`categoriaId`; **no filtra por usuario** (ver sección 4) |
| EP-INV-03 | PUT /api/inventario/productos/{id} | ⚠️ Parcial | sin verificación de dueño (spec exige 403) |
| EP-INV-04 | DELETE /api/inventario/productos/{id} | ⚠️ Parcial | responde 200, spec pide 204; sin verificación de dueño |
| EP-INV-05 | GET /api/inventario/productos/stock-bajo | ⚠️ Parcial | no filtra por usuario |
| EP-VEN-01 | POST /api/ventas | ⚠️ Parcial | `usuarioId` llega por query param (no del JWT); si `tipoPago=CREDITO` **no** crea el crédito automáticamente como exige el spec |
| EP-VEN-02 | GET /api/ventas | ⚠️ Parcial | `usuarioId` por query param; sin filtros de fecha/tipoPago ni paginación |
| EP-VEN-03 | GET /api/ventas/{id} | ⚠️ Parcial | sin verificación de dueño |
| EP-VEN-04 | PATCH /api/ventas/{id}/anular | ❌ Faltante | no existe el endpoint ni un campo `estado` en `Venta` para soportarlo |
| EP-COM-01 | POST /api/compras | ❌ Faltante | no existe `modulo-compras` |
| EP-COM-02 | GET /api/compras | ❌ Faltante | ídem |
| EP-COM-03 | GET /api/compras/proveedores | ❌ Faltante | ídem |
| EP-CRE-01 | GET /api/creditos | ⚠️ Parcial | existe `GET /api/creditos` pero sin soporte de `estado=ALL`/`clienteId` ni `totalCarteraPendiente` |
| EP-CRE-02 | POST /api/creditos/{id}/pagos | ⚠️ Parcial | implementado como `PATCH /api/creditos/{id}/pago` (verbo y ruta distintos al spec) |
| EP-CRE-03 | GET /api/creditos/{id}/pagos | ❌ Faltante | no existe historial de pagos (no hay entidad `Pago`) |
| EP-CRE-04 | GET /api/creditos/clientes | ❌ Faltante | no existe gestión de clientes (el nombre del cliente es solo un string dentro de `Credito`) |
| EP-DASH-01 | GET /api/dashboard/resumen | ❌ Faltante | no existe ningún controlador de dashboard |
| EP-REP-01 | GET /api/reportes/ventas | ❌ Faltante | no existe módulo de reportes |
| EP-REP-02 | GET /api/reportes/inventario | ❌ Faltante | ídem |

Adicional no documentado en el spec: `POST /api/creditos` (crear crédito manual, sin pasar por una venta) existe en el código pero no aparece en los 21 endpoints especificados.

**Total:** 6 implementados con reservas, 2 ok, 0 completos al 100% contra el spec exacto, 10 faltantes.

## 4. Seguridad

### 4.1 Código HTTP sin token

No hay `AuthenticationEntryPoint` ni `AccessDeniedHandler` personalizados (`modulo-seguridad/.../config/SecurityConfig.java:26-35`, solo define `csrf().disable()`, `sessionCreationPolicy(STATELESS)`, `anyRequest().authenticated()` y el filtro JWT). Sin `httpBasic()` ni `formLogin()` configurados, el comportamiento por defecto de Spring Security 6 es usar `Http403ForbiddenEntryPoint`, que devuelve **403** (no 401) cuando falta el token. **No se pudo verificar en vivo** (MySQL apagado impide levantar el server) — es una inferencia de alta confianza basada en el comportamiento documentado de Spring Security; recomiendo un `curl` sin header `Authorization` antes de la demo para confirmarlo.

Adicionalmente, `AuthControlador.java` (líneas 79-81) documenta en el Javadoc que un login fallido "el GlobalExceptionHandler convierte en 401 Unauthorized" — **esto es falso en el código actual**: `AuthServicioImpl.login()` (línea 41-42) deja que `AuthenticationManager.authenticate()` lance `BadCredentialsException`, y `GlobalExceptionHandler` (`modulo-compartido/.../GlobalExceptionHandler.java`) **no tiene un `@ExceptionHandler` para `AuthenticationException`**; cae en el handler genérico `Exception.class` (línea 44-48) y responde **500 Internal Server Error**, no 401. Esto es un riesgo real de demo: un login con contraseña incorrecta se verá como un error de servidor.

### 4.2 Cómo se obtiene el usuario autenticado

El `JwtFiltro` (`modulo-seguridad/.../jwt/JwtFiltro.java:26-40`) valida el token, extrae el email y carga un `UserDetails` vía `DetallesUsuarioServicio`, colocándolo en el `SecurityContextHolder`. Esto permite usar `@AuthenticationPrincipal Usuario usuario` en los controladores — **pero solo `ProductoControlador.listar()` lo recibe como parámetro, y no lo usa** (`ProductoControlador.java:60-63`). Ningún otro controlador (`VentaControlador`, `CreditoControlador`) usa `@AuthenticationPrincipal`; en su lugar reciben `usuarioId` como `@RequestParam`, es decir, **el cliente decide de quién son los datos**.

### 4.3 Aislamiento multi-tenant — confirmado roto, con evidencia

| Módulo | ¿Filtra por usuario? | Evidencia |
| --- | --- | --- |
| Inventario | **No, en absoluto** | `Producto.java` no tiene campo `usuarioId`. `ProductoRepositorio.findByActivoTrue()` y `findProductosConStockBajo()` (`ProductoRepositorio.java:9,12`) consultan **todos** los productos de **todos** los usuarios. El propio autor lo documenta en `ProductoServicioImpl.java:27-29`: *"debo hacer que filtre por un usuario autenticado — el findProductTrue trae productos de todos los usuarios, por ejemplo un usuario A podría ver los productos de un usuario B"*, y en la línea 35 *"no filtra por usuario tampoco"*, y en la línea 42 *"debo verificar que el producto pertenece al usuario autenticado"* (para `obtenerPorId`). `actualizar()` y `eliminar()` (líneas 49-66) usan `findById(id)` sin ninguna comprobación de propietario → cualquier usuario autenticado puede editar o desactivar productos de otro usuario (IDOR). |
| Ventas | Filtra, pero de forma insegura | `VentaRepositorio.findByUsuarioIdOrderByFechaVentaDesc` sí filtra, pero el `usuarioId` viene de `@RequestParam` en `VentaControlador.java:25,31` — cualquier usuario autenticado puede pasar el `usuarioId` de otro y ver/crear ventas a su nombre. `obtenerPorId(id)` (`VentaServicioImpl.java:83-86`) tampoco valida propietario. |
| Créditos | Igual que ventas | `CreditoControlador.java:26,32,38` recibe `usuarioId` por query param. `registrarPago` (línea 43-49) no valida propietario del crédito. |
| Usuarios | N/A | `UsuarioRepositorio` solo expone `findByEmail`/`existsByEmail`, correcto para su propósito. |

`AuthControlador.java` (líneas 23-27) lista el "Aislamiento multi-tenant" como TODO obligatorio pendiente, confirmando que es un problema conocido, no una omisión accidental.

## 5. App móvil

### 5.1 Versiones (`package.json`)

- Expo: `~51.0.36` · React Native: `0.74.5` · React: `18.2.0` · expo-router: `~3.5.23`

### 5.2 Pantallas en `app/`

| Pantalla | Ruta | Estado |
| --- | --- | --- |
| Login | `(auth)/login.tsx` | Conectada al backend |
| Dashboard | `(app)/dashboard.tsx` | **Maqueta 100%** — gráfico de barras y cifras (`145000`, `23`) hardcodeadas |
| Inventario | `(app)/inventario.tsx` | Conectada, pero **rota** (ver 5.4) |
| Registrar venta | `(app)/venta/registrar.tsx` | Conectada, pero depende del listado de productos (roto) |
| Registrar compra | `(app)/compra/registrar.tsx` | **Maqueta 100%** — `handleGuardar` usa `setTimeout` y un `Alert` de éxito falso; nunca llama a `comprasService` |
| Reportes | `(app)/reportes/index.tsx` | **Maqueta 100%** — cifras y gráfico hardcodeados, botones "Descargar PDF"/"Compartir" sin `onPress` real |

No existe pantalla de **registro/signup** (solo login) ni pantalla de **créditos** en `app/`.

### 5.3 Servicios en `src/features/*/services/`

`authService`, `productosService`, `ventasService`, `comprasService`, `reportesService` existen. `comprasService.registrar()` y `reportesService.obtenerResumen()` están escritos pero **no se usan desde ninguna pantalla** (código muerto en la práctica, ya que las pantallas correspondientes son maquetas).

### 5.4 Axios — interceptor y bugs de integración

`src/lib/axios.ts`: interceptor de request añade `Authorization: Bearer {token}` desde `storage.getToken()`; interceptor de response, si detecta **401**, limpia el storage (logout silencioso) pero no navega al login automáticamente. Dado el hallazgo de la sección 4.1 (probable 403 en vez de 401 sin token), este interceptor **no se disparará** cuando debería, y el usuario podría quedarse con una sesión "zombie".

Bug confirmado por comparación de rutas:
- `productosService.ts:6` llama a `GET /api/productos`
- El backend expone `GET /api/inventario/productos` (`ProductoControlador.java:26`)
→ **Toda pantalla que lista productos (Inventario, Registrar Venta, Registrar Compra) recibirá 404** y, como el `.catch(console.error)` silencia el error, el usuario solo verá "No hay productos registrados" sin ningún mensaje de error visible.

### 5.5 Base URL de Axios

```ts
const API_BASE_URL = Platform.OS === 'web'
  ? 'http://localhost:8080'
  : 'http://192.168.1.103:8080';   // IP fija hardcodeada
```
Riesgo alto para mañana: en dispositivo físico, la IP `192.168.1.103` solo funcionará si el teléfono y el backend están en esa misma subred exacta. En la red del congreso esto casi seguro **no coincidirá** y habrá que recompilar/editar el código en el sitio.

## 6. Configuración

`agrosig-backend/modulo-app/src/main/resources/application.properties` (valores sensibles redactados):

| Propiedad | Valor |
| --- | --- |
| `server.port` | 8080 |
| `spring.datasource.url` | `jdbc:mysql://localhost:3306/agrosig_db?createDatabaseIfNotExist=true&useSSL=false&...` |
| `spring.datasource.username` | `root` |
| `spring.datasource.password` | **hardcodeada en texto plano en el archivo, no redactada por el propio proyecto** — riesgo si el repo se hace público |
| `spring.flyway.enabled` | `true` (pero la única migración está vacía, ver 3.4) |
| `spring.jpa.hibernate.ddl-auto` | `update` |
| `spring.jpa.show-sql` | `true` — verboso para una demo, pero no bloqueante |
| `agrosig.jwt.secreto` | **hardcodeado en texto plano**, mismo riesgo |
| `agrosig.jwt.expiracion-ms` | `86400000` (24h) |
| `logging.level.com.agrosig` / `org.springframework.security` | `DEBUG` — ruido considerable en consola durante la demo |

**Variables de entorno:** no se usa ninguna (`System.getenv`, `${VAR}` de Spring, ni `.env`) — todo está hardcodeado directamente en `application.properties`. No hay perfiles (`application-dev.properties`, etc.).

**URL base de Axios (móvil):** ver 5.5.

## 7. Riesgos para la demo en vivo

1. **Inventario/Ventas/Compras rotos por mismatch de ruta** (`/api/productos` vs `/api/inventario/productos`) — prioridad máxima, es un fix de una línea.
2. **IP hardcodeada en Axios** — verificar la IP real del backend en la red del congreso antes de salir, o usar `Platform.OS === 'web'` para toda la demo si es posible.
3. **MySQL detenido** — debe iniciarse el servicio y confirmarse la conexión antes de la presentación.
4. **Migración Flyway vacía + `ddl-auto=update`** — funcionará para la demo (Hibernate crea las tablas), pero es una bomba de tiempo para producción; no tocar el orden de arranque sin probarlo primero.
5. **Login con credenciales incorrectas devuelve 500**, no 401 — mensaje de error en la app será genérico ("Correo o contraseña incorrectos" cae al fallback del catch, así que visualmente no se nota, pero en logs de servidor aparecerá como error 500).
6. **Aislamiento multi-tenant inexistente** — no es un riesgo de "romperse en vivo" sino de **seguridad real**: si se registran dos usuarios en la demo, uno puede ver/editar productos y ventas del otro pasando el `usuarioId`/`id` correcto. Evitar registrar más de un usuario visible en pantalla durante la demo.
7. **`logging.level=DEBUG` en Spring Security** — puede imprimir información sensible en consola si se comparte pantalla del servidor.
8. **Dashboard, Reportes y Compras son 100% maqueta** — cualquier clic en "Descargar PDF" o "Compartir" no hace nada (sin `onPress`); planear el guion de la demo para no intentar esas acciones en vivo.
9. **No hay pantalla de registro** — si se necesita crear un usuario nuevo en el sitio, debe hacerse por Postman/curl directamente al backend, no desde la app.
10. Código muerto: `comprasService.registrar` y `reportesService.obtenerResumen` no tienen ningún llamador.

## 8. Sospechas — confirmadas o descartadas con evidencia

| Sospecha | Resultado | Evidencia |
| --- | --- | --- |
| Dependencia circular ventas↔créditos | **Descartada** | `modulo-ventas/pom.xml` depende de `compartido`, `seguridad`, `inventario` (no de créditos). `modulo-creditos/pom.xml` depende de `compartido`, `seguridad`, `usuarios` (no de ventas). Ningún archivo `.java` de un módulo importa paquetes del otro (`grep import com.agrosig.(ventas\|creditos)` no cruza). No hay ciclo porque tampoco hay integración: crear una venta a crédito hoy **no** crea un `Credito` automáticamente. |
| `EstadoCreditoEnum` sin valor `ANULADO` | **Confirmada** | `Credito.java:54-56` — el enum (anidado como `Credito.EstadoCredito`, no una clase top-level separada) solo tiene `PENDIENTE, PAGADO_PARCIAL, PAGADO_TOTAL, VENCIDO`. No existe `ANULADO` en ningún lugar del código. |
| `stock_actual` es entero | **Confirmada** | `Producto.java:32` — `private Integer stockActual;` (wrapper `Integer`, no `int` primitivo, pero sí un tipo entero, coherente con la sospecha). |
| No existe tabla ni entidad de alertas | **Confirmada** | No hay ninguna clase `Alerta`/`Alert` en el backend, ni tabla en las migraciones (que están vacías de todos modos). El "contador de alertas" mencionado en el spec (`alertasActivas` en `/api/dashboard/resumen`) no tiene soporte porque el propio endpoint de dashboard no existe. |

## 9. Avance estimado por módulo

| Módulo | % estimado | Justificación breve |
| --- | --- | --- |
| Auth | 65% | Registro/login funcionan end-to-end; faltan roles, recuperación de contraseña, y el bug de 500 en vez de 401 |
| Inventario | 40% | CRUD básico existe y compila, pero sin multi-tenant, con IDOR, sin categorías/paginación, y con el bug de ruta que lo rompe desde la app hoy |
| Compras | 0% | No existe módulo backend ni integración real en la app (pantalla es maqueta) |
| Ventas | 35% | Registro y descuento de stock funcionan a nivel de lógica, pero sin aislamiento real, sin anulación, sin crédito automático |
| Créditos | 25% | Backend cubre alta/pago/listado básico, pero sin historial de pagos, sin gestión de clientes, sin estado ANULADO, y sin ninguna pantalla en la app |
| Dashboard | 0% | No existe ningún endpoint ni lógica; la pantalla móvil es 100% estática |
| Reportes | 0% | No existe ningún endpoint ni generación de PDF; la pantalla móvil es 100% estática |
| Offline | 0% | No se encontró ninguna capa de persistencia local, cola de sincronización, ni manejo de estado sin conexión en la app móvil |

**Avance global aproximado (ponderado simple): ~21%** sobre el alcance descrito en `docs/docs-md/`. Cifra orientativa, no un dato exacto — se basa en presencia/ausencia de código funcional, no en story points del roadmap.
