# CLAUDE.md — AgroSIG

Este archivo manda. Si algo aquí contradice `docs/docs-md/`, se sigue este archivo.
Estado de partida del código: `docs/ESTADO_ACTUAL.md` (léelo antes de empezar cualquier bloque).

## Contexto

AgroSIG es un sistema de gestión e inventario para micronegocios agropecuarios rurales de Córdoba, Colombia (usuario tipo: "Don Carlos", vende alimento para pollos y cerdos, usa WhatsApp, internet intermitente).

- `agrosig-backend/`: Spring Boot, Maven multi-módulo, MySQL, Flyway, JWT.
- `agrosig-mobile/`: React Native + Expo + Expo Router + Zustand + Axios.
- Especificación: `docs/docs-md/` (SRS, RNF, arquitectura, modelo de datos, HU, CU, flujos, clases, API REST, roadmap).

**Objetivo inmediato:** demo funcional en el congreso CONASIE (mañana). Prioridad absoluta: que el flujo principal funcione de punta a punta sin errores, con datos realistas. Calidad profesional, pero sin sobre-ingeniería.

## Alcance de la demo (y lo que NO se hace)

**SÍ:** auth, inventario (productos + categorías), compras (+ proveedores básico), ventas contado y crédito, anulación de venta, créditos (clientes, cartera, abonos, job de vencidos), dashboard con datos reales, datos semilla de demo.

**Opcional si sobra tiempo:** reporte PDF de inventario, corregir los errores de TypeScript.

**NO (queda en roadmap, no tocar):** modo offline/SQLite/sincronización, notificaciones push/FCM, recuperación de contraseña, control de acceso por plan Starter/Pro, despliegue en la nube, cobertura JaCoCo, migración a PostgreSQL.

## Decisiones técnicas (resuelven contradicciones de la documentación)

1. **Aislamiento multi-tenant obligatorio.** El `usuarioId` SIEMPRE se obtiene del usuario autenticado (SecurityContext / `@AuthenticationPrincipal`), NUNCA de la URL, query params ni body. Toda consulta filtra por usuario (`findByIdAndUsuarioId`, etc.). Un recurso de otro usuario responde **404** (no 403), para no revelar que existe.
2. **Códigos HTTP:** sin token o token inválido/expirado → **401** (vía `AuthenticationEntryPoint`). Credenciales incorrectas en login → **401** con mensaje "Correo o contraseña incorrectos". Validación → 400. Regla de negocio violada (stock insuficiente, venta ya anulada, pago mayor al saldo, duplicado) → **409**. No encontrado → 404. Error inesperado → 500 con mensaje genérico en español, nunca stack traces.
3. **Todas las respuestas** usan `ApiRespuesta<T>` (`success`, `mensaje`, `data`, `timestamp`). Nunca se retorna una entidad JPA; siempre DTOs.
4. **Precio en ventas:** se toma del producto (`precio_venta`) y se copia al ítem junto con `precio_compra` como costo histórico. El cliente no envía precio.
5. **Stock insuficiente:** la app advierte antes de confirmar; el backend bloquea con 409 y rollback total (`@Transactional`).
6. **Anular venta:** estado → ANULADA y se revierte el stock. Si tiene crédito **sin abonos**, el crédito pasa a `ANULADO` (agregar este valor al enum y a la columna). Si el crédito **tiene abonos**, la anulación se rechaza con 409: "Esta venta tiene abonos registrados; gestiona el crédito primero".
7. **Compras:** aumentan stock y actualizan `precio_compra` del producto al último valor. Proveedor opcional.
8. **Pagos de crédito:** monto > 0 y ≤ saldo; recalcula `monto_pagado`, `saldo_pendiente` y estado (PAGADO_TOTAL si saldo = 0, si no PAGADO_PARCIAL). Los pagos son inmutables.
9. **Créditos vencidos:** job `@Scheduled` diario 7:00 AM America/Bogota, idempotente: `fecha_limite < hoy` y estado en (PENDIENTE, PAGADO_PARCIAL) → VENCIDO. Un pago sobre un crédito vencido lo deja en PAGADO_PARCIAL o PAGADO_TOTAL según saldo.
10. **Alertas:** NO hay tabla. Se calculan al vuelo: productos con `stock_actual <= stock_minimo` (y `stock_minimo > 0`), y créditos vencidos o que vencen en ≤ 3 días.
11. **Estado de stock** (calculado en el DTO): `SIN_STOCK` si stock = 0; `STOCK_BAJO` si stock ≤ mínimo y mínimo > 0; si no, `NORMAL`.
12. **Ganancia estimada** = SUM((precio_unitario_venta − precio_unitario_costo) × cantidad) de ventas ACTIVAS del período.
13. **Plan:** no se implementa control por plan esta noche. El usuario de demo es PRO y el dashboard devuelve todos los campos.
14. **Stock entero:** `stock_actual` se mantiene como entero esta noche (no se migra a decimal).
15. **Dependencias entre módulos Maven:** solo en una dirección. `compartido` y `seguridad` son base; `ventas` puede depender de `inventario` y `creditos`; `compras` de `inventario`; el dashboard vive en el módulo de aplicación o en uno que dependa de los demás. Prohibidos los ciclos. `Credito` referencia la venta por `ventaId` (Long), no por entidad `Venta`.
16. **Rutas:** las definidas en `docs/docs-md/AgroSIG_API_REST.md` (prefijo `/api/inventario/productos`, `/api/ventas`, `/api/compras`, `/api/creditos`, `/api/dashboard/resumen`). Faltantes que se agregan: CRUD de categorías en `/api/inventario/categorias`, `GET /api/inventario/productos/{id}`, `GET /api/creditos/{id}`, `GET /api/compras/{id}`.

