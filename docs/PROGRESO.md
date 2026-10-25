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

**Ajuste de UX pedido:** además de "mantener presionado" para desactivar un producto en Inventario, se agregó un botón visible "Desactivar" (ícono + texto) en cada tarjeta — un usuario del campo no descubre gestos ocultos.

## Bloque 3 (Compras) — omitido por decisión explícita del usuario

Se salta por tiempo; se retoma después del bloque 4 si alcanza. No hay pantalla de registrar compra conectada todavía (sigue siendo maqueta, como ya documentaba `docs/ESTADO_ACTUAL.md`).

## Bloque 4 — Ventas (contado, crédito, anulación, historial)

**Qué se hizo — backend:**
- Migración `V4__clientes_y_anulacion_venta.sql` (nueva, no se tocan V1-V3): tabla `clientes` (`usuario_id` NN FK a `usuarios`, `nombre`, `telefono`, `activo`), `ventas.cliente_id` (FK a `clientes`) + `ventas.estado` (`ACTIVA`/`ANULADA`, default `ACTIVA`), `creditos.cliente_id` (FK a `clientes`) y se agregó `ANULADO` al enum nativo `creditos.estado` (regla 6 de CLAUDE.md, vía `ALTER ... MODIFY COLUMN`). Verificada en base temporal (`agrosig_verificacion`, vacía) antes de aplicarla a `agrosig_db`: Flyway aplicó V1-V4 en orden, `ddl-auto=validate` pasó, arranque en 6.4s.
- `Cliente` nueva entidad mínima (`id`, `usuarioId`, `nombre`, `telefono`, `activo`) dentro de `modulo-creditos` (el módulo dueño de clientes/créditos según el modelo de datos). `ClienteControlador` en `/api/creditos/clientes` (ruta ya prevista en el spec original), con `crear`/`listar` únicamente — CRUD completo (editar cliente, cartera) queda para el bloque 5, que es donde CLAUDE.md lo ubica.
- **`modulo-ventas` ahora depende de `modulo-creditos`** (permitido explícitamente por la regla 15 de CLAUDE.md: "ventas puede depender de inventario y creditos"; no crea ciclos, `creditos` sigue sin depender de `ventas`).
- `VentaServicioImpl.registrar`: si `clienteId` viene informado, valida que el cliente pertenezca al usuario (404 si no); una venta `CREDITO` sin cliente responde 409 ("Debes seleccionar un cliente para una venta a crédito (fiado)"). Precio y costo histórico sin cambios respecto al bloque anterior (ya cumplía la regla 4 desde antes). Si la venta es a crédito, se crea automáticamente el `Credito` con `saldo = total`, `clienteId`/`ventaId` enlazados y `fechaVencimiento = hoy + diasParaPagar` (por defecto 30, ajustable desde la app).
- `VentaServicioImpl.anular` (nuevo, `PATCH /api/ventas/{id}/anular`, `@Transactional`): 404 si la venta no es del usuario; 409 si ya estaba `ANULADA`; si tiene un crédito asociado con `montoPagado > 0`, 409 con el mensaje exacto de la regla 6 de CLAUDE.md ("Esta venta tiene abonos registrados; gestiona el crédito primero") **sin tocar nada** (se revisa antes de mutar cualquier dato); si no tiene abonos, revierte el stock de cada ítem y marca el crédito asociado (si existe) como `ANULADO`.
- `GET /api/ventas` acepta `?periodo=hoy|semana|mes` (ventanas móviles: hoy = fecha de hoy, semana = últimos 7 días, mes = últimos 30 días — el spec no fija el criterio exacto, se documenta aquí la decisión). `GET /api/ventas/{id}` (ya existía desde el bloque 1) ahora también sirve como el detalle con ítems que pedía este bloque.

**Qué se hizo — móvil:**
- `src/features/clientes/` (nuevo): tipos y servicio (`listar`, `crear`).
- `app/(app)/venta/registrar.tsx` (reescrita): buscador de producto con resultados en vivo (filtra la lista ya cargada, sin ida y vuelta al servidor por cada tecla), carrito con varios productos (+/− por producto, quitar, subtotales, total siempre visible arriba de los botones), segmentado Contado/Fiado, selector de cliente existente o formulario de "+ Nuevo cliente" sin salir de la pantalla, días para pagar (default 30) con la fecha límite calculada mostrada como texto. Advierte y bloquea agregar al carrito si la cantidad supera el stock disponible (regla 5 de CLAUDE.md), antes de intentar guardar. Anti doble envío con `AppButton loading`.
- `app/(app)/venta/historial.tsx` (nuevo): chips de filtro Hoy/Semana/Mes/Todas, lista con `RefreshControl`, estados cargando/vacío/error, ventas anuladas se muestran atenuadas con etiqueta.
- `app/(app)/venta/[id].tsx` (nuevo): detalle con ítems, badge de tipo de pago y estado, botón "Anular venta" (solo si sigue activa) con `Alert` de confirmación explícita antes de la acción irreversible; si el backend responde 409 (por ejemplo, tiene abonos), se muestra el mensaje exacto del servidor.
- `dashboard.tsx`: nuevo acceso rápido "Historial de Ventas".
- `inventario.tsx`: botón visible "Desactivar" (ícono + texto) en cada tarjeta de producto, además del gesto de mantener presionado que ya existía — pedido explícito para que la acción sea descubrible sin gestos ocultos.
- Se encontraron y corrigieron dos bugs preexistentes de tipos al reutilizar `AppCard` con arrays de estilos (`style={[...]}`): `AppCard.style` estaba tipado como `ViewStyle` en vez de `StyleProp<ViewStyle>` — igual que el bug ya conocido de `CurrencyText`. Arreglarlo de paso también corrigió 2 de los errores de TypeScript preexistentes en `reportes/index.tsx` que estaban documentados como pendientes del bloque 8. También se corrigió `AppButton`: la variante `outline` pintaba el texto en blanco sobre fondo transparente (invisible) porque nunca se había usado antes en la app; ahora usa el color primario, igual que el borde.

**Compilación y verificación:**
- `mvn clean install`: BUILD SUCCESS, 7 módulos (incluye la nueva dependencia `modulo-ventas → modulo-creditos`, sin ciclos).
- Migración V4 verificada en base temporal antes de aplicarse a `agrosig_db` real (ver arriba).
- `npx tsc --noEmit`: cero errores en todo lo tocado; solo quedan los 3 de `storage.ts` (fuera de alcance, bloque 8 opcional) — bajó de 5 a 3 gracias al fix de `AppCard`.
- `npx expo export --platform android`: bundle exitoso, confirma que no hay errores de import/sintaxis en las pantallas nuevas.
- **No se probó interactivamente en celular/emulador** — no hay uno disponible en este entorno; ver verificación manual pendiente abajo.

**Smoke test — resultado real:** ampliado a 48 casos (30 anteriores + 18 nuevos de ventas), corrido dos veces seguidas contra el backend real: **48/48 en ambas corridas**, exit code 0. Durante la primera corrida un caso falló por un error de aritmética en el propio script (esperaba que el stock volviera a 10 tras anular, sin contar que un caso anterior ya había vendido 2 unidades más del mismo producto a crédito) — no era un bug del backend; se corrigió el valor esperado en el script y se confirmó. Casos nuevos cubren: venta de contado baja el stock, venta con stock insuficiente responde 409 y no cambia el stock (rollback real, verificado con una consulta posterior, no asumido), venta a crédito sin cliente → 409, crear cliente y vender a crédito crea el crédito automático con el monto correcto, usuario B no puede anular la venta de A (404), anular revierte el stock exacto, anular una venta ya anulada → 409, anular una venta con abonos → 409 con el mensaje exacto de CLAUDE.md, y anular una venta a crédito sin abonos marca el crédito como `ANULADO`.

## Desviaciones pendientes de CLAUDE.md (documentadas, no resueltas esta noche)

- **`ApiRespuesta`** sigue usando `exito`/`mensaje`/`datos` en vez de `success`/`mensaje`/`data` que pide la regla 3 de CLAUDE.md. Se agregó `timestamp` (cambio aditivo). Decisión tomada explícitamente con el usuario: renombrar los campos tocaría también 6 archivos de la app móvil (incluido el login, el único flujo que hoy funciona de punta a punta), y el riesgo no se justificaba la noche antes de la demo. Revisar después de la demo.
- La contraseña de MySQL sigue siendo la misma (`[ver .env]`), ahora fuera del código fuente pero sin rotar. Fuera de alcance de esta noche.
- **Paginación de `GET /api/inventario/productos`:** el spec de `AgroSIG_API_REST.md` documenta `Pageable` (page/size/content/totalElements); se mantuvo la lista plana existente por simplicidad, ya que CLAUDE.md no la exige para este bloque. Revisar si el catálogo de productos crece mucho para la demo.
- **`GET /api/inventario/productos/{id}`** ya existía desde el bloque 1 (se agregó ahí para el chequeo de dueño), así que ya cumple el pendiente que listaba CLAUDE.md item 16 para este bloque.
- **Bloque 3 (Compras) saltado por decisión explícita del usuario, retomado como bloque (b) de `docs/PLAN_DESARROLLO.md`** — la pantalla de registrar compra sigue siendo una maqueta sin conectar.

