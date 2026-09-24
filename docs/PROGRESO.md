# AgroSIG — Progreso

## Bloque 0 — Preparación

**Qué se hizo:**
- `scripts/ip-local.ps1`, `scripts/start-demo.ps1`, `scripts/smoke-test.ps1` (nuevos).
- `agrosig-backend/.env` (no versionado) + `.env.example` (versionado) con `DB_PASSWORD`/`JWT_SECRET`.
- `agrosig-mobile/.env` (no versionado) + `.env.example` con `EXPO_PUBLIC_API_URL`.
- `agrosig-mobile/src/lib/axios.ts`: la URL base ahora sale de `EXPO_PUBLIC_API_URL`; si falta en un dispositivo físico, se muestra `console.warn` explícito en vez de caer en silencio a `localhost`.
- `.vscode/launch.json` (nuevo, no versionado — `.vscode/` ya estaba en `.gitignore`): configuración `java` para `com.agrosig.AgroSigApplication` con `envFile` apuntando a `agrosig-backend/.env`, para poder arrancar/depurar desde VS Code sin pasar por `start-demo.ps1`.
- `.gitignore`: se agregó `agrosig-backend/.env`.

**Qué se probó (real, no supuesto):**
- `scripts/ip-local.ps1` corrido en esta máquina: detectó `192.168.1.101` correctamente.
- `scripts/start-demo.ps1` corrido contra la base real `agrosig_db`: verifica MySQL80, carga `.env`, compila e instala los módulos, lanza el backend en una ventana nueva, y confirma que responde en `http://localhost:8080`. Resultado: **todos los pasos PASS**, exit code 0.

## Bloque 1 — Seguridad multi-tenant

**Qué se hizo:**
- Mecanismo centralizado de usuario autenticado: `UsuarioPrincipal` (implementa `UserDetails`, con `id`) y `UsuarioAutenticado` (`@Component`, método `obtenerId()`) en `modulo-seguridad`. `DetallesUsuarioServicioImpl` ahora retorna `UsuarioPrincipal` en vez del `User` genérico de Spring Security. Los controladores de `inventario`, `ventas` y `creditos` inyectan `UsuarioAutenticado` y ya no reciben `usuarioId` por `@RequestParam` ni usan el `@AuthenticationPrincipal Usuario` roto que tenía `ProductoControlador`.
- `JwtAuthenticationEntryPoint` (401) y `AccesoDenegadoHandler` (403) nuevos en `modulo-seguridad`, conectados en `SecurityConfig.exceptionHandling(...)` — corrige el bug de que una petición sin token devolvía 403 en vez de 401. JSON escrito a mano (sin Jackson, que no está en compile-scope en ese módulo), con el mismo formato que `ApiRespuesta` (`exito`/`mensaje`/`datos`/`timestamp`).
- `SeguridadExceptionHandler` (`@RestControllerAdvice`, `modulo-seguridad`, `@Order(Ordered.HIGHEST_PRECEDENCE)`) — mapea `AuthenticationException` a 401 con mensaje exacto `"Correo o contraseña incorrectos"`, corrigiendo el bug de que login con contraseña incorrecta devolvía 500.
- `JwtFiltro` ahora envuelve la validación/carga de usuario en `try/catch`: un token con usuario inexistente o cualquier error ya no revienta con 500, simplemente deja el request sin autenticar (el `AuthenticationEntryPoint` responde 401 normalmente).
- `GlobalExceptionHandler` (`modulo-compartido`): `NegocioException` ahora mapea a 409 (antes 400) — corrige duplicado en registro, stock insuficiente, crédito ya pagado, pago mayor al saldo. El catch-all de `Exception` ya no filtra `ex.getMessage()` al cliente; loguea el error real server-side (`@Slf4j`) y responde un mensaje genérico fijo.
- `ApiRespuesta` gana el campo `timestamp` (aditivo). **Se decidió no renombrar `exito`/`datos` a `success`/`data` esta noche** — ver "Desviaciones pendientes" abajo.
- `Producto` gana `usuarioId`. `ProductoRepositorio`/`VentaRepositorio`/`CreditoRepositorio` ganan `findByIdAndUsuarioId(...)`; toda consulta de estos tres módulos ahora filtra por usuario. Recurso de otro usuario → 404 (no 403), sin revelar que existe.
- Fix adicional (mismo bug, mismo bloque): `VentaServicioImpl.registrar()` ya no busca el producto de cada ítem con `findById` sin filtrar — ahora usa `findByIdAndUsuarioId`, así que un usuario no puede registrar una venta contra un producto ajeno.
- Migraciones Flyway: `V1__crear_tabla_usuarios.sql` (antes vacía, 0 bytes) se llenó con el esquema completo de las 5 tablas tal como existían en `agrosig_db` (tomado literal de `SHOW CREATE TABLE`), sin `usuario_id` en `productos`. `V2__agregar_usuario_id_a_productos.sql` (nueva) agrega esa columna. **Excepción documentada a "nunca editar una migración existente":** `V1` tenía 0 bytes y nunca se había aplicado en ningún entorno (el `flyway_schema_history` de `agrosig_db` ya tenía un `BASELINE` automático en versión 1 desde antes de esta sesión, así que Flyway nunca la ejecutó aquí tampoco). Se llenó para que una instalación desde cero (otra máquina, o esta si se recrea la base) funcione igual. `application.properties`: `ddl-auto` pasó de `update` a `validate`.
- Secretos fuera del código: `spring.datasource.password` y `agrosig.jwt.secreto` ahora son `${DB_PASSWORD}`/`${JWT_SECRET}`, leídos de `agrosig-backend/.env` (no versionado). **Se generó una clave JWT nueva** (la anterior quedó en el historial de git y se considera comprometida). `logging.level.org.springframework.security` bajó de `DEBUG` a `INFO`.