## Reglas de trabajo

- **Trabaja por bloques** (plan abajo). Al terminar cada bloque: compila backend, corre el smoke test, verifica la app, haz commit y actualiza `docs/PROGRESO.md` (qué se hizo, qué se probó, pendientes). Luego detente y reporta.
- **Commits** en español con formato convencional: `feat(ventas): registrar venta a crédito con creación de crédito`.
- **Flyway:** nunca edites una migración ya existente; siempre crea una nueva versión. `ddl-auto` en `validate` (o `none`), nunca `update`/`create`.
- **No actualices versiones** de Java, Spring Boot, Expo, React Native ni dependencias existentes. No agregues librerías salvo que sea imprescindible (y dilo).
- **No reestructures** los módulos Maven ni la estructura de carpetas; extiende lo existente siguiendo sus convenciones.
- **No toques** `docs/*.docx`, `.idea/`, `.vscode/` ni `.gitignore` salvo necesidad justificada.
- **Nunca** ejecutes acciones destructivas sobre la base de datos (DROP, TRUNCATE, borrar el esquema) sin pedir confirmación.
- Si una decisión no está cubierta aquí, elige la opción más simple y consistente con la especificación, y anótala en `docs/PROGRESO.md`.
- Nunca inventes que algo funciona: si no lo probaste, dilo.

## Convenciones de código

**Backend:** nombres de dominio en español (`Producto`, `VentaServicioImpl`), infraestructura en inglés. Capas: Controlador → Servicio (interfaz + Impl) → Repositorio → Entidad; DTOs Request/Respuesta con Bean Validation; `BigDecimal` para dinero (creado desde String); `LocalDateTime`/`LocalDate`; `@Transactional` en toda operación que toque varias tablas; enums con `EnumType.STRING`; inyección por constructor con `@RequiredArgsConstructor` y campos `final`. Zona horaria America/Bogota.

**App:** TypeScript estricto en el código nuevo. Servicios por feature en `src/features/<modulo>/`. Todas las llamadas pasan por la instancia de Axios en `src/lib/axios.ts`. La URL base sale de la variable `EXPO_PUBLIC_API_URL` (archivo `.env`, con `.env.example` versionado), nunca hardcodeada. El interceptor adjunta el Bearer y ante 401 cierra sesión y lleva al login con el mensaje "Tu sesión ha expirado. Inicia sesión de nuevo."

**UI/UX (usuario rural, poco técnico):** textos en español sencillo, sin jerga; botones y campos de al menos 44 dp; toda pantalla maneja los estados cargando / vacío / error; montos en pesos colombianos con separador de miles (`$ 95.000`); confirmación antes de acciones irreversibles (anular venta); mensajes de éxito claros. Respeta el sistema de diseño existente (verde oscuro y dorado, `src/constants/theme.ts`) y reutiliza los componentes de `src/components/ui/`.

## Automatización

- `scripts/smoke-test.ps1` (PowerShell, estamos en Windows): registra dos usuarios, hace login, crea categoría y productos, registra compra (verifica que sube el stock), venta contado (verifica que baja), venta a crédito (verifica crédito creado), abono, venta con stock insuficiente (espera 409), acceso sin token (espera 401), acceso del usuario B a un producto del usuario A (espera 404), dashboard (verifica cifras). Imprime PASS/FAIL por paso y termina con código de salida distinto de 0 si algo falla. Se amplía en cada bloque.
- `scripts/start-demo.ps1`: arranca el backend con el perfil `demo`.
- `scripts/ip-local.ps1`: muestra la IP local actual y la línea exacta para poner en `.env` de la app.

## Datos de demo

Perfil Spring `demo` con un seeder en Java (`@Profile("demo")`, `CommandLineRunner`, idempotente: si el usuario demo existe, no hace nada). NO va en migraciones Flyway de producción.