## Cambio de fase: sin demo, plan de desarrollo completo

Ya no hay fecha límite de demo. `CLAUDE.md` se limpió del objetivo/alcance/plan de la noche específicos del congreso CONASIE (conservando decisiones técnicas, reglas de trabajo, convenciones, automatización, datos de demo y experiencia de uso), y se agregó la regla de pruebas unitarias JUnit 5 + Mockito por bloque (RNF-MAN-02, ≥70% en capa de servicio). Nuevo `docs/PLAN_DESARROLLO.md` con el desarrollo completo en bloques (a)-(l), derivados de `docs/docs-md/` real (compras/proveedores, créditos/cartera, dashboard, reportes PDF, offline, push, seguridad/rendimiento, despliegue).

**Fix de zona horaria de raíz (`America/Bogota`), no solo en el filtro de período:**
- Se confirmó por búsqueda que había 8 llamadas a `LocalDateTime.now()`/`LocalDate.now()` en 5 archivos del backend, todas usando la zona por defecto de la JVM, sin ninguna referencia explícita a `America/Bogota` en el código (a pesar de que la convención ya estaba escrita en CLAUDE.md).
- Nuevo bean `Clock` (`RelojConfig`, `modulo-compartido`, `Clock.system(ZoneId.of("America/Bogota"))`), inyectado por constructor en `VentaServicioImpl`, `CreditoServicioImpl`, `JwtAuthenticationEntryPoint` y `AccesoDenegadoHandler`. `CreditoMapper.toEntidad` ahora recibe `ahora` como parámetro en vez de llamar `LocalDateTime.now()` internamente (sigue siendo un mapper estático puro).
- `ApiRespuesta.timestamp` cambió de `LocalDateTime` a `Instant` (estándar para timestamps de API, no depende de zona) — así no hace falta inyectar nada en un DTO plano.
- **No se agregó `hibernate.jdbc.time_zone`** (riesgo de doble ajuste con los `LocalDateTime` ya calculados en hora Colombia). En su lugar, `TimeZone.setDefault(TimeZone.getTimeZone("America/Bogota"))` como primera línea de `main()` en `AgroSigApplication.java`, más `spring.jackson.time-zone=America/Bogota`.
- `spring-boot-starter-test` (JUnit 5 + Mockito) se declaró una sola vez en el `pom.xml` raíz (bajo `<dependencies>`, no `<dependencyManagement>`) para que los 7 módulos lo hereden automáticamente — primera vez que se agrega al proyecto.

**`?periodo=` del historial de ventas pasa a ser de calendario, no ventana móvil:** `semana` ahora es el lunes de la semana actual (`TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY)`), `mes` es el día 1 del mes actual (`withDayOfMonth(1)`), ambos calculados con el `Clock` en `America/Bogota`. Reemplaza la ventana móvil de 7/30 días del bloque 4.

**Pruebas unitarias nuevas — primera vez que se agregan al proyecto:** `VentaServicioImplTest` (JUnit 5 + Mockito), 4 casos con `Clock.fixed(...)` capturando el argumento `desde` vía `ArgumentCaptor`: domingo por la noche → lunes de esa misma semana; lunes a las 00:00 → ese mismo lunes (borde inclusive); cualquier día del mes → día 1 de ese mes; último día del mes a las 23:59 → día 1 de ese mismo mes (no el siguiente). **Los 4 pasan** (`mvn test` en `modulo-ventas`: `Tests run: 4, Failures: 0, Errors: 0`).

**Verificación empírica real (no asumida):** con el backend corriendo, se registró una venta real contra `agrosig_db` y se consultó directamente con el cliente `mysql`. Hora del sistema al registrar: `2026-09-24 14:44:34`. `fechaVenta` en la respuesta de la API: `2026-09-24T14:44:34.5762411`. Valor guardado en `ventas.fecha_venta` (consultado con `mysql`): **`2026-09-24 14:44:34.576241`** — coincide exactamente, sin desfase. Nota honesta: esta máquina ya tenía configurada la zona del sistema operativo en `SA Pacific Standard Time` (UTC-05:00, mismo offset que Bogotá todo el año, sin horario de verano), así que esta prueba confirma que el fix no introduce un doble ajuste ni rompe nada — no prueba por sí sola que existiera un desfase real antes del fix en esta máquina en particular. La corrección de fondo (independencia de la zona por defecto del sistema operativo donde corra el servidor, relevante para el despliegue en la nube del bloque (k)) queda demostrada por los 4 tests unitarios con reloj fijo, no por esta única corrida.

**Smoke test:** ampliado a 51 casos (48 anteriores + 3 nuevos: `periodo=hoy`/`semana`/`mes` incluyen la venta a crédito recién creada, verificando el cableado end-to-end — el borde exacto de calendario ya lo cubren los tests unitarios con reloj fijo). Corrido dos veces seguidas: **51/51 en ambas corridas**, exit code 0.

## Infraestructura de calidad (skills, subagente revisor, hook de pre-commit)

**Qué se hizo:**
- `.claude/skills/modulo-backend/SKILL.md`, `.claude/skills/pantalla-movil/SKILL.md`, `.claude/skills/rendimiento/SKILL.md` — cada una deriva el procedimiento del código real de los bloques 1-4 (no de ejemplos genéricos), y remiten a `CLAUDE.md` en vez de repetirlo (piden explícitamente la sección "Experiencia de uso para el campo" por referencia, no copiada).
- `.claude/agents/revisor.md` — subagente de solo lectura (`Read, Grep, Glob, Bash, ReportFindings`) que revisa el diff de un bloque contra los patrones reales del proyecto (aislamiento multi-tenant primero, luego OWASP, transacciones, zona horaria, códigos HTTP, rendimiento, cobertura de pruebas, migraciones, ortografía) y entrega hallazgos con `ReportFindings`, priorizados, sin modificar nada.
- `CLAUDE.md`: nueva regla en "Reglas de trabajo" — correr el subagente `revisor` antes de cada commit de bloque y corregir los hallazgos críticos.
- `scripts/hooks/pre-commit` (versionado, `chmod +x`): corre `mvn test` en `agrosig-backend` y `npx tsc --noEmit` en `agrosig-mobile`; bloquea el commit (exit 1) si cualquiera falla. **Instalación (una vez, manual — no se activó automáticamente):**
  ```
  git config core.hooksPath scripts/hooks
  ```
- **Se corrigieron los 3 errores de TypeScript preexistentes en `storage.ts`** (`localStorage` sin guard de tipos, documentados desde `docs/ESTADO_ACTUAL.md` y pendientes desde el bloque 2) — fue necesario para que el hook de `tsc --noEmit` fuera funcional desde el primer commit y no bloqueara todo permanentemente. Se agregó una declaración ambiental mínima (`declare const localStorage: {...}`) en vez de habilitar la lib `"dom"` completa en `tsconfig.json` (evita traer todos los globals del navegador a una app React Native). `npx tsc --noEmit` en el proyecto completo: **cero errores**, por primera vez.

**Qué se probó (real):**
- El hook se corrió directamente dos veces: una en el estado limpio actual (`mvn test` + `tsc --noEmit`, ambos OK, exit 0) y otra con un archivo Java deliberadamente roto agregado temporalmente (`RotoTemporal.java`, borrado inmediatamente después) — confirmó que bloquea con exit 1 y un mensaje claro antes de llegar a `tsc`. No se instaló (`git config core.hooksPath`) en esta sesión; queda como paso manual del usuario.
- No se corrió el subagente `revisor` todavía sobre un diff real (se acaba de crear) — se usará a partir del próximo bloque, según la nueva regla de `CLAUDE.md`.

## Verificación manual pendiente (celular, no se pudo probar interactivamente desde aquí)

1. **Login → Registro:** desde el login, tocar "¿No tienes cuenta? Regístrate", llenar el formulario (probar un correo repetido para ver el mensaje exacto en el campo, y una contraseña de menos de 8 caracteres), confirmar que registra y entra directo al dashboard.
2. **Inventario:** abrir Inventario, probar el buscador (escribir 2+ letras de un producto existente), el filtro por categoría, el botón "Agregar producto", tocar un producto para editarlo, el botón visible "Desactivar" en cada tarjeta (debe pedir confirmación) y hacer pull-to-refresh.
3. **Formulario de producto:** crear uno nuevo con categoría y sin categoría, escribir precios y confirmar que se ve el separador de miles mientras se escribe; editar uno existente y confirmar que el stock inicial aparece de solo lectura.
4. **Categorías:** desde el ícono en el header de Inventario, crear una categoría, editarla (tocar la fila) y desactivarla (confirmación), y confirmar que ya no aparece en el filtro de Inventario ni en el selector del formulario de producto.
5. **Nueva venta:** buscar un producto, agregarlo al carrito con +/−, agregar un segundo producto, confirmar que el total se actualiza. Probar Contado (con y sin nombre de cliente) y Fiado (elegir un cliente existente y también crear uno nuevo sin salir de la pantalla), ajustar los días para pagar y confirmar que la fecha límite mostrada cambia. Intentar vender más cantidad de la que hay en stock y confirmar que avisa antes de dejar agregar al carrito.
6. **Historial de ventas:** desde el dashboard, tocar "Historial de Ventas", probar los filtros Hoy/Semana/Mes/Todas, tocar una venta para ver el detalle, anular una venta de contado (debe pedir confirmación y devolver el stock) y verificar que una venta ya anulada no vuelve a mostrar el botón de anular.