**Verificación de la migración en base vacía (antes de tocar cualquier módulo Java):** se creó `agrosig_verificacion` (vacía), se apuntó el backend ahí con `ddl-auto=validate`, Flyway aplicó `V1` y `V2` en orden ("Successfully applied 2 migrations... now at version v2"), Hibernate `validate` pasó sin errores, la app arrancó en 3.8s. Se borró `agrosig_verificacion` al terminar. Después se corrió `mvn clean install` desde la raíz: **BUILD SUCCESS, sin errores en los 7 módulos**.

**Aplicación real en `agrosig_db` (con datos de prueba preexistentes):** el producto de prueba "Maiz Amarillo x50kg" no tenía `usuario_id`; se asignó a `usuario_id=1` (Alcides Mejia) porque la venta y el crédito de prueba que ya existían pertenecen a ese usuario y el item_venta de esa venta ya referenciaba justo ese producto. Confirmado tras la migración: los 2 usuarios, 1 producto, 1 venta, 1 item_venta y 1 crédito de prueba preexistentes siguen intactos.

**Smoke test — resultado real:** `scripts/smoke-test.ps1` corrido dos veces seguidas contra el backend real (arrancado con `start-demo.ps1`): **16/16 casos OK en ambas corridas**, exit code 0. Casos cubiertos: registro y login de dos usuarios, GET protegido sin token → 401, login con password incorrecto → 401 con mensaje exacto, A crea un producto, B no lo ve en su listado, B recibe 404 en GET/PUT/DELETE sobre el producto de A, B recibe 404 al registrar una venta referenciando el producto de A, A crea un crédito, B recibe 404 al intentar pagarlo, y se confirma que el saldo del crédito de A no cambió tras el intento fallido de B.

Durante la verificación se encontró y corrigió un bug en el propio script (`smoke-test.ps1`, no en el backend): `Invoke-WebRequest` en PowerShell 5.1 no llena `$_.ErrorDetails.Message` en respuestas de error como sí lo hace `Invoke-RestMethod` — se cambió a leer el cuerpo directamente del stream de la respuesta. También se encontró un problema de comparación con el caracter "ñ" en el literal del script (probable interpretación ANSI vs UTF-8 de PowerShell 5.1 al parsear el .ps1) — se resolvió construyendo el caracter con `[char]0x00F1` en vez de escribirlo literal en el archivo.

**Nota:** el smoke test dejó datos de prueba en `agrosig_db` (2 pares de usuarios `smoketestA_*`/`smoketestB_*` con sus productos y crédito de prueba, de las dos corridas). No se borraron porque son datos reales creados por una herramienta automatizada sobre la base de datos, y CLAUDE.md pide no ejecutar acciones destructivas sobre la BD sin confirmación explícita. Se limpiarán naturalmente en el bloque 7 (datos de demo con perfil `demo`), o antes si se pide.

## Desviaciones pendientes de CLAUDE.md (documentadas, no resueltas esta noche)

- **`ApiRespuesta`** sigue usando `exito`/`mensaje`/`datos` en vez de `success`/`mensaje`/`data` que pide la regla 3 de CLAUDE.md. Se agregó `timestamp` (cambio aditivo). Decisión tomada explícitamente con el usuario: renombrar los campos tocaría también 6 archivos de la app móvil (incluido el login, el único flujo que hoy funciona de punta a punta), y el riesgo no se justificaba la noche antes de la demo. Revisar después de la demo.
- La contraseña de MySQL sigue siendo la misma (`[ver .env]`), ahora fuera del código fuente pero sin rotar. Fuera de alcance de esta noche.

## Pendientes / siguiente bloque

- Bloque 2 en adelante no se ha iniciado — pendiente de confirmación del usuario antes de avanzar.
- Limpiar (o no) los usuarios/productos/créditos de prueba del smoke test en `agrosig_db` — pendiente de decisión del usuario.