- Usuario: Carlos Martínez, `demo@agrosig.co`, contraseña `Demo2026*`, negocio "Agropecuaria Don Carlos", plan PRO.
- Categorías: Concentrados, Medicamentos y vacunas, Suplementos, Insumos y equipos.
- ~15 productos realistas de la zona (concentrados de pollo y cerdo por bulto de 40 kg, vacunas, vitaminas, bebederos, comederos) con precios en COP coherentes; 2 o 3 en stock bajo y 1 sin stock.
- 3 proveedores; compras y unas 60 ventas repartidas en los últimos 30 días, incluyendo algunas de HOY.
- 5 o 6 clientes con créditos: uno vencido, uno por vencer en 2 días, uno con abonos parciales, uno pagado.
- **Todas las fechas son relativas a la fecha de ejecución** (`LocalDate.now()` menos N días), para que el dashboard siempre muestre "hoy" con datos.
- El stock final de cada producto debe ser coherente con compras menos ventas.

## Plan de la noche (bloques en orden)

| #   | Bloque                                                                                                                                         | Criterio de terminado                                               |
| --- | ---------------------------------------------------------------------------------------------------------------------------------------------- | ------------------------------------------------------------------- |
| 0   | Preparación: `.env`/`EXPO_PUBLIC_API_URL`, `scripts/ip-local.ps1`, `scripts/start-demo.ps1`, esqueleto de `smoke-test.ps1`, `docs/PROGRESO.md` | Backend arranca, app conecta usando `.env`                          |
| 1   | Seguridad: multi-tenant real en TODOS los módulos existentes, usuarioId desde el token, 401 correcto, `GlobalExceptionHandler` completo        | Smoke test: 401 sin token, 401 login malo, 404 entre usuarios       |
| 2   | Inventario: rutas de la app corregidas, CRUD productos y categorías, stock-bajo, estado calculado, pantallas conectadas                        | Crear, editar, buscar y desactivar productos desde la app           |
| 3   | Compras y proveedores: backend y pantalla de registrar compra conectada                                                                        | Compra sube stock y actualiza costo                                 |
| 4   | Ventas: contado y crédito, anulación, historial, detalle                                                                                       | Venta baja stock; crédito creado; 409 por stock; anulación revierte |
| 5   | Créditos: clientes, cartera con total, detalle, abonos, job de vencidos                                                                        | Abono actualiza saldo y estado                                      |
| 6   | Dashboard real: endpoint `/api/dashboard/resumen` y pantalla conectada con alertas                                                             | Métricas coinciden con los datos                                    |
| 7   | Datos de demo (perfil `demo`)                                                                                                                  | Con base limpia, `start-demo.ps1` deja la app lista para presentar  |
| 8   | Opcional: PDF de inventario; errores de TypeScript                                                                                             | —                                                                   |
| 9   | Congelamiento: sin features nuevas; solo bugs de la demo                                                                                       | Smoke test completo en verde                                        |

## Experiencia de uso para el campo (aplica a TODAS las pantallas)

- Legibilidad al sol: texto base de al menos 16 sp, montos importantes grandes, alto contraste. Respetar el tamaño de letra del sistema (no bloquear el escalado).
- Botones de al menos 48 dp, con ícono y texto (nunca solo ícono). Acción principal grande y abajo, al alcance del pulgar.
- Teclado numérico en cantidades, precios y montos. Cantidades con botones − / + además del campo. Montos formateados en pesos mientras se escribe.
- Venta rápida: buscar el producto, tocar, ajustar cantidad y confirmar. Meta: venta de 1 a 3 productos en menos de 60 segundos. Mostrar el total siempre visible.
- Anti doble envío: al tocar Confirmar, el botón se desactiva y muestra "Guardando..." hasta la respuesta. Nunca se debe poder registrar la misma venta, compra o abono dos veces por tocar rápido.
- Sin señal o servidor lento: timeout de 10 s. Mensaje claro y distinto al de otros errores: "No hay conexión. Revisa tu señal e inténtalo de nuevo", con botón Reintentar. El formulario conserva lo escrito; no se pierde nada.
- Errores en español sencillo, nunca códigos ni textos técnicos. Validación en el formulario antes de enviar, señalando el campo exacto.
- Confirmación antes de acciones irreversibles (anular venta) y mensaje de éxito claro después de cada operación.
- Estados en cada lista: cargando, vacío con acción sugerida ("Aún no tienes productos. Agrega el primero") y error con Reintentar. Deslizar hacia abajo para actualizar.
- El teclado nunca tapa el campo activo (KeyboardAvoidingView/scroll). El botón Atrás de Android se comporta de forma coherente.
- Contraseña con botón de mostrar/ocultar. Token solo en expo-secure-store; nunca imprimir tokens ni datos personales en logs.
- Vocabulario del negocio: "fiado", "abono", "le deben", "bultos". Evitar "crédito" a secas donde "fiado" se entienda mejor.