## Bloque (a1) — Correcciones técnicas

**Contexto:** limitación temporal del usuario (sin buen internet para probar en celular) hizo adelantar la parte técnica del bloque (a) y el bloque (e) completo, dejando la prueba manual en celular (ahora "(a2)") pausada hasta después de (h) (actualizar Expo). `docs/PLAN_DESARROLLO.md` se actualizó con el split y el nuevo orden canónico: (a1) → (e) → (h) → (a2) → (b) → (c) → (d) → (f) → (g) → (i) → (j) → (k0) → (k) → (l).

**Qué se hizo:**
- `scripts/ip-local.ps1`, `scripts/smoke-test.ps1`, `scripts/start-demo.ps1` re-guardados en UTF-8 **con BOM** (`Set-Content -Encoding UTF8` en PowerShell 5.1 agrega BOM) — corrige el mojibake ("MÃ³dulos" en vez de "Módulos") que se veía al correrlos en esta máquina con PowerShell 5.1. `ip-local.ps1` gana el switch `-Raw` (imprime solo la IP, sin texto decorativo, para que otro script la capture).
- Migración `V5__indices_ventas_creditos_usuario_id.sql` (nueva, no se tocan V1-V4): `CREATE INDEX idx_ventas_usuario_id`/`idx_creditos_usuario_id` — el hallazgo ya estaba documentado en `.claude/skills/rendimiento/SKILL.md` desde el bloque de infraestructura de calidad.
- `scripts/limpiar-smoke.ps1` (nuevo, pendiente desde el bloque 1): borra usuarios `email LIKE 'smoketest%'` y sus datos en el orden `items_venta → creditos → ventas → productos → categorias → clientes → usuarios` (orden verificado contra el grafo de FK real de V1-V4, no el conceptual). La contraseña de MySQL nunca se pasa como argumento de `mysql.exe`: se escribe a un archivo `--defaults-extra-file` temporal, borrado en un bloque `finally` con `-WhatIf:$false` explícito (necesario porque el `-WhatIf` ambiental de PowerShell se propaga también a `Set-Content`/`Remove-Item`, no solo a nuestro propio `$PSCmdlet.ShouldProcess`, y sin ese override el archivo de opciones nunca se escribía — se encontró y corrigió probándolo de verdad, no se asumió). `[CmdletBinding(SupportsShouldProcess)]` para `-WhatIf`/`-Confirm`; todos los `DELETE` van en una sola transacción (`START TRANSACTION; ...; COMMIT;`).
- `scripts/dev.ps1` (nuevo): orquesta `start-demo.ps1` + `ip-local.ps1 -Raw` + actualiza (o crea) la línea `EXPO_PUBLIC_API_URL` en `agrosig-mobile/.env` preservando el resto del archivo + lanza `npx expo start -c`.
- `.claude/skills/modulo-backend/SKILL.md`: el paso de verificar una migración en base temporal ya no dice "editar y revertir `application.properties`" sino sobrescribir con la variable de entorno `SPRING_DATASOURCE_URL` (más seguro, cero archivos tocados); se agregó el recordatorio de mantener `scripts/limpiar-smoke.ps1` al día si una tabla nueva tiene `usuario_id`.

**Qué se probó (real):**
- BOM verificado con lectura de bytes (`efbbbf` al inicio) en los 3 scripts re-guardados, y corriendo `ip-local.ps1` para confirmar visualmente que ya no hay mojibake.
- Migración V5 verificada en base temporal `agrosig_verificacion` junto con V6 (ver bloque `fix(ventas)` abajo): `Successfully applied 6 migrations`, `Started AgroSigApplication`, **sin tocar `application.properties`** (solo variables de entorno del proceso). Base temporal borrada al terminar.
- `scripts/limpiar-smoke.ps1 -WhatIf` corrido contra `agrosig_db` real: mostró el conteo real por tabla sin borrar nada (encontró 22 usuarios `smoketest*` acumulados de corridas anteriores de este proyecto). Corrido después sin `-WhatIf` (con `-Confirm:$false` para el modo no interactivo): borró los 22 usuarios y sus 15 ventas / 21 créditos / 37 productos / 7 categorías / 5 clientes / 15 ítems de venta relacionados; una segunda corrida con `-WhatIf` confirmó "No hay usuarios 'smoketest\*' para borrar". Más adelante en este mismo bloque se usó otra vez para limpiar los 2 usuarios que dejó la corrida completa de `smoke-test.ps1` (ver abajo) — funcionó igual la segunda vez, con datos nuevos.
- `scripts/dev.ps1`: no se corrió de punta a punta (el paso final, `expo start -c`, es interactivo y queda fuera de lo que se puede verificar en este entorno), pero sus dos piezas sí se probaron por separado y de verdad: `start-demo.ps1` (arranca el backend, usado para el smoke test de este mismo bloque) y `ip-local.ps1 -Raw` (devuelve solo la IP). La sintaxis completa del script se verificó parseándola con el tokenizer de PowerShell.

## `fix(ventas)` — precio_compra como costo histórico del ítem

**Qué se hizo:** al diseñar el caso feliz de "venta de contado" para las pruebas del bloque (e), se encontró que la regla 4 de `CLAUDE.md` ("se copia al ítem junto con `precio_compra` como costo histórico") nunca se implementó: `ItemVenta` no tenía ese campo, solo `precioUnitario`. Esto también bloqueaba la regla 12 (ganancia estimada), necesaria para el dashboard del bloque (d).
- Migración `V6__agregar_precio_compra_a_items_venta.sql`: `ALTER TABLE items_venta ADD COLUMN precio_compra DECIMAL(10,2) NULL` — **nullable a propósito**: las ventas registradas antes de esta migración no tienen forma de reconstruir ese costo retroactivamente, y no se backfillea con un valor inventado.
- `ItemVenta.precioCompra` (entidad), `.precioCompra(producto.getPrecioCompra())` en `VentaServicioImpl.registrar()`, y el campo correspondiente en `VentaRespuestaDto.ItemVentaRespuestaDto`/`VentaMapper.toItemDto`.
- Se anotó en `docs/PLAN_DESARROLLO.md` (bloque (d)) que el cálculo de `gananciaEstimadaMes` debe excluir los ítems con `precio_compra` NULL y que la respuesta del dashboard debe indicar cuántas ventas quedaron fuera del cálculo por esa razón, para que el dato no sea engañoso — queda pendiente de implementar en el bloque (d), esto solo lo deja anotado.

**Qué se probó:** migración V6 verificada junto con V5 en la misma base temporal (`agrosig_verificacion`, V1-V6 aplicadas en orden, `ddl-auto=validate` OK). El comportamiento en sí (que `item.precioCompra` queda igual a `producto.precioCompra` tras `registrar()`) se cubre con un test nuevo en el bloque (e) de abajo, no en este commit (el subagente `revisor` señaló esto explícitamente al revisar el diff, y se confirmó que ya estaba planeado).

## Bloque (e) — Pruebas unitarias retroactivas + JaCoCo

**Qué se hizo:**
- Plugin `jacoco-maven-plugin` 0.8.12 agregado al `<build><plugins>` del `pom.xml` raíz (heredado por los 7 módulos), goals `prepare-agent` + `report` únicamente — **sin `check`** todavía, porque heredado a nivel raíz fallaría de inmediato en `modulo-usuarios`/`modulo-compartido` (0% de cobertura, fuera de alcance de este bloque).
- `ProductoServicioImplTest` (8 casos) y `CategoriaServicioImplTest` (6 casos) en `modulo-inventario`: duplicados solo entre activos, categoría ajena (404), actualizar sin cambiar el nombre no dispara el 409 propio, reactivación de categoría inactiva, colisión de nombre entre categorías.
- `VentaServicioImplTest` en `modulo-ventas` ampliado de 4 a 14 casos: además de los 4 de calendario (`calcularDesde`) ya existentes, se agregaron los casos felices de venta de contado (stock exacto, `precioUnitario`/`precioCompra`/total correctos) y venta a crédito (crédito creado con `montoTotal`/`montoPagado=0`/`fechaVencimiento` exacta según el `Clock` fijo), stock insuficiente, crédito sin cliente, cliente ajeno, `obtenerPorId` ajena, y los 4 casos de `anular()` (inexistente, ya anulada, con abonos —con el mensaje exacto y `verify(...,never()).save(...)`—, sin abonos con reversión de stock y anulación del crédito asociado).
- `CreditoServicioImplTest` (nuevo, 8 casos) en `modulo-creditos`: pago parcial correcto, crédito ajeno, crédito ya pagado, monto mayor al saldo (con el saldo exacto en el mensaje), saldo que queda exactamente en 0 con escalas de `BigDecimal` distintas (`"60.0"` vs `"100.00"`, a propósito, para confirmar que el servicio usa `compareTo` y no `equals`) — y además `crear()`/`listarPorUsuario()`/`listarPendientes()`, agregados para subir la cobertura del módulo por encima del 70% (ver números abajo).
- `UsuarioAutenticadoTest` (2 casos), `JwtFiltroTest` (4 casos) y `SeguridadExceptionHandlerTest` (1 caso) en `modulo-seguridad`. Los dos primeros limpian `SecurityContextHolder` en `@BeforeEach` **y** `@AfterEach` porque Surefire corre todas las clases del módulo en un solo hilo (riesgo real de contaminación entre clases, no solo teórico).

