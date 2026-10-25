# AgroSIG — Plan de desarrollo

Ya no hay fecha límite de demo: este documento reemplaza la antigua "Plan de la noche" de `CLAUDE.md` y ordena el desarrollo completo de AgroSIG según `docs/docs-md/`. Cada bloque, al terminar, sigue las reglas de trabajo de `CLAUDE.md`: compilar, smoke test ampliado, **pruebas unitarias JUnit 5 + Mockito de las reglas de negocio que toca**, verificar la app, commit, y actualizar `docs/PROGRESO.md`.

Estado de partida (bloques ya hechos, ver `docs/PROGRESO.md` para el detalle real probado): bloque 0 (preparación), bloque 1 (seguridad multi-tenant), pantalla de registro, bloque 2 (inventario y categorías), bloque 4 (ventas contado/crédito, anulación, historial) — bloque 3 (compras) fue saltado explícitamente y se retoma como bloque (b) aquí.

**Cambio de orden temporal (2026-10-04):** no se puede probar en celular hasta tener buen internet, así que el bloque (a) se divide en dos. **(a1) Correcciones técnicas** (scripts, migración de índices, limpieza de smoke test, script de desarrollo) se adelanta ahora. **(a2) Correcciones de la prueba manual en celular** queda en pausa hasta tener buena señal, y se retoma después de (h) (actualizar Expo), para corregir los hallazgos ya contra el Expo actualizado y no dos veces.

**Segundo ajuste (2026-10-04):** mientras sigue sin haber buena señal, se adelanta también **solo la parte backend** de (b) Compras, (c) Créditos/cartera y (d) Dashboard — sus pantallas móviles quedan para después de (h)/(a2), para no tocar pantallas que la actualización de Expo pueda volver a romper. Cada uno de (b)/(c)/(d) queda con una subsección **Backend** (ahora) y **Móvil** (después), dentro del mismo bloque. Nuevo orden canónico mientras duren estas limitaciones: **(a1) → (e) → (e2) → (b-backend) → (c-backend) → (d-backend) → (h) → (a2) → (b-móvil) → (c-móvil) → (d-móvil) → (f) → (g) → (i) → (j) → (k0) → (k) → (l)**.

## (a1) Correcciones técnicas

Parte técnica del bloque (a), sin depender de probar en un dispositivo físico:

- Scripts `.ps1` guardados en UTF-8 con BOM (PowerShell 5.1 los mostraba con mojibake, p. ej. "MÃ³dulos").
- `scripts/limpiar-smoke.ps1` (pendiente desde el bloque 1 de seguridad): borra únicamente los usuarios `smoketest*` y todos sus datos asociados (productos, categorías, ventas, créditos, clientes) de `agrosig_db`, en el orden correcto de llaves foráneas, con `-WhatIf`/confirmación y sin pasar la contraseña de MySQL como argumento de línea de comandos.
- Nueva migración con índices en `ventas.usuario_id` y `creditos.usuario_id`.
- `scripts/dev.ps1`: un solo comando que arranca el backend, actualiza `EXPO_PUBLIC_API_URL` con la IP local actual y lanza Expo con caché limpia.

**Criterio de terminado:** scripts sin mojibake, `scripts/limpiar-smoke.ps1` probado contra la base real (incluido `-WhatIf`), migración de índices verificada en base temporal.

## (e) Pruebas unitarias retroactivas de inventario, ventas, créditos y seguridad

JUnit 5 + Mockito para lo que se construyó antes de que existiera esta regla:

- `ProductoServicioImpl`, `CategoriaServicioImpl` (duplicados solo entre activos, reactivación, validación de categoría ajena).
- `VentaServicioImpl` (stock insuficiente, venta ya anulada, anulación con/sin abonos, venta a crédito sin cliente, cálculo de `calcularDesde` ya cubierto desde el fix de zona horaria).
- `CreditoServicioImpl` (pago mayor al saldo, crédito ya pagado, pago parcial correcto).
- Seguridad: `UsuarioAutenticado`, comportamiento de `JwtFiltro` ante token inválido, `SeguridadExceptionHandler`.
- Se agrega el plugin JaCoCo al `pom.xml` raíz (heredado por los 7 módulos).

