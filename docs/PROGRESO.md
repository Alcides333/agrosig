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

## Pantalla de registro (móvil)

**Qué se hizo:**
- Backend: `RegistroRequestDto` sube el mínimo de contraseña de 6 a 8 caracteres (HU-AUTH-01 CA-01). `AuthServicioImpl` cambia el mensaje de correo duplicado al texto exacto de HU-AUTH-01 CA-02: **"Este correo ya tiene una cuenta registrada"**.
- Mobile: `AppInput` gana una prop `error?: string` (borde rojo + texto de ayuda debajo del campo) — se reutiliza también en los formularios de producto y categoría.
- `app/(auth)/registro.tsx` (nuevo): nombre, correo, nombre del negocio (opcional), contraseña y confirmar contraseña, con `AppInput isPassword` (mostrar/ocultar ya existente). Validación en el formulario (correo con regex, contraseña ≥ 8, confirmación coincide) mostrada en el campo exacto, no solo `Alert.alert`. Anti doble envío con `AppButton loading`. Al registrarse, autologin (`useAuthStore().login`) y redirige al dashboard. Si el backend responde 409 por correo duplicado, el mensaje se muestra en el campo de correo.
- `app/(auth)/login.tsx`: enlace "¿No tienes cuenta? Regístrate"; `registro.tsx` tiene el enlace de vuelta "¿Ya tienes cuenta? Inicia sesión".
- Se corrigieron tildes en `login.tsx` (Gestión, Contraseña, Correo electrónico, Olvidé) y se cambió el subtítulo a "Gestión de Inventario Agropecuario", pedido explícito del usuario.

## Bloque 2 — Inventario (productos y categorías)

**Qué se hizo — backend:**
- Migración `V3__crear_tabla_categorias.sql` (nueva, no se tocan V1/V2): tabla `categorias` (`UNIQUE(usuario_id, nombre)`, FK a `usuarios`) y `productos.categoria_id BIGINT NULL` con FK a `categorias(id) ON DELETE SET NULL` + índice.
- Módulo `categorias` completo dentro de `modulo-inventario` (mismo módulo que productos): entidad, repositorio, DTOs, servicio, controlador en `/api/inventario/categorias` (CRUD con `UsuarioAutenticado`, mismo mecanismo del bloque 1).
- **Duplicados solo entre activos:** `crear`/`actualizar` producto validan nombre duplicado contra `activo=true` únicamente (`existsByUsuarioIdAndNombreIgnoreCaseAndActivoTrue`), así un producto desactivado no bloquea recrear uno con el mismo nombre. Verificado manualmente: crear → desactivar → volver a crear con el mismo nombre da 201, no 409.
- **Reactivación de categorías:** como `categorias` tiene `UNIQUE(usuario_id, nombre)` a nivel de BD (sin importar `activa`), crear una categoría con el nombre de una ya desactivada la reactiva (mismo id, actualiza descripción) en vez de fallar. Verificado manualmente: mismo `id` antes y después, `activa=true`, descripción actualizada.
- **Nombre de categoría sin N+1:** `ProductoServicioImpl` carga las categorías del usuario una sola vez en un `Map<Long,String>` (`mapaNombresCategorias`) para resolver `categoriaNombre` en listados, no una consulta por producto.
- `Producto` gana `categoriaId` (valida que la categoría exista y sea del usuario, si no 404 — mismo aislamiento multi-tenant que el resto). `ProductoRespuestaDto` reemplaza `stockBajo` por `estado` (`NORMAL`/`STOCK_BAJO`/`SIN_STOCK`, calculado en `ProductoMapper` según la regla 11 de CLAUDE.md) y agrega `categoriaId`/`categoriaNombre`.
- `GET /api/inventario/productos` acepta `search` (nombre, `LIKE` case-insensitive) y `categoriaId` opcionales vía una única `@Query` JPQL con patrón `:param IS NULL OR ...`. **Sin paginación** (el spec documenta `Pageable`, pero CLAUDE.md no la exige para este bloque y se mantiene la lista plana existente — decisión documentada, ver Desviaciones).

**Qué se hizo — móvil:**
- `productosService.ts`: corregido el bug pedido explícitamente — llamaba a `/api/productos` (404 siempre); ahora usa `/api/inventario/productos`. Se agregan `crear`, `actualizar`, `eliminar`, `obtenerPorId`, `listar({search, categoriaId})`.
- `src/features/categorias/` (nuevo): tipos y servicio, mismo patrón que productos.
- `src/lib/currency.ts` (nuevo): `formatearMiles`/`parsearMiles` — el campo de precio siempre guarda un `number` limpio en el estado de React (se parsea en cada tecla), nunca un string con puntos; probado explícitamente (ver abajo).
- **Unidad de medida:** selector con opciones fijas (`bulto, kg, unidad, litro, saco, frasco`), por defecto `bulto`, en vez de texto libre.
- `app/(app)/inventario.tsx` (reescrita): buscador con debounce (dispara desde 2 caracteres), filtro por categoría, botón "Agregar producto", `RefreshControl` (pull-to-refresh, no existía), estados cargando (`ActivityIndicator`) / vacío / error con Reintentar, badge de estado (NORMAL/STOCK_BAJO/SIN_STOCK) con color, toca para editar, mantener presionado para desactivar (con confirmación). Se recarga automáticamente al volver a la pantalla (`useFocusEffect`). De paso corrige el error de TypeScript conocido (`CurrencyText.style` no aceptaba array — se tipó como `StyleProp<TextStyle>`).
- `app/(app)/producto/formulario.tsx` (nuevo): crea y edita en la misma pantalla (`?id=`). Stock inicial editable solo al crear; en edición se muestra de solo lectura (HU-INV-03 CA-02: el stock solo cambia por ventas/compras). Precio de compra/venta con teclado numérico y formato de miles en vivo. Enlace a "Gestionar categorías".
- `app/(app)/categorias/index.tsx` (nuevo): lista + formulario inline para crear/editar, desactivar con confirmación.