**Qué se probó (real, cobertura medida con el reporte JaCoCo generado, no supuesta):**
- `mvn test` en los 4 módulos tocados: **39 pruebas, 0 fallos** (inventario 14, ventas 14, creditos 8, seguridad 7 — usuarios/compartido sin cambios, fuera de alcance).
- Cobertura de **línea** del paquete `servicio` (JaCoCo, no instrucciones) por módulo:
  - `modulo-ventas` (`VentaServicioImpl`): **96.6%**.
  - `modulo-creditos`: **86.4%** del paquete completo; `CreditoServicioImpl` solo, **100%** (el 0% de `ClienteServicioImpl`, no tocado en este bloque por estar fuera de alcance, es lo único que arrastra el número del paquete hacia abajo).
  - `modulo-inventario`: **70.4%** del paquete (`ProductoServicioImpl` 69.6%, `CategoriaServicioImpl` 72.0%) — cumple el mínimo de la regla RNF-MAN-02 pero con margen justo, no generoso.
  - `modulo-seguridad` no tiene un paquete `servicio` convencional; las 3 clases que pedía el bloque (`UsuarioAutenticado`, `JwtFiltro`, `SeguridadExceptionHandler`) quedaron al **100%** cada una. `JwtProveedor`, `SecurityConfig`, `JwtAuthenticationEntryPoint` y `AccesoDenegadoHandler` siguen sin pruebas — no estaban en el alcance que pidió el usuario para este bloque.
- Smoke test completo (`scripts/smoke-test.ps1`) corrido de nuevo después de todos los cambios: **51/51 casos OK**, confirmando que ni el fix de `precio_compra` ni las nuevas pruebas rompieron nada en tiempo de ejecución real. Los 2 usuarios `smoketest*` que dejó esta corrida se limpiaron con `scripts/limpiar-smoke.ps1`.

**Pendiente explícito:** la cobertura de `modulo-inventario` (70.4%) y la del paquete `servicio` de `modulo-creditos` tomado en conjunto con `ClienteServicioImpl` (86.4% solo porque `CreditoServicioImpl` compensa) quedan justas, no sobradas — si en un bloque futuro se agrega lógica nueva a `ProductoServicioImpl`/`CategoriaServicioImpl` sin pruebas, el módulo puede caer por debajo del 70%.

## Bloque (e2) — Cobertura real + regla `check` de JaCoCo

Rama `feat/e2-cobertura`, creada por el usuario desde `main` (que ya integra `feat/bloque-a-correcciones`). Se agregó a `CLAUDE.md` la regla de flujo de ramas (cada bloque en su propia rama desde `main`; Claude Code nunca crea ramas desde otras ramas de trabajo ni integra a `main`).

**Qué se hizo:**
- **`modulo-inventario`** (quedó en 70.4% en el bloque (e), sin margen): se agregaron las pruebas que faltaban de verdad — `listarTodos()` (con `search`+`categoriaId`, y con `search` en blanco convertido a `null`), `listarConStockBajo()`, y las ramas felices de `crear()`/`obtenerPorId()` con categoría válida (nunca se habían ejercitado, solo las de categoría ajena). `CategoriaServicioImplTest` ganó `listar()` y `eliminar()` (feliz + id ajeno).
- **`ClienteServicioImplTest`** (nuevo, `modulo-creditos`): sus únicos 2 métodos, `crear()` y `listar()` — nunca tenían ninguna prueba.
- **`AuthServicioImplTest`** (nuevo, `modulo-usuarios`): registro feliz, correo duplicado (409 con el mensaje exacto, y verificado que no llama a nada más antes de lanzar la excepción), login feliz, y login con credenciales inválidas — este último verifica que `BadCredentialsException` (de Spring Security) se propaga **sin ser atrapada** por el servicio, que es lo que permite que `SeguridadExceptionHandler` la mapee a 401. `DetallesUsuarioServicioImplTest` (nuevo, mismo paquete) agregado de paso: encontrado y no encontrado.
- **Regla `check` de JaCoCo** en `agrosig-backend/pom.xml`: `element=PACKAGE`, patrón `com.agrosig.*.servicio`, mínimo 70% `LINE COVEREDRATIO`, bindeada a la fase `test`. Los módulos sin paquete `servicio` (`compartido`, `seguridad`, `app`) quedan excluidos porque ningún paquete suyo matchea el patrón — no hace falta exclusión explícita por módulo.

**Hallazgo real durante la verificación (no cosmético):** al desactivar temporalmente las pruebas de `modulo-inventario` para confirmar que la regla falla, la primera corrida con `mvn test` (sin `clean`) dio **falso positivo** — `jacoco:prepare-agent` tiene `append=true` por defecto, así que el `jacoco.exec` de la corrida anterior (con buena cobertura) seguía ahí y la nueva corrida, con 0 líneas nuevas cubiertas, simplemente no sumó nada al archivo viejo. El hook de pre-commit corre `mvn test` **sin** `clean`, así que este comportamiento por defecto habría enmascarado una caída real de cobertura en el flujo normal. Se corrigió con `<append>false</append>` en la configuración de `prepare-agent`. Verificado de nuevo tras el fix: `mvn test` sin `clean` **sí** detecta la caída y falla citando el paquete exacto (`Rule violated for package com.agrosig.inventario.servicio: lines covered ratio is 0.00, but expected minimum is 0.70`), con `BUILD FAILURE`. Se restauraron las pruebas y se confirmó verde de nuevo.

**Qué se probó (real):**
- `mvn test` en los 4 módulos con paquete `servicio` con lógica de negocio real (inventario, ventas, créditos, usuarios) más `modulo-seguridad` (sus pruebas no son del paquete `servicio` — su único tipo ahí es una interfaz marcador sin líneas ejecutables, ver nota de la regla `check` abajo): **59 pruebas, 0 fallos** (inventario 22, ventas 14, créditos 10, usuarios 6, seguridad 7).
- Cobertura real de línea del paquete `servicio` (JaCoCo, recién medida): **inventario 100%** (71/71, antes 70.4%), **ventas 96.6%** (sin cambios, no tocado en este bloque), **créditos 100%** (22/22, antes 86.4% con `ClienteServicioImpl` en 0%), **usuarios 100%** (15/15, antes sin ninguna prueba).
- Regla `check`: confirmado que pasa en los 4 módulos con paquete `servicio` real (inventario/ventas/creditos/usuarios: "All coverage checks have been met") y que no falla donde no debía (`modulo-seguridad`: pasa trivialmente, sin paquete `servicio`; `modulo-compartido`: sin datos de ejecución porque no tiene pruebas, tampoco falla).
- Smoke test completo: **51/51**, corrido después de todos los cambios (JaCoCo no afecta el runtime del backend, pero se confirmó que nada se rompió).

**Pendiente ya resuelto del bloque anterior:** la nota de "cobertura justa, sin margen" de `modulo-inventario` y `modulo-creditos` que quedó en el bloque (e) ya no aplica — ambos están en 100% ahora.

## Bloque (b) — Compras y proveedores (solo backend)

Rama `feat/b-compras-backend`, creada desde `main`. Solo la subsección Backend de (b) en `PLAN_DESARROLLO.md`; la parte móvil sigue pendiente (después de (h)/(a2)).