**Criterio de terminado:** ≥70% de cobertura en la capa de servicio por módulo (RNF-MAN-02), todos los tests pasan.

## (e2) Cobertura real + regla `check` de JaCoCo

El bloque (e) dejó `modulo-inventario` justo en el mínimo (70.4%, sin margen) y `modulo-usuarios` sin ninguna prueba (fuera de su alcance). Este bloque cierra esos huecos con pruebas de negocio reales (no relleno) y convierte el umbral en una regla que falla el build:

- `modulo-inventario`: pruebas de `listarTodos()`, `listarConStockBajo()` (Producto) y `listar()`/`eliminar()` (Categoria), más las ramas felices de categoría válida que no se habían ejercitado.
- `ClienteServicioImpl` (`modulo-creditos`): sus 2 únicos métodos, `crear()` y `listar()`.
- `AuthServicioImpl` (`modulo-usuarios`): registro correcto, correo duplicado (409), login correcto y credenciales inválidas (verifica que la excepción de Spring Security se propaga sin atraparse). `DetallesUsuarioServicioImpl` (mismo paquete) también cubierto, de paso.
- Regla `check` de JaCoCo (`element=PACKAGE`, patrón `com.agrosig.*.servicio`, mínimo 70% `LINE COVEREDRATIO`) agregada al `pom.xml` raíz, bindeada a la fase `test` — si algún paquete `servicio` cae por debajo, `mvn test` (y por tanto el hook de pre-commit) falla citando el paquete exacto. Los módulos sin paquete `servicio` (`compartido`, `seguridad`, `app`) quedan excluidos porque ningún paquete suyo matchea el patrón, no por configuración aparte.
- Hallazgo real de la verificación: `jacoco:prepare-agent` acumula (`append=true` por defecto) sobre `jacoco.exec` entre corridas de `mvn test` sin `clean` — exactamente lo que hace el hook de pre-commit. Se fijó `append=false` para que cada corrida mida de verdad, no la de una corrida anterior.

**Criterio de terminado:** `modulo-inventario` ≥85%; `mvn test` (sin `clean`) falla de verdad si algún paquete `servicio` baja de 70%, probado desactivando pruebas temporalmente y confirmando el `BUILD FAILURE` antes de restaurarlas.

## (b) Compras y proveedores

Según HU-COM-01/02, CU-COM-01 y el modelo de datos.

### Backend (ahora)

- Entidad `Proveedor` (`nombre`, `telefono`, `productos_que_suministra`, `activo`) con soft delete, CRUD en `/api/compras/proveedores` (según `EP-COM-03`: `GET`/`POST`/`PUT`/`DELETE`).
- Entidades `Compra`/`ItemCompra` según el modelo de datos (`compras`: `usuario_id`, `proveedor_id` opcional, `total`, `observaciones`, `fecha_compra`; `items_compra`: `compra_id`, `producto_id`, `cantidad`, `precio_unitario`, `subtotal`).
- `POST /api/compras` (`EP-COM-01`): proveedor opcional, uno o más ítems con cantidad y precio de compra, `@Transactional`, sube `stock_actual` de cada producto y actualiza su `precio_compra` al último valor registrado (regla 7 de `CLAUDE.md`).
- `GET /api/compras` (`EP-COM-02`) con filtros `desde`/`hasta`/`proveedorId`.
- Aislamiento multi-tenant igual que el resto de los módulos.

**Criterio de terminado (backend):** compra sube stock y actualiza costo (ya en la regla 7 de `CLAUDE.md`), smoke test ampliado, pruebas unitarias JUnit del servicio de compras.

### Móvil (después de (h)/(a2))

- Pantalla de registrar compra conectada de verdad (hoy es una maqueta con `setTimeout`), directorio de proveedores. Se puede crear un proveedor directamente desde el formulario de compra (HU-COM-02 CA-04), sin salir de la pantalla.

**Criterio de terminado (móvil):** proveedor se puede crear desde el propio formulario de compra, pantalla conectada al backend real.

## (c) Créditos: cartera, detalle, abonos, job de vencidos

Completa lo que dejó pendiente el bloque 4 (que solo hizo alta/pago/listado básico de crédito y crear/listar cliente).

### Backend (ahora)