**Prueba explícita del parseo de moneda (pedida específicamente):** se probó `formatearMiles`/`parsearMiles` con Node fuera de React Native (son funciones puras): formateo con separador de miles correcto (`95000` → `"95.000"`), simulación de escritura tecla por tecla ("9","5","0","0","0") mantiene el valor en estado como número limpio `95000` (`typeof === "number"`), el valor final que se enviaría al backend nunca es `"95.0"` ni string, y el round-trip formatear→parsear no pierde dígitos. Los 4 casos relevantes pasaron.

**Compilación y bundling (verificación real, no solo tipos):**
- `mvn clean install`: BUILD SUCCESS, 7 módulos, sin errores.
- Migración `V3` verificada igual que en el bloque 1: base temporal `agrosig_verificacion` vacía → Flyway aplica V1+V2+V3 → `ddl-auto=validate` pasa → se borra la base temporal → recién entonces se aplicó a `agrosig_db` real (confirmado: los datos preexistentes siguen intactos).
- `npx tsc --noEmit` en `agrosig-mobile`: **cero errores en todos los archivos tocados**. Quedan 5 errores preexistentes sin relación con este bloque (`reportes/index.tsx` ×2, `storage.ts` ×3 por `localStorage` sin guard) — no se tocaron, son del backlog opcional del bloque 8. (De paso se corrigió 1 de los 7 errores originales del audit: el de `CurrencyText` en `inventario.tsx`.)
- `npx expo export --platform android`: bundle completo exitoso, 1034 módulos, incluye todas las pantallas nuevas — confirma que no hay errores de import/sintaxis a nivel de bundling, más allá del chequeo de tipos.
- **No se probó interactivamente en un celular ni emulador** (no hay uno disponible en este entorno) — ver sección de verificación manual pendiente abajo.

**Smoke test — resultado real:** `scripts/smoke-test.ps1` ampliado a 30 casos (16 del bloque 1 + 14 nuevos), corrido dos veces seguidas contra el backend real: **30/30 casos OK en ambas corridas**, exit code 0. Nuevos casos: categoría duplicada → 409, producto con categoría trae `categoriaNombre` correcto, producto duplicado (mismo usuario, incluye solo activos) → 409, búsqueda por nombre, filtro por categoría, B no ve ni puede editar/borrar la categoría de A (404), y los tres estados de stock (`NORMAL`/`STOCK_BAJO`/`SIN_STOCK`) calculados correctamente.

## Desviaciones pendientes de CLAUDE.md (documentadas, no resueltas esta noche)

- **`ApiRespuesta`** sigue usando `exito`/`mensaje`/`datos` en vez de `success`/`mensaje`/`data` que pide la regla 3 de CLAUDE.md. Se agregó `timestamp` (cambio aditivo). Decisión tomada explícitamente con el usuario: renombrar los campos tocaría también 6 archivos de la app móvil (incluido el login, el único flujo que hoy funciona de punta a punta), y el riesgo no se justificaba la noche antes de la demo. Revisar después de la demo.
- La contraseña de MySQL sigue siendo la misma (`[ver .env]`), ahora fuera del código fuente pero sin rotar. Fuera de alcance de esta noche.
- **Paginación de `GET /api/inventario/productos`:** el spec de `AgroSIG_API_REST.md` documenta `Pageable` (page/size/content/totalElements); se mantuvo la lista plana existente por simplicidad, ya que CLAUDE.md no la exige para este bloque. Revisar si el catálogo de productos crece mucho para la demo.
- **`GET /api/inventario/productos/{id}`** ya existía desde el bloque 1 (se agregó ahí para el chequeo de dueño), así que ya cumple el pendiente que listaba CLAUDE.md item 16 para este bloque.

## Verificación manual pendiente (celular, no se pudo probar interactivamente desde aquí)

1. **Login → Registro:** desde el login, tocar "¿No tienes cuenta? Regístrate", llenar el formulario (probar un correo repetido para ver el mensaje exacto en el campo, y una contraseña de menos de 8 caracteres), confirmar que registra y entra directo al dashboard.
2. **Inventario:** abrir Inventario, probar el buscador (escribir 2+ letras de un producto existente), el filtro por categoría, el botón "Agregar producto", tocar un producto para editarlo, mantener presionado para desactivarlo (debe pedir confirmación) y hacer pull-to-refresh.
3. **Formulario de producto:** crear uno nuevo con categoría y sin categoría, escribir precios y confirmar que se ve el separador de miles mientras se escribe; editar uno existente y confirmar que el stock inicial aparece de solo lectura.
4. **Categorías:** desde el ícono en el header de Inventario, crear una categoría, editarla (tocar la fila) y desactivarla (confirmación), y confirmar que ya no aparece en el filtro de Inventario ni en el selector del formulario de producto.

## Pendientes / siguiente bloque

- Bloque 3 (Compras y proveedores) no se ha iniciado — pendiente de confirmación del usuario antes de avanzar.
- Limpiar (o no) los usuarios/productos/créditos de prueba del smoke test en `agrosig_db` (ahora también incluye categorías de prueba) — pendiente de decisión del usuario; ya se acordó que el bloque 7 tendrá `scripts/limpiar-smoke.ps1` para esto.