**Qué se hizo:**
- **Módulo Maven nuevo `modulo-compras`** (`com.agrosig.compras`). El modelo de datos asigna `proveedores`/`compras`/`items_compra` a `modulo-compras`, y la regla 15 de `CLAUDE.md` ya preveía "compras de inventario". Depende de `compartido`, `seguridad` e `inventario`; `modulo-app` depende de él. Se agregó a `<modules>` y `dependencyManagement` del pom raíz. Sin librerías nuevas.
- Migración `V7__crear_tablas_compras.sql`: `proveedores` (con `fecha_creacion`, soft delete por `activo`), `compras` (`proveedor_id` opcional, FK `ON DELETE SET NULL`), `items_compra` (FK a `compras` `ON DELETE CASCADE` y a `productos`). Índices en `usuario_id`, `fecha_compra`, `proveedor_id`, `compra_id`, `producto_id`.
- `items_compra` guarda además `nombre_producto` (snapshot, igual que `items_venta`), para mostrar el detalle sin consultar productos.
- **Proveedores** — `GET/POST /api/compras/proveedores`, `PUT/DELETE /api/compras/proveedores/{id}`. `DELETE` es soft delete; el listado solo muestra activos. Proveedor de otro usuario → 404. No hay control de nombre duplicado (la spec no lo pide).
- **Compras** — `POST /api/compras` (`@Transactional`): proveedor opcional; proveedor ajeno → 404, desactivado → 409; producto ajeno → 404, desactivado → 409 ("El producto «X» está desactivado; no se le pueden registrar compras"). **Primero se validan todos los ítems y solo después se toca el stock**, así que un ítem inválido en cualquier posición no deja cambios (además del rollback de la transacción). Sube `stock_actual` y actualiza `precio_compra` al último costo (regla 7). Fecha con el `Clock` inyectado.
- `GET /api/compras?desde=&hasta=&proveedorId=`: fechas ISO `yyyy-MM-dd`, `hasta` inclusivo (internamente `< hasta + 1 día`); `desde > hasta` devuelve lista vacía. Una sola consulta con `JOIN FETCH` de ítems y proveedor (sin N+1). `GET /api/compras/{id}` con `@EntityGraph` (ítems + proveedor); compra ajena → 404.
- Validaciones (400): `cantidad` entre 1 y 100.000 (`@Max` para que una cantidad gigante no desborde `stock_actual`, que es `INT`); `precioUnitario` > 0 con `@Digits(8,2)`, porque `productos.precio_compra` es `DECIMAL(10,2)` y un valor mayor fallaría en la base con 500.
- `GlobalExceptionHandler`: nuevo handler de `MethodArgumentTypeMismatchException` → 400 "El valor del parámetro 'x' no es válido". Sin esto, `?desde=abc` (o `/api/compras/abc`) respondía 500.

**Qué se probó (real):**
- Migración V7 en base temporal `agrosig_verificacion` vacía: "Successfully applied 7 migrations", arranque OK. Después de escribir las entidades se arrancó otra vez sobre esa base: `ddl-auto=validate` pasó. Se borró la base temporal. Luego se aplicó V7 a `agrosig_db` ("Successfully applied 1 migration... now at version v7").
- `mvn clean install` (antes del revisor): BUILD SUCCESS, 9 módulos. `modulo-compras`: **18 pruebas, 0 fallos** (`CompraServicioImplTest` 12, `ProveedorServicioImplTest` 6). Incluye la prueba pedida: primer ítem válido + segundo ítem con producto desactivado → 409, sin tocar el stock ni el costo del primero y sin `save` de la compra ni del producto. Cobertura de línea del paquete `servicio`: **100%** (`CompraServicioImpl` 45/45, `ProveedorServicioImpl` 15/15). El check de JaCoCo pasa en todos los módulos.
- Smoke test ampliado con los pasos 33–44 (proveedor CRUD y aislamiento, compra con y sin proveedor, stock 10→15 y costo 3000→3500, validaciones 400 —incluida cantidad > 100.000—, producto/proveedor de otro usuario → 404, producto desactivado → 409, **rollback con varios ítems** —stock y costo del primer producto sin cambios—, filtros `proveedorId` y `desde/hasta`, detalle, `desde=abc` → 400, proveedor desactivado → 409). **81/81 casos OK en dos corridas seguidas**, exit code 0. Cero "Error interno no controlado" en el log del backend.
- `scripts/limpiar-smoke.ps1`: agrega `items_compra` → `compras` → `proveedores` (en ese orden, antes de `productos`/`usuarios`). Probado solo con `-WhatIf` (muestra los conteos de las tablas nuevas). **No se ejecutó el borrado real**; los usuarios `smoketest*` de estas corridas siguen en `agrosig_db`.

**Revisor (subagente) — sin hallazgos críticos. Se corrigió:**
- *Importante:* un total o subtotal que pasaba la validación pero no cabía en `DECIMAL(12,2)` (por ejemplo 100.000 × 99.999.999) respondía 500. Ahora se responde 409 "El total de la compra es demasiado grande..." antes de guardar.
- *Importante:* un JSON mal formado o con un tipo incorrecto (`"cantidad": "abc"`) respondía 500. Se agregó un handler de `HttpMessageNotReadableException` → 400 "Los datos enviados no tienen el formato correcto" (aplica a todos los endpoints).
- *Menor:* la suma de stock usa `Math.addExact`. Si desborda el `INT`, responde 409 en vez de dejar el stock negativo.
- *Menor:* el paso 41b del smoke test calcula "hoy" en America/Bogota, no con la zona horaria del PC.
- Después de las correcciones: `mvn clean install` verde, `modulo-compras` con **20 pruebas** (2 nuevas: total desbordado y stock desbordado), `CompraServicioImpl` 52/52 líneas. Smoke test **83/83 en dos corridas seguidas** (nuevos 38d y 38e), cero errores 500 en el log.

**Anotados del revisor, sin corregir:**
- La lista `items` de compras (y de ventas) no tiene `@Size(max)`. Va para (k0), con el consumo de recursos de OWASP API4.
- `PUT` sobre un proveedor desactivado responde 200 y lo deja oculto. Falta decidir si debe dar 404 o reactivarlo; se decide con la pantalla móvil de proveedores.
- El mensaje de 400 por parámetro inválido incluye el nombre técnico (`'desde'`). La app no debe mostrarlo tal cual.
- Índice compuesto `(usuario_id, fecha_compra)` en `compras`: evaluarlo con EXPLAIN en (k0).

**Decisiones / desviaciones:**
- Total o subtotal que no cabe en la base → **409**, no 400 (no hay una excepción de validación en el servicio, y CLAUDE.md agrupa las reglas de negocio violadas en 409).
- **Anular compras: no se implementó.** Ni la API REST, ni las HU/CU, ni el modelo de datos lo contemplan. Queda pendiente para cuando se especifique (con reversión de stock y 409 si deja stock negativo).
- No se creó la columna `sincronizado` de `compras` (ventas tampoco la tiene); se agrega en el bloque offline.
- `GET /api/compras` no está paginado (la spec dice "paginado"), igual que ventas; queda para (k0).
- **Control de concurrencia sobre `stock_actual`** (compras y ventas): hoy es leer-modificar-guardar, así que dos operaciones simultáneas sobre el mismo producto pueden perder una actualización. No se implementa ahora; anotado en (k0) de `PLAN_DESARROLLO.md`.
- Hallazgo de entorno: un `mvn -DskipTests install` (sin `clean`) al inicio del bloque falló en el check de JaCoCo de `modulo-usuarios` con datos de cobertura viejos en `target/`. **Resuelto en `fix(build)`, ver abajo.**

## `fix(build)` — el check de JaCoCo se salta con `-DskipTests`

**Causa:** con `-DskipTests` no se generan datos de cobertura nuevos, pero `jacoco-check-servicio` seguía evaluando el `jacoco.exec` que hubiera quedado en `target/` de una corrida anterior. Así, el resultado de `install -DskipTests` sin `clean` (el comando que usa `start-demo.ps1`) dependía de datos viejos. Antes del arreglo se confirmó que el check corría igual con `-DskipTests` ("All coverage checks have been met" sin haber ejecutado ninguna prueba).

**Arreglo:** en el pom raíz, `<skip>${skipTests}</skip>` en la ejecución `jacoco-check-servicio`, y la propiedad `skipTests=false` declarada como valor por defecto. Ni los scripts ni los módulos cambiaron.

**Qué se probó (real):**
- Se dejó a propósito en `modulo-compras/target/` un `jacoco.exec` con baja cobertura, corriendo solo `ProveedorServicioImplTest`. `mvn test` **falló** como debía: `Rule violated for package com.agrosig.compras.servicio: lines covered ratio is 0.22, but expected minimum is 0.70`, BUILD FAILURE. Esto confirma que el check sigue protegiendo la cobertura.
- Con ese `jacoco.exec` malo todavía en `target/`, `mvn -DskipTests install` corrió **dos veces seguidas sin `clean`**: BUILD SUCCESS en ambas, con "Skipping JaCoCo execution because property jacoco.skip is set" en los 9 módulos. Antes del arreglo, ese estado habría hecho fallar el build.
- `scripts/start-demo.ps1`: todos los pasos PASS, el backend respondió en `:8080`, exit 0. Después se detuvo el backend.
- `mvn test` completo después de todo: BUILD SUCCESS, "All coverage checks have been met" en los 6 módulos con paquete `servicio`.

## Bloque (c) Créditos — backend

Rama `feat/c-creditos-backend`, creada desde `main`. Solo la subsección Backend de (c) en `PLAN_DESARROLLO.md`; la pantalla de cartera sigue pendiente (después de (h)/(a2)).