- `GET /api/creditos?estado=&clienteId=` (`EP-CRE-01`) con filtro real por estado (`PENDIENTE`/`PAGADO_PARCIAL`/`PAGADO_TOTAL`/`VENCIDO`/`ALL`) y por cliente, más `totalCarteraPendiente` agregado en la respuesta (`SUM(saldo_pendiente)` de los créditos activos — **no existe una tabla `cartera`**, es un campo calculado).
- `GET /api/creditos/{id}` (`EP-CRE-01`/regla 16 de `CLAUDE.md`, pendiente desde el bloque 1 — nunca se implementó).
- Nueva entidad/tabla `Pago`/`pagos_credito` (`credito_id`, `monto`, `fecha_pago`, `observaciones`) — **hoy no existe**: `CreditoServicioImpl.registrarPago` solo incrementa `montoPagado` en `Credito` sin guardar historial. Se agrega la tabla, se inserta un `Pago` en cada abono (inmutable, sin editar ni eliminar), y se agrega `GET /api/creditos/{id}/pagos` (`EP-CRE-03`).
- `PUT /api/creditos/clientes/{id}` (`EP-CRE-04`, el bloque 4 solo hizo crear/listar).
- Job `@Scheduled` diario 7:00 AM `America/Bogota` (ya descrito en la regla 9 de `CLAUDE.md` y confirmado por CU-CRE-02): créditos con `fecha_limite < hoy` y estado en `(PENDIENTE, PAGADO_PARCIAL)` → `VENCIDO`; idempotente; nunca marca vencido un crédito `PAGADO_TOTAL`.

**Criterio de terminado (backend):** abono actualiza saldo y estado (ya en `CLAUDE.md`), cartera consolidada correcta, historial de pagos inmutable, job idempotente verificado corriéndolo dos veces seguidas sin efectos duplicados.

### Móvil (después de (h)/(a2))

- Pantalla de cartera: lista ordenada por fecha de crédito (más antiguos primero), total de cartera pendiente consolidado arriba, filtro por estado, créditos vencidos destacados en rojo. Detalle de crédito con historial de abonos.

**Criterio de terminado (móvil):** cartera visible y correcta en la app, historial de pagos visible.

## (d) Dashboard real

### Backend (ahora)

- Nuevo endpoint `GET /api/dashboard/resumen` (`EP-DASH-01`), viviendo en `modulo-app` (ya depende de inventario/ventas/creditos, regla 15 de `CLAUDE.md`). Campos exactos: `ventasHoy`, `ventasMes`, `gananciaEstimadaMes` (regla 12), `productosStockBajo`, `productosSinStock`, `totalCarteraPendiente`, `ultimosMovimientos` (últimos 5, ventas y compras con tipo/monto/fecha), `alertasActivas` (stock bajo + créditos vencidos o a ≤3 días, regla 10).
- Sin distinción de plan: todos los campos siempre (regla 13 de `CLAUDE.md` sigue vigente).
- **Nota del bloque (e)/fix(ventas):** `items_venta.precio_compra` existe desde la migración V6 pero es `NULL` en las ventas registradas antes de esa migración (no se puede reconstruir el costo histórico retroactivamente). El cálculo de `gananciaEstimadaMes` debe **excluir los ítems con `precio_compra` NULL** de la suma, y la respuesta del endpoint debe indicar explícitamente **cuántas ventas quedaron fuera del cálculo** por esa razón (p. ej. un campo `ventasExcluidasDeGanancia`), para que el dato no sea engañoso.

**Criterio de terminado (backend):** métricas coinciden con los datos reales de la base (ya en `CLAUDE.md`), `gananciaEstimadaMes` nunca mezcla ítems con costo histórico desconocido sin avisarlo.

### Móvil (después de (h)/(a2))

- `dashboard.tsx` reemplaza los datos hardcodeados (ganancia falsa, gráfico de barras inventado) por datos reales del endpoint. La gráfica usa `ventasUltimos7Dias` (7 días, de hoy−6 a hoy, días sin ventas en 0).
- **`alertasActivas` es solo un conteo.** La pantalla debe permitir ver qué productos y qué fiados generan las alertas: productos con `GET /api/inventario/productos/stock-bajo` y fiados con `GET /api/creditos` (vencidos o que vencen en ≤ 3 días), o un endpoint de detalle si hace falta. Ojo: `stock-bajo` hoy usa `stock_actual <= stock_minimo` sin exigir `stock_minimo > 0`, así que también trae productos con mínimo 0 y stock 0, que la regla 10 no cuenta como alerta. Alinear antes de usarlo para el detalle.
- Si `ventasExcluidasDeGanancia > 0`, mostrar un aviso corto junto a la ganancia (p. ej. "No incluye N ventas antiguas sin costo registrado").

**Criterio de terminado (móvil):** el dashboard carga en menos de 2 segundos con datos de prueba (HU-DASH-01 CA-06).

## (h) Actualizar Expo SDK 51 a la versión estable actual

- Correr `npx expo-doctor` y `npx expo install --check` al momento de ejecutar este bloque (no se fija de antemano un número de versión que puede quedar desactualizado para cuando se llegue aquí).
- Actualizar Expo / React Native / Expo Router en conjunto, siguiendo el changelog oficial de la versión destino.
- Re-verificar `tsc --noEmit`, bundling (`expo export`) y cada pantalla existente.

**Criterio de terminado:** `expo-doctor` sin advertencias, la app arranca y todas las pantallas existentes siguen funcionando igual que antes de actualizar.

## (a2) Correcciones de la prueba manual en celular

Pendiente de que el usuario pase la lista de hallazgos de probar la app en un dispositivo real. Se retoma después de (h) para corregir ya contra el Expo actualizado.

**Criterio de terminado:** cada hallazgo reportado corregido y re-verificado (con smoke test si aplica).

## (f) Reportes PDF

Según RF-REP-01 a RF-REP-04 y el flujo completo de CU-REP-01 (que menciona explícitamente cuatro tipos de reporte, aunque el spec de `AgroSIG_API_REST.md` solo documente dos formalmente):

- `GET /api/reportes/ventas?desde=&hasta=` (`EP-REP-01`).
- `GET /api/reportes/inventario` (`EP-REP-02`, valorización = `SUM(stock_actual × precio_compra)`).
- Reporte de créditos/cartera (sin endpoint documentado en el spec — se define al implementar, siguiendo el mismo patrón).
- Reporte de ganancias (ídem — aplica la misma exclusión de ítems con `precio_compra` NULL que el bloque (d)).
- Todos PDF binario, `Content-Type: application/pdf`, encabezado con nombre del negocio + período + fecha de generación.
- Librería: **OpenPDF** (no iText 7 — iText 7 es AGPL, incompatible con un producto de código cerrado; OpenPDF es LGPL/MPL). Nueva dependencia backend, justificada.
- Móvil: descarga y comparte con `expo-sharing` (nueva dependencia móvil, justificada).
- **Decisión de negocio:** los reportes se generan bajo demanda y no se almacenan — manda la regla de negocio explícita de CU-REP-01 ("el backend no almacena los PDFs generados") sobre RF-REP-06 del SRS (que pide guardar historial de reportes); la contradicción entre ambos documentos se anota para el bloque (l).

**Criterio de terminado:** los 4 PDFs se generan en menos de 5 segundos con hasta 500 registros (RNF-REN-05), se pueden compartir desde el celular.

## (g) Pulido: ortografía/tildes y consistencia visual

Va después de (h) para no pulir pantallas que la actualización de Expo pueda volver a tocar.

- Revisar todas las pantallas (incluidas las nuevas de compras/créditos/dashboard/reportes) por tildes y por uso de vocabulario técnico en vez del vocabulario del negocio ("fiado", "abono", regla de "Experiencia de uso para el campo").
- Evaluar extraer el header verde repetido manualmente en cada pantalla a un componente compartido (`ScreenContainer` ya existe en `src/components/layout/` pero ninguna pantalla lo usa).
- Revisar si conviene paginar `GET /api/inventario/productos` si el catálogo de productos de prueba ya creció mucho (desviación anotada desde el bloque 2).

**Criterio de terminado:** sin errores ortográficos visibles, mismo patrón visual en todas las pantallas.

## (i) Modo offline con sincronización

Según RF-OFF-01 a 06 y Arquitectura General 5.2/6.3, con un ajuste explícito del usuario sobre lo que documenta la arquitectura:

- `expo-sqlite` local: `productos_local` (solo lectura, caché del inventario), `ventas_pendientes`, `compras_pendientes`, `cola_sync`.
- Detección de conectividad con `NetInfo`; indicador visual de modo offline; sincronización de los registros pendientes en orden cronológico al reconectar.
- **Cambio pedido explícitamente por el usuario, sobre-escribiendo lo que dice la arquitectura documentada** ("resolución de conflictos priorizando el timestamp más reciente"): cada registro creado offline lleva un **id generado en el cliente (UUID)** que viaja al backend como clave de idempotencia. El backend detecta ese id repetido (columna única `cliente_uuid` por usuario en `ventas`/`compras`) y lo ignora en vez de crear un duplicado, en vez de decidir por timestamp. Más seguro que last-write-wins, que puede perder datos silenciosamente.

**Criterio de terminado:** una venta registrada en modo avión se sincroniza al recuperar señal sin duplicarse, incluso si el request de sincronización se reintenta.

## (j) Notificaciones push

Antes de implementar, comparar **Expo Push API** (el backend llama directamente al servicio de push de Expo con el token del dispositivo, sin infraestructura adicional) frente a **Firebase Admin SDK** (requiere un proyecto Firebase aparte) — se elige la opción más simple que cumpla el requisito, a confirmar al ejecutar el bloque (la app ya usa Expo, así que Expo Push API es la candidata natural salvo que aparezca una limitación real).

- Disparada desde la verificación de stock bajo tras una venta (HU-INV-04) y desde el job de créditos vencidos del bloque (c) (HU-CRE-03).

**Criterio de terminado:** notificación llega cuando el stock de un producto baja al mínimo, y cuando un crédito se vence.

## (k0) Seguridad y rendimiento

- Límite de intentos de login contra fuerza bruta (Bucket4j).
- CORS restringido a los dominios reales (revisar `CorsConfig` en `modulo-compartido`, hoy probablemente demasiado abierto).
- Revisión contra el OWASP API Security Top 10, con informe de hallazgos escrito.
- Escaneo de dependencias vulnerables (OWASP Dependency-Check o Dependabot).
- Logs sin datos personales ni tokens (auditar los niveles `DEBUG` actuales).
- Pruebas de carga con k6 sobre login, venta y listados, con las metas exactas ya documentadas: **RNF-REN-01** (95% de peticiones &lt;2s con 50 usuarios concurrentes), **RNF-REN-02** (throughput ≥100 req/s con &lt;2s de respuesta). Corregir lo que aparezca: índices, consultas N+1, paginación, pool de conexiones HikariCP.
- **Control de concurrencia sobre `stock_actual`** en compras y ventas: hoy es leer-modificar-guardar, así que dos operaciones simultáneas sobre el mismo producto pueden perder una actualización. Evaluar actualización atómica en SQL (`UPDATE productos SET stock_actual = stock_actual + :n WHERE id = :id`, con condición `stock_actual >= :n` en ventas) frente a bloqueo optimista con `@Version`, y validarlo con la prueba de carga (anotado en el bloque (b)).
- Límite de tamaño (`@Size(max)`) en la lista `items` de compras y ventas (OWASP API4, consumo de recursos sin límite), y evaluar con EXPLAIN un índice compuesto `compras(usuario_id, fecha_compra)` (hallazgos menores del revisor en (b)).
- Paginación de `GET /api/compras` (la spec dice "historial paginado"; hoy devuelve lista completa, igual que ventas).
- Spring Boot Actuator para monitoreo básico.
- Verificación contra RNF-SEG-01 a 06: HTTPS/TLS 1.2+, BCrypt ≥10, JWT ≤24h, ningún endpoint sin autenticación salvo `/auth/**`, tokens solo en `expo-secure-store`, sanitización de entradas.
- **Rendimiento de la app en gama baja** (anotado en el bloque (h)), porque el usuario rural usa celulares viejos y con poca RAM:
  - Probar en un celular de gama baja (2 GB de RAM o menos, Android 7–9), o en un emulador con ese perfil: AVD con API 24, 1–2 GB de RAM y CPU limitada.
  - Usar un build de release (EAS / `expo run:android --variant release`), no Expo Go, que agrega su propia carga.
  - Medir el **tiempo de arranque en frío** hasta que se ve el login o el dashboard.
  - Medir la **fluidez de las listas** de inventario e historial de ventas con muchos registros, usando el usuario de `scripts/datos-volumen.ps1`: cuadros perdidos con el monitor de rendimiento de React Native o con `adb shell dumpsys gfxinfo`.
  - Fijar metas y corregir lo que aparezca: `FlatList` con `getItemLayout`/`windowSize`/`initialNumToRender`, `React.memo` en las filas, paginación si hace falta.