**Qué se hizo:**
- Migración `V8__crear_tabla_pagos_credito.sql`: `pagos_credito` (`credito_id`, `monto` DECIMAL(12,2), `fecha_pago` DATETIME(6), `observaciones` TEXT), FK a `creditos` con `ON DELETE RESTRICT`, índice en `credito_id`. No lleva `usuario_id` (el modelo de datos no lo tiene); la propiedad se valida a través del crédito.
- **El historial de abonos empieza en esta versión (V8).** Los abonos registrados antes no tienen fila en `pagos_credito` y no se inventaron filas históricas. `creditos.monto_pagado` sigue siendo la fuente de verdad del saldo, así que en créditos viejos la suma del historial puede ser menor que `monto_pagado`.
- Entidad `Pago` con `@Immutable` (columnas `updatable = false`). `PagoRepositorio` extiende `Repository`, no `JpaRepository`, así que solo tiene `save` y la consulta: no hay forma de editar ni borrar un abono desde el código.
- **Abono:** `POST /api/creditos/{id}/pagos` con body `{monto, observaciones}` (EP-CRE-02), respuesta 201 con el crédito actualizado. **Se eliminó `PATCH /{id}/pago?monto=`** (decisión del usuario; la app no lo usaba). Reglas:
  - `monto` > 0 y como máximo 10 enteros y 2 decimales, si no 400;
  - crédito ajeno: 404;
  - crédito ANULADO: 409 nuevo, "Este fiado fue anulado; no se le pueden registrar abonos". Antes se le podía abonar;
  - crédito ya pagado: 409;
  - abono mayor al saldo: 409.
  
  Un crédito VENCIDO pasa a PAGADO_PARCIAL o PAGADO_TOTAL. El `Pago` se guarda con el `Clock` en la misma transacción que actualiza el crédito.
- **Concurrencia en el abono:** el crédito se lee con `PESSIMISTIC_WRITE` (`SELECT ... FOR UPDATE`), así que dos abonos simultáneos no pueden pasar el chequeo de saldo con el mismo valor.
- `GET /api/creditos?estado=&clienteId=` devuelve `{creditos, totalCarteraPendiente}`:
  - sin `estado` lista los activos (PENDIENTE, PAGADO_PARCIAL, VENCIDO), como dice EP-CRE-01;
  - `estado` acepta PENDIENTE, PAGADO_PARCIAL, PAGADO_TOTAL, VENCIDO, ANULADO o ALL; un valor inválido da 400;
  - orden del más antiguo al más reciente (`fecha_credito`, `id`);
  - `CreditoRespuestaDto` ahora incluye `clienteId`.
- `GET /api/creditos/{id}` y `GET /api/creditos/{id}/pagos` (en orden cronológico). Ajeno: 404. Se eliminó `GET /api/creditos/pendientes`, que quedó redundante con el filtro por defecto y no tenía uso.
- `PUT /api/creditos/clientes/{id}`: edita nombre y teléfono. Ajeno o desactivado: 404. Nombre vacío: 400.
- **Job de vencidos:**
  - `CreditosVencidosJob` corre con `@Scheduled(cron = "${agrosig.creditos.job-vencidos.cron:0 0 7 * * *}", zone = "America/Bogota")` y `@EnableScheduling` en `AgroSigApplication`. Solo dispara y deja en el log cuántos créditos marcó.
  - La lógica está en `CreditoServicio.marcarVencidos()`: un único `UPDATE` masivo `@Modifying` con `hoy = LocalDate.now(clock)`. Marca VENCIDO a todo crédito PENDIENTE o PAGADO_PARCIAL con `fecha_vencimiento < hoy`.
  - No carga entidades: solo escribe `estado`, así que no puede pisar el `monto_pagado` de un abono simultáneo (decisión del usuario). Es idempotente por construcción.
  - El cron se puede cambiar con la variable `AGROSIG_CREDITOS_JOBVENCIDOS_CRON`, solo para verificarlo.

**Qué se probó (real):**
- **Migración V8 en base temporal** `agrosig_verificacion` vacía: "Successfully applied 8 migrations", arranque OK. Después de escribir la entidad, segundo arranque sobre esa base: `ddl-auto=validate` pasó. Se borró la base temporal. Luego se aplicó a `agrosig_db` ("Successfully applied 1 migration… now at version v8").
- **`mvn clean install`:** BUILD SUCCESS. `modulo-creditos` tiene 26 pruebas y 0 fallos (`CreditoServicioImplTest` 21, `ClienteServicioImplTest` 5). Cobertura de línea del paquete `servicio`: 100% (`CreditoServicioImpl` 41/41, `ClienteServicioImpl` 9/9). El check de JaCoCo pasa en los 6 módulos.
- **Pruebas unitarias del job** (Clock fijo 2026-01-15 10:00 Bogotá):
  - `marcarVencidos` llama al repositorio con `LocalDate` 2026-01-15 y devuelve su conteo;
  - con el reloj a las 23:30 de Bogotá (ya 16 de enero en UTC), sigue usando el día 15.
- **Job en vivo.** El borde y los estados excluidos dependen de la consulta SQL, así que se verificaron en una base temporal aparte. No se hizo sobre `agrosig_db` porque ahí hay un crédito real de otro usuario, vencido, que el job habría marcado VENCIDO.
  - Primero se crearon, con el cron normal y por la API, cinco créditos:
    - vencido ayer (PENDIENTE);
    - vencido ayer con abono parcial (PAGADO_PARCIAL);
    - vence hoy (PENDIENTE);
    - vencido ayer y pagado completo (PAGADO_TOTAL);
    - ANULADO, por una venta a crédito anulada; su fecha límite se fijó en ayer por SQL, en la base temporal.
  - Luego se reinició con el cron cada 30 s. Resultado:
    - **Primer disparo: "2 credito(s) marcado(s) como VENCIDO". Segundo disparo: "0"** (idempotencia).
    - Vencido ayer, PENDIENTE: pasó a **VENCIDO**.
    - Vencido ayer, PAGADO_PARCIAL: pasó a **VENCIDO**, con saldo intacto (6.000).
    - **Vence hoy: sigue PENDIENTE** (borde: no se marca).
    - PAGADO_TOTAL: **sin cambio**.
    - ANULADO: **sin cambio**.
    - Abono de 1.000 sobre el crédito VENCIDO: pasó a PAGADO_PARCIAL con saldo 9.000.
  - Se borró la base temporal.
- **Smoke test**, nuevos pasos 45–54:
  - abono con observaciones, que queda en el historial;
  - abono de 0 y abono sin monto: 400; abono mayor al saldo: 409; abono a fiado anulado: 409; los abonos rechazados no quedan en el historial;
  - B ve el detalle o el historial de A: 404;
  - pago completo: PAGADO_TOTAL y sale de la lista por defecto;
  - filtro `PAGADO_TOTAL`; `ALL` incluye el anulado; estado inválido: 400;
  - total = suma de saldos activos, igual con cualquier filtro de estado;
  - orden ascendente;
  - filtro por cliente con su total; B filtrando por un cliente de A: lista vacía y total 0;
  - editar cliente: 200 y visible en el listado; B: 404; nombre vacío: 400.
  
  Además se adaptaron los pasos 13, 27, 31 y 32 al nuevo formato y al `POST /pagos`. **111/111 en dos corridas seguidas** (exit 0), antes y después de las correcciones del revisor (4 corridas en total), con cero "Error interno no controlado" en el log.
- `scripts/limpiar-smoke.ps1`: agrega el conteo y el borrado de `pagos_credito` (con JOIN a `creditos`) antes de `creditos`. **Probado solo con `-WhatIf`** (6 filas de `pagos_credito`). No se ejecutó el borrado real; los usuarios `smoketest*` de estas corridas siguen en `agrosig_db`.

**Revisor (subagente): sin hallazgos críticos. Se corrigió:**
- *Importante:* una anulación de venta simultánea con un abono podía borrar el abono. `anular` leía el crédito sin bloqueo y, al guardarlo, escribía de vuelta `monto_pagado = 0`. Ahora `CreditoRepositorio.findByVentaId` (solo lo usa `anular`) también es `PESSIMISTIC_WRITE`. Si el abono confirma primero, la anulación ve el abono y responde 409; si la anulación va primero, el abono ve ANULADO y responde 409. En el log se ve `... venta_id=? for update`.
- *Menor:* mensajes en español con tildes y vocabulario del negocio:
  - "Este fiado ya está pagado por completo";
  - "El abono es mayor a lo que le deben: $ 70.000", con el monto en formato de pesos (`$ 95.000`, coma decimal solo si hay centavos);
  - "Crédito(s) obtenido(s)".
- *Menor:* `FiltroEstadoCredito.ACTIVOS` ahora es inmodificable.

**Decisiones / desviaciones:**
- `totalCarteraPendiente` siempre suma los activos. Respeta `clienteId`, pero no el filtro de estado: así el consolidado de arriba en la pantalla no cambia al filtrar la lista.
- `clienteId` de otro usuario: lista vacía y total 0, no 404. Es un filtro, no un acceso a un recurso, y no revela nada.
- Editar un cliente no cambia `creditos.nombre_cliente`, que es una copia histórica del nombre en el momento del fiado (igual que `items_venta.nombre_producto`). Si la pantalla de cartera debe mostrar el nombre actual, se resuelve allí o con un JOIN en (c) móvil.
- La respuesta del abono es el crédito actualizado. No incluye `ultimoPago` como el ejemplo de la spec; el historial está en `GET /{id}/pagos`.
- El job abarca a todos los usuarios, porque es un proceso del sistema. En `PLAN_DESARROLLO.md`, bloque (k), quedó anotado: con varias instancias el job corre en cada una. Hoy es inofensivo porque es idempotente; evaluar ShedLock si crece.
- Un crédito sin `fecha_vencimiento` nunca se marca vencido.
- No hay endpoint para disparar el job a mano. El smoke test no lo cubre; se verificó con el cron acelerado, como se describe arriba.