**Criterio de terminado:** informe OWASP sin hallazgos críticos abiertos, metas de k6 cumplidas.

## (k) Despliegue en la nube

- Backend + MySQL administrado en **Railway** (Render no ofrece MySQL administrado).
- Dominio propio con HTTPS para la API (ej. `api.agrosig.co`).
- Respaldos automáticos de la base de datos.
- Landing page del producto en **Vercel** (`agrosig.co`).
- Publicación de la app en Google Play Store vía **Expo EAS Build** (al menos en Internal Testing).
- **Job de créditos vencidos con varias instancias** (anotado en el bloque (c)): si el backend se despliega con más de una instancia, el `@Scheduled` de las 7:00 a. m. corre en cada una. Hoy es inofensivo, porque es un solo `UPDATE` masivo e idempotente (la segunda instancia marca 0). Si el job crece (por ejemplo, si envía notificaciones), evaluar ShedLock u otro bloqueo distribuido para que corra una sola vez.

**Criterio de terminado:** backend accesible en el dominio propio con HTTPS válido, respaldos verificados, app instalable desde Play Store (o Internal Testing), landing pública activa.

## (l) Actualizar la documentación de `docs/`

Una vez implementado todo lo anterior, actualizar `docs/docs-md/AgroSIG_API_REST.md` (y lo que corresponda de Modelo de Datos y Casos de Uso) para reflejar el sistema real, no el documento original:

- Formato real de `ApiRespuesta` (a decidir si para entonces se retomó la desviación de `exito`/`datos` vs `success`/`data` — ver `docs/PROGRESO.md`).
- Rutas reales agregadas que no estaban en el spec original: `/api/inventario/categorias`, `/api/creditos/clientes`, `/api/ventas/{id}/anular`, filtros de período, etc.
- **RNF-POR-01** (`docs/docs-md/AgroSIG_RNF_Requisitos_No_Funcionales.md`) pide Android 5.0 (API 21). Debe actualizarse a la versión mínima real: **Android 7.0 (API 24)** (anotado en el bloque (h)).
  - **Justificación:** API 24 es el `minSdk` de Expo SDK 58 / React Native 0.88. Se verificó en `node_modules/react-native/gradle/libs.versions.toml` y en el plugin de autolinking de Expo, y no se puede bajar.
  - SDK 51 ya exigía API 23, así que API 21 nunca se cumplió con Expo.
  - Mantener API 21 obligaría a quedarse en un SDK que el Expo Go actual no abre.
  - API 24 o superior cubre aprox. el 99,1% de los Android activos según los datos de distribución de Google de Android Studio (corte 1-dic-2025). API 21 cubría el 99,9%: se pierde ~0,8%, Android 5.x y 6.0.
  - El criterio de prueba "emulador con API 21" pasa a "emulador con API 24".
- Resolver y documentar contradicciones encontradas en el camino, por ejemplo: el SRS (RF-REP-06) pide guardar historial de reportes, pero CU-REP-01 dice explícitamente que no se almacenan — decidir cuál manda (ya resuelto operativamente en el bloque (f): no se almacenan) y dejarlo escrito de forma consistente en ambos documentos.

**Criterio de terminado:** `docs/docs-md/` sin contradicciones con el código real, verificado contra el smoke test y los endpoints reales.

---

## Pendientes heredados de `docs/PROGRESO.md`

- Desviación de `ApiRespuesta` (`exito`/`mensaje`/`datos` en vez de `success`/`mensaje`/`data`) — revisar en el bloque (l), o antes si el usuario lo pide.
- Contraseña de MySQL sin rotar (está fuera del código fuente desde el bloque 0, pero es la misma).
- Limpieza de datos de smoke test en `agrosig_db` — resuelto por `scripts/limpiar-smoke.ps1` en el bloque (a1).
- Paginación de `GET /api/inventario/productos` — revisar en el bloque (g) si el catálogo de prueba crece mucho.