## Bloque (d) Dashboard — backend

Rama `feat/d-dashboard-backend`, creada desde `main`. Solo la subsección Backend de (d); la pantalla sigue pendiente (después de (h)/(a2)).

**Qué se hizo:**
- `GET /api/dashboard/resumen` (EP-DASH-01) en `modulo-app`, paquete `com.agrosig.dashboard` (controlador, `DashboardServicio`/`Impl`, DTOs). El `usuarioId` sale de `UsuarioAutenticado`. Respuesta:
  - `ventasHoy` y `ventasMes`: SUM de `total_venta` de ventas ACTIVAS en `[hoy, mañana)` y `[día 1, día 1 del mes siguiente)`, con `LocalDate.now(clock)` (America/Bogota).
  - `gananciaEstimadaMes` (regla 12), sin los ítems con `precio_compra` NULL, y `ventasExcluidasDeGanancia`: cuántas ventas ACTIVAS del mes tienen algún ítem sin costo.
  - `productosSinStock` (stock 0) y `productosStockBajo` (0 < stock ≤ mínimo, mínimo > 0), regla 11, solo productos activos.
  - `totalCarteraPendiente`: la misma consulta del bloque (c), `CreditoRepositorio.sumarSaldoPendiente(usuarioId, FiltroEstadoCredito.ACTIVOS, null)`. No se duplicó la lógica.
  - `ultimosMovimientos`: los 5 más recientes entre ventas ACTIVAS, compras y abonos, con `tipo` (VENTA/COMPRA/ABONO), `descripcion` ("Venta de contado", "Venta fiada a X", "Compra a X" o "Compra", "Abono de X"), `monto` y `fecha`.
  - `alertasActivas` (regla 10), un entero como en el ejemplo de la spec: productos con stock ≤ mínimo y mínimo > 0, más fiados VENCIDO o PENDIENTE/PAGADO_PARCIAL con fecha límite ≤ hoy + 3 días (así entran los ya vencidos que el job todavía no marcó).
  - `ventasUltimos7Dias`: la pantalla actual tiene una gráfica semanal inventada, así que se agregó la serie de hoy−6 a hoy, `{fecha, total}`, en orden y con los días sin ventas en 0.
- Consultas nuevas en el repositorio del módulo dueño de cada tabla, todas agregadas o con LIMIT y con proyecciones (`record`), nunca entidades. `Venta` trae los ítems EAGER, por eso nunca se carga.
  - `VentaRepositorio`: `sumarTotalActivasEntre`, `buscarUltimasActivas`, `sumarTotalesPorDia`.
  - `ItemVentaRepositorio`: `sumarGananciaEntre`, `contarVentasSinCostoEntre`.
  - `ProductoRepositorio.contarEstadosStock`: una sola consulta con tres `SUM(CASE…)`.
  - `CreditoRepositorio.contarAlertas`.
  - `PagoRepositorio.buscarUltimos`, con JOIN a `creditos` para filtrar por usuario.
  - `CompraRepositorio.buscarUltimas`.
- **11 consultas por petición**, más 2 de autenticación que tiene cualquier endpoint protegido. Medido con `Com_select` de MySQL: el resumen da 13 y `GET /api/creditos/clientes`, que hace una sola consulta, da 3.
- Sin migración nueva: no hay tablas nuevas y el EXPLAIN no pidió índices (ver abajo). `limpiar-smoke.ps1` no cambió, porque ya cubre todas las tablas.
- Nuevo `scripts/datos-volumen.ps1`:
  - Registra por la API un usuario `smoketestVolumen_<sufijo>` e inserta por SQL, solo para él: 100 productos, 30 clientes, 5 proveedores, 5.000 ventas con 15.000 ítems en 12 meses (algunas hoy, 4% anuladas, 5% con ítems sin costo), 200 compras con 400 ítems y 300 fiados con 300 abonos.
  - La contraseña de la base va en un archivo de opciones temporal, como en `limpiar-smoke.ps1`.
  - Con `-Medir` hace 1 petición de calentamiento y 20 medidas.
  - El stock de esos productos no cuadra con compras menos ventas: son datos para medir tiempos, no cifras.

**Qué se probó (real):**
- `mvn clean install`: BUILD SUCCESS. `DashboardServicioImplTest` tiene 14 pruebas y 0 fallos, con Clock fijo:
  - día normal;
  - primer instante del mes;
  - último segundo de octubre en Bogotá dado en UTC (ya noviembre en UTC);
  - fin de año;
  - 29 de febrero;
  - fecha límite de alertas cruzando el mes;
  - serie de 7 días cruzando el mes, con ceros;
  - mezcla, orden y límite de movimientos, con nombres nulos;
  - usuario sin datos (ningún nulo);
  - cada repositorio llamado con el usuario autenticado (`verifyNoMoreInteractions`).

  Cobertura de línea del paquete `dashboard.servicio`: 100% (55/55). El check de JaCoCo pasa.
- **Smoke test, pasos 60–63:**
  - Datos conocidos: 4 productos (normal, stock bajo, sin stock con mínimo y sin stock con mínimo 0), 2 ventas de contado, 1 anulada, 2 fiados (a 2 y a 30 días), 1 compra y 1 abono.
  - Cifras exactas: ventas de hoy y del mes 314.000; ganancia 54.000; excluidas 0; sin stock 2; stock bajo 1; cartera 79.500; alertas 3.
  - Los 5 movimientos en orden exacto, con monto y descripción.
  - Serie de 7 días con las fechas exactas, hoy 314.000 y el resto 0.
  - Un usuario B nuevo ve todo en 0; sin token responde 401.
  - **140/140 en dos corridas seguidas.**
- **Volumen:** con el usuario de 5.000 ventas, todas las cifras del resumen coinciden con SQL escrito a mano:
  - hoy 5.110.700; mes 117.698.000; ganancia 31.860.600; 13 ventas excluidas;
  - 10 sin stock y 10 con stock bajo; cartera 64.455.440;
  - alertas 204 = 20 de stock + 184 de fiados;
  - la serie de 7 días, día por día.
- **Tiempo real** de `GET /api/dashboard/resumen`, 1 petición de calentamiento + 20 medidas, local:
  - 1 usuario de volumen (5.010 ventas en la tabla): **promedio 46,6 ms, máximo 64,9 ms**.
  - 2 usuarios de volumen (~10.000 ventas, ~30.000 ítems en la tabla): **promedio 62,0 ms, máximo 74,9 ms**.

  La meta es menos de 2 s (HU-DASH-01 CA-06).
- **EXPLAIN con volumen:**
  - Para el usuario de volumen, las consultas sobre `ventas`/`creditos` hacen `type: ALL`. Ese usuario tenía el 99,8% de las filas, así que el optimizador prefiere el recorrido completo al índice `idx_ventas_usuario_id`, que ahí no filtra nada.
  - Para un usuario normal (dash A) usan `ref` sobre `idx_ventas_usuario_id`, `idx_creditos_usuario_id` e `idx_pagos_credito_credito_id`.
  - Últimas compras usa `idx_compras_fecha_compra` con lectura hacia atrás.
  - **No se propone índice nuevo:** los tiempos están 25 veces por debajo de la meta.
  - Candidato para (k0), si un solo usuario llega a decenas de miles de ventas: índice compuesto `(usuario_id, fecha_venta)` en `ventas`, con migración nueva y previa consulta.

**Revisor (subagente): sin hallazgos críticos ni importantes.** Se corrigió:
- *Menor:* el Javadoc de `marcarVencidos` había quedado separado de su método al insertar `contarAlertas`.
- *Menor:* en `datos-volumen.ps1`, los UPDATE de totales agregaban `items_venta`/`pagos_credito`/`items_compra` de todos los usuarios. Solo escribían filas del usuario de volumen, pero ahora también leen solo sus filas. Se volvió a correr y funciona.
- Anotado, sin cambio: `CURDATE()`/`NOW()` del script usan la zona del servidor MySQL. Aquí el servidor está en hora local y la serie coincidió día por día.

**Decisiones / desviaciones:**
- `ultimosMovimientos` incluye abonos además de ventas y compras, como se pidió para este bloque (el plan decía solo ventas y compras). No incluye ventas anuladas.
- `alertasActivas` es un entero. En `PLAN_DESARROLLO.md`, (d) móvil, quedó anotado que la pantalla debe dejar ver qué productos y fiados generan las alertas. También que `GET /api/inventario/productos/stock-bajo` hoy no exige `stock_minimo > 0`, así que no coincide del todo con la regla 10.
- `ventasMes` usa como tope el inicio del mes siguiente y no "ahora". Como no hay ventas con fecha futura, da lo mismo, y no depende de la hora.
- `ventasExcluidasDeGanancia = 0` en el smoke: la API ya no puede crear ítems sin `precio_compra`. Ese caso lo cubren la prueba unitaria y el volumen (13 ventas excluidas, verificadas contra SQL).

## Bloque (h) — Actualizar Expo SDK 51 → 58

Rama `feat/h-expo-sdk`. Destino elegido por el usuario: **SDK 58**, la estable más reciente (anunciada el 15-oct-2026).
- El Expo Go de Google Play pasa a 58 "en unas semanas".
- Mientras tanto, Expo Go 58 se instala desde expo.dev/go o con `npx expo start` + tecla `a` por USB.

**Versiones:**

| | Antes | Después |
|---|---|---|
| expo | 51.0.36 | 58.0.19 |
| react / react-dom | 18.2.0 / — | 19.3.0 / 19.3.0 |
| react-native | 0.74.5 | 0.88.0 |
| expo-router | 3.5.23 | 58.0.26 |
| expo-secure-store | 13.0.2 | 58.0.2 |
| expo-linear-gradient | 13.0.2 (sin declarar) | 58.0.3 |
| react-native-gifted-charts | 1.4.77 | 1.4.81 |
| react-native-svg / safe-area / screens | 15.2.0 / 4.10.5 / 3.31.1 | 15.16.0 / 5.10.1 / 4.30.0 |
| @expo/vector-icons | 14.0.3 | 15.1.1 |
| typescript / @types/react | 5.3.3 / 18.2.79 | 6.0.3 / 19.3.0 |

TypeScript 6 y `@types/react` 19.3 son las versiones que exige `npx expo install --fix` para SDK 57/58. No es una actualización por gusto.

**Context7 (paso 0):**
- Se agregó `.mcp.json` en la raíz, con alcance de proyecto y versionado.
- Sus herramientas **no cargan en la sesión en que se crea**: hay que aprobarlo con `/mcp` en la próxima.
- La investigación se hizo con las guías oficiales en la web: "How to upgrade to SDK 58", changelogs de SDK 57 y 58, y la guía de Expo Router 57 → 58.

**Estrategia: tres etapas, un commit por etapa.**
- No se hizo salto directo, para aislar la causa de cada fallo.
- Tampoco se hizo una etapa por SDK: Expo Go solo abre el SDK actual, así que las intermedias no se pueden probar en el celular.

| Etapa | Commit | Ajustes exigidos |
|---|---|---|
| 51 → 54 | `616945d` | Quitar `metro`/`metro-config`/`metro-runtime` fijados a mano. Declarar dependencias que se usaban sin declarar: `expo-linear-gradient`, `expo-font`, `babel-preset-expo` y `react-dom` = `react`. `tsconfig`: quitar `moduleResolution: "node"` (la base de Expo usa `bundler`). |
| 54 → 57 | `a715d36` | `useFocusEffect` pasa de `@react-navigation/native` (nunca declarado, ya no se expone) a `expo-router`, en inventario, historial y detalle de venta. `StyleSheet.absoluteFillObject` (eliminado) → `absoluteFill` en `LoadingOverlay`. `tsconfig` `lib` `es2017` → `ESNext` (sin DOM) para `Promise.finally` e `Intl` `dateStyle`. `app.json`: `splash` en la raíz ya no es válido; el mismo color pasa al plugin `expo-splash-screen`, declarado. |
| 57 → 58 | `a0d7638` | Dashboard: se quita la prop `backgroundColor` de `StatusBar` (eliminada en RN 0.87). Se regenera el `package-lock`. Notas en PLAN_DESARROLLO (l) y (k0). |
| Áreas seguras | `1a3477e` | Ver abajo. |

**Por qué cada dependencia nueva es necesaria:**
- `expo-linear-gradient`: `gifted-charts` hace `require('expo-linear-gradient')` y lanza "Gradient package was not found" si no está.
- `expo-font`: dependencia par obligatoria de `@expo/vector-icons`.
- `babel-preset-expo`: lo usa `babel.config.js`. Ya no queda en el nivel superior de `node_modules` y el bundle fallaba.
- `react-dom`: dependencia par opcional de expo-router. Si no se fija, npm resuelve la última versión (19.3.1), que choca con el `react` del SDK (ERESOLVE). La plantilla oficial de Expo también lo declara.
- `expo-splash-screen`: es la única forma válida de conservar el color del splash.

**Por qué se regeneró el `package-lock`:**
- En las etapas 1 y 3, npm no podía actualizar en sitio: peers opcionales de expo-router como `react-dom` y `@expo/ui` (este último arrastra `react-native-worklets`) se resolvían a versiones incompatibles.
- Solución: borrar `node_modules` y el lock y reinstalar desde `package.json`.
- Comprobación final pedida: `rm -rf node_modules && npm ci`, como en EAS Build.
- Además, un script que compara los imports de `app/` y `src/` (y el preset de `babel.config.js`) contra `package.json`: **0 paquetes usados sin declarar**.

**Compatibilidad Android:**
- `minSdk = 24` (Android 7.0), verificado en `node_modules/react-native/gradle/libs.versions.toml` y en el plugin de autolinking de Expo, en SDK 57 y en SDK 58. Es el mismo en los dos, así que no hubo que quedarse en 57.
- API 24 o superior cubre ~99,1% de los Android activos (datos de Google en Android Studio, corte 1-dic-2025).
- RNF-POR-01 (API 21) queda anotado para actualizarse en el bloque (l). Las pruebas en gama baja quedan anotadas en (k0).

**Áreas seguras (edge-to-edge, obligatorio desde SDK 54)** — commit `1a3477e`:
- 8 pantallas con encabezado verde (categorías, compra, inventario, formulario de producto, reportes, historial, registrar venta, detalle de venta):
  - el `paddingTop: 52` fijo pasa a `insets.top + 28`, que en un celular con barra de 24 dp da lo mismo;
  - el `paddingBottom` del contenido con scroll pasa a `Spacing.xxl + insets.bottom`, para que el botón Confirmar y el final de las listas no queden bajo la barra de gestos o de 3 botones.
  - No hay botones fijos abajo: todos van al final del contenido con scroll.
- Login y registro suman los insets arriba y abajo.
- El dashboard ya usaba `SafeAreaView`.
- `useSafeAreaInsets` funciona porque expo-router envuelve la app en `SafeAreaProvider` (`ExpoRoot`).
- **Hallazgo del revisor (medio), corregido:** con la barra transparente, los íconos oscuros de la barra de estado no se leían sobre el verde. Las 8 pantallas con encabezado verde ponen `StatusBar barStyle="light-content"`. Al volver al dashboard se recupera su `dark-content`.

**Qué se probó (real):**
- En cada etapa: `npx expo install --check` → "Dependencies are up to date"; `npx expo-doctor` → 18/18 (54), 21/21 (57) y 20/20 (58) sin problemas; `npx tsc --noEmit` sin errores; `npx expo export --platform android` exitoso.
  - Tamaño del bundle Hermes: 3,84 MB en 54 y 3,7 MB en 57 y 58.
- Después de `npm ci` limpio, en SDK 58: lo mismo, todo en verde. Se repitió después del commit de áreas seguras.
- `npx expo start -c`: Metro arranca sin errores.
- El hook de pre-commit (mvn test + tsc) pasó en los 4 commits.
- Smoke test del backend con perfil demo: **140/140**. El bloque no toca backend; se corrió igual.
- No se agregan pruebas JUnit: el bloque no toca servicios backend.
- **No probado:** la app en un celular o emulador. Expo Go 58 todavía no está en la Play Store y aquí no hay dispositivo. Ver la lista de abajo.

**Revisor (subagente):** sin hallazgos críticos.
- Medio: contraste de la barra de estado. Corregido.
- Bajo: TypeScript 6 sin justificación. Justificado arriba.
- Fuera del bloque: el interceptor 401 de `src/lib/axios.ts` solo borra el almacenamiento. No limpia el store, no lleva al login y no muestra "Tu sesión ha expirado…". Ya pasaba antes y queda para (a2).

**Pantallas para probar en el celular** con Expo Go 58:
1. Arranque: con sesión guardada entra al dashboard; sin sesión, al login.
2. Login: mostrar/ocultar contraseña, error de credenciales, el teclado no tapa campos.
3. Registro.
4. Dashboard: gráfico de barras, barra de estado oscura sobre fondo claro, botón de salir.
5. Inventario: lista, deslizar para actualizar, se recarga al volver del formulario, encabezado bajo la barra de estado, barra de estado clara.
6. Formulario de producto: crear y editar, teclado numérico, el teclado no tapa campos, el botón Guardar no queda bajo la barra de navegación.
7. Categorías: crear, editar y desactivar.
8. Registrar venta: buscar, − / +, total visible, el botón Confirmar no queda bajo la barra de navegación.
9. Historial de ventas: se recarga al volver del detalle.
10. Detalle de venta: anular con confirmación.
11. Registrar compra (sigue siendo maqueta).
12. Reportes: gráfico de líneas.
13. Cerrar sesión, y que el botón Atrás de Android no vuelva a pantallas protegidas.
14. Splash verde al abrir.

## Pendientes / siguiente bloque

Ver `docs/PLAN_DESARROLLO.md` para el orden completo. Ya están la parte backend de (b), (c) y (d) y la actualización de Expo (h). Sigue (a2), las correcciones de la prueba manual en celular, ya sobre SDK 58; ahí entra también el interceptor 401. Después, las pantallas móviles de (b)/(c)/(d).
