**AgroSIG**  |  Diagramas de Flujo  |  v1.0

**AgroSIG**

Sistema de Gestión e Inventario Agropecuario

**DIAGRAMAS DE FLUJO**

Especificación de Flujos de Proceso  —  Versión 1.0

*Notación estándar: Inicio/Fin · Proceso · Decisión · E/S · Subproceso*

| **Proyecto** | AgroSIG — Sistema de Gestión Agropecuaria |
| --- | --- |
| **Tipo de doc.** | Diagramas de Flujo — Especificación textual y visual |
| **Total flujos** | 9 diagramas de flujo |
| **Módulos** | General, Auth, Inventario, Ventas, Compras, Créditos, Offline/Sync |
| **Notación** | Estándar ANSI/ISO — Flowchart Symbols |
| **Versión** | 1.0 |
| **Fecha** | Junio 2026 |
| **Estado** | Borrador en revisión |
| **Autor** | Alcides Damián Mejía Muñóz |
| **Institución** | Universidad de Córdoba  —  Semillero Innovarium |

**  ****Historial de Revisiones**

| **Versión** | **Fecha** | **Descripción** | **Autor** |
| --- | --- | --- | --- |
| 1.0 | Junio 2026 | Versión inicial — Diagramas de Flujo AgroSIG | A. Mejía |

**1.  Introducción**

**1.1  ****Propósito**

Este documento describe los diagramas de flujo del sistema AgroSIG. Cada flujo especifica de manera detallada y paso a paso cómo el sistema procesa una operación: qué hace el usuario, qué hace el sistema, qué decisiones se toman y qué ocurre en cada escenario (flujo normal, errores, condiciones especiales).

Los flujos documentados aquí son la base para construir los diagramas visuales en herramientas como draw.io, Lucidchart o Eraser.io.

**1.2  ****Simbología utilizada**

| **Símbolo / Forma** | **Significado y uso** |
| --- | --- |
| **Inicio / Fin (óvalo)** | Marca el punto de inicio o fin del flujo. Siempre hay uno al principio y uno al final. |
| **Proceso (rectángulo)** | Acción o instrucción que el sistema o el actor ejecuta (cálculo, guardado, redirección). |
| **Decisión (rombo)** | Punto donde el flujo se bifurca según una condición. Tiene siempre al menos dos salidas (Sí/No). |
| **Entrada/Salida — E/S (paralelogramo)** | Interacción con el usuario: mostrar pantalla, mostrar mensaje, recibir datos del formulario. |
| **Subproceso (rectángulo con bordes dobles)** | Referencia a otro flujo detallado (ej. DF-AUTH-01). Evita repetir pasos ya descritos. |
| **Conector (círculo)** | Conecta partes del flujo que continúan en otro punto del diagrama, evitando líneas cruzadas. |

**1.3  ****Convenciones de identificación**

- ID formato: DF-MODULO-NN (ej. DF-VEN-01 = Diagrama de Flujo de Ventas número 1).

- DF-GEN: flujos de nivel general del sistema.

- DF-AUTH: flujos del módulo de autenticación.

- DF-INV: flujos del módulo de inventario.

- DF-VEN: flujos del módulo de ventas.

- DF-COM: flujos del módulo de compras.

- DF-CRE: flujos del módulo de créditos.

- DF-SYN: flujos del sistema de sincronización offline.

**2.  Resumen de Diagramas de Flujo**

AgroSIG v1.0 tiene 9 diagramas de flujo especificados:

| **ID** | **Nombre del flujo** | **Módulo** | **Trigger** |
| --- | --- | --- | --- |
| **DF-GEN-01** | Flujo General de la Aplicación | Sistema completo | El usuario abre la aplicación AgroSIG en su dispositivo. |
| **DF-AUTH-01** | Registro de Usuario | Autenticación | El usuario selecciona 'Crear cuenta' en la pantalla de login. |
| **DF-AUTH-02** | Inicio de Sesión | Autenticación | El usuario ingresa correo y contraseña y toca 'Iniciar sesión'. |
| **DF-INV-01** | Registrar Producto en Inventario | Inventario | El usuario toca '+' en la pantalla de inventario. |
| **DF-VEN-01** | Registrar Venta a Contado | Ventas | El usuario toca 'Registrar venta' en el dashboard o módulo de ventas. |
| **DF-VEN-02** | Registrar Venta a Crédito (Fiado) | Ventas | El usuario selecciona tipo de pago 'A crédito' en el formulario de venta. |
| **DF-COM-01** | Registrar Compra a Proveedor | Compras | El usuario toca 'Registrar compra' en el dashboard o módulo de compras. |
| **DF-CRE-01** | Registrar Pago de Crédito | Créditos | El usuario selecciona un crédito activo y toca 'Registrar pago'. |
| **DF-SYN-01** | Sincronización Offline → Online | Sistema / Offline | NetInfo detecta que el dispositivo recuperó conexión a internet. |

**3.  Especificación Detallada de Flujos**

**3.1  ****Flujo General**

| **DF-GEN-01  **— **Flujo General de la Aplicación** |
| --- |
| **Módulo** | Sistema completo |
| **Actor** | Usuario / Sistema |
| **Trigger** | El usuario abre la aplicación AgroSIG en su dispositivo. |
| **Descripción** | Flujo de alto nivel que describe el comportamiento general de la app desde el inicio hasta las acciones principales. |
| **N°** **Símbolo** **Paso / Acción** **Decisión / Resultado** **1** **Inicio/Fin** INICIO — Usuario abre la app AgroSIG. — **2** **Proceso** El sistema verifica si existe token JWT en expo-secure-store. — **3** **Decisión** ¿Existe token válido y no expirado? Sí → ir al Dashboard. No → ir al Login. **4** **E/S** [No] Mostrar pantalla de Login / Registro. — **5** **Decisión** ¿El usuario tiene cuenta? Sí → Login. No → Registro. **6** **Subproceso** [Registro] Ejecutar DF-AUTH-01 (Registro de usuario). — **7** **Subproceso** [Login] Ejecutar DF-AUTH-02 (Inicio de sesión). — **8** **Proceso** Login exitoso → guardar token JWT en expo-secure-store. — **9** **E/S** Mostrar pantalla Dashboard con resumen del negocio. — **10** **Decisión** ¿Qué acción elige el usuario? Venta / Compra / Inventario / Créditos / Reportes / Cerrar sesión. **11** **Subproceso** Ejecutar el flujo correspondiente (DF-VEN-01, DF-INV-01, etc.). — **12** **Conector** Al terminar cualquier acción, regresar al Dashboard. — **13** **Inicio/Fin** FIN — El usuario cierra la app o cierra sesión. — |

**3.2  ****Módulo de Autenticación**

| **DF-AUTH-01  **— **Registro de Usuario** |
| --- |
| **Módulo** | Autenticación |
| **Actor** | Usuario no registrado |
| **Trigger** | El usuario selecciona 'Crear cuenta' en la pantalla de login. |
| **Descripción** | Flujo completo del proceso de registro de una nueva cuenta de usuario en AgroSIG. |
| **N°** **Símbolo** **Paso / Acción** **Decisión / Resultado** **1** **Inicio/Fin** INICIO — Usuario toca 'Crear cuenta'. — **2** **E/S** Mostrar formulario: nombre, correo, contraseña. — **3** **E/S** Usuario completa los campos y toca 'Registrarse'. — **4** **Proceso** Validar formato del correo y longitud de contraseña (≥ 8 caracteres). — **5** **Decisión** ¿Los datos son válidos? Sí → continuar. No → mostrar error en campo. **6** **Proceso** [No válido] Resaltar campo con error y mostrar mensaje descriptivo. Volver al paso 3. — **7** **Proceso** Enviar POST /api/auth/registro al backend. — **8** **Proceso** Backend verifica que el correo no esté registrado previamente. — **9** **Decisión** ¿El correo ya existe en la BD? Sí → error duplicado. No → crear cuenta. **10** **E/S** [Correo duplicado] Mostrar: 'Este correo ya tiene una cuenta'. Volver al paso 3. — **11** **Proceso** Backend hashea contraseña con BCrypt (strength 10) y crea registro en tabla usuarios. — **12** **Proceso** Backend emite token JWT firmado (24h) y retorna AuthRespuestaDto. — **13** **Proceso** App guarda token en expo-secure-store. — **14** **E/S** Mostrar mensaje de bienvenida y redirigir al Dashboard. — **15** **Inicio/Fin** FIN — Usuario autenticado en el Dashboard. — |

| **DF-AUTH-02  **— **Inicio de Sesión** |
| --- |
| **Módulo** | Autenticación |
| **Actor** | Usuario registrado |
| **Trigger** | El usuario ingresa correo y contraseña y toca 'Iniciar sesión'. |
| **Descripción** | Flujo de autenticación con JWT. Incluye detección de token existente al abrir la app. |
| **N°** **Símbolo** **Paso / Acción** **Decisión / Resultado** **1** **Inicio/Fin** INICIO — App verifica expo-secure-store al abrir. — **2** **Decisión** ¿Existe token válido en el dispositivo? Sí → ir al Dashboard directamente. No → mostrar Login. **3** **E/S** [No hay token] Mostrar pantalla de Login. — **4** **E/S** Usuario ingresa correo y contraseña. — **5** **Proceso** Enviar POST /api/auth/login al backend. — **6** **Proceso** Backend busca usuario por correo en tabla usuarios. — **7** **Decisión** ¿El correo existe y la contraseña coincide con el hash BCrypt? Sí → emitir token. No → error. **8** **E/S** [Credenciales incorrectas] Mostrar: 'Correo o contraseña incorrectos'. Volver al paso 4. — **9** **Proceso** Backend emite token JWT (24h) y actualiza ultima_sesion del usuario. — **10** **Proceso** App guarda token en expo-secure-store. — **11** **E/S** Redirigir al Dashboard. — **12** **Inicio/Fin** FIN — Sesión activa. Token disponible para peticiones. — |

**3.3  ****Módulo de Inventario**

| **DF-INV-01  **— **Registrar Producto en Inventario** |
| --- |
| **Módulo** | Inventario |
| **Actor** | Propietario del negocio (autenticado) |
| **Trigger** | El usuario toca '+' en la pantalla de inventario. |
| **Descripción** | Flujo para agregar un nuevo producto al inventario del negocio con precios y stock. |
| **N°** **Símbolo** **Paso / Acción** **Decisión / Resultado** **1** **Inicio/Fin** INICIO — Usuario toca '+' en inventario. — **2** **E/S** Mostrar formulario: nombre, categoría, unidad, precio compra, precio venta, stock inicial, stock mínimo. — **3** **E/S** Usuario completa los campos y toca 'Guardar'. — **4** **Proceso** Validar campos obligatorios (nombre, precio venta, stock inicial). — **5** **Decisión** ¿Todos los campos obligatorios están completos? Sí → continuar. No → resaltar campo vacío. **6** **Decisión** ¿Precio de venta < precio de compra? Sí → mostrar advertencia (no bloqueo). No → continuar. **7** **E/S** [Advertencia precio] Mostrar: '¿El precio de venta es menor al de compra. ¿Continuar?' — **8** **Proceso** Enviar POST /api/inventario/productos con token JWT. — **9** **Proceso** Backend valida que no exista producto con el mismo nombre para el usuario. — **10** **Decisión** ¿Nombre duplicado para este usuario? Sí → error. No → guardar. **11** **E/S** [Duplicado] Mostrar: 'Ya tienes un producto con ese nombre'. Volver al formulario. — **12** **Proceso** Backend crea registro en tabla productos con usuario_id del token JWT. — **13** **E/S** Actualizar listado de inventario y mostrar el nuevo producto. — **14** **Inicio/Fin** FIN — Producto registrado exitosamente. — |

**3.4  ****Módulo de Ventas**

| **DF-VEN-01  **— **Registrar Venta a Contado** |
| --- |
| **Módulo** | Ventas |
| **Actor** | Propietario del negocio (autenticado) |
| **Trigger** | El usuario toca 'Registrar venta' en el dashboard o módulo de ventas. |
| **Descripción** | Flujo principal de registro de venta con uno o más productos, pago a contado y descuento automático de stock. |
| **N°** **Símbolo** **Paso / Acción** **Decisión / Resultado** **1** **Inicio/Fin** INICIO — Usuario toca 'Registrar venta'. — **2** **E/S** Mostrar formulario de venta vacío con buscador de productos. — **3** **E/S** Usuario busca y selecciona producto. — **4** **E/S** Usuario ingresa cantidad del producto. — **5** **Proceso** Sistema calcula subtotal = cantidad × precio_venta del producto. — **6** **Decisión** ¿Usuario desea agregar más productos? Sí → volver al paso 3. No → continuar. **7** **E/S** Usuario selecciona tipo de pago: 'Contado'. — **8** **E/S** Sistema muestra total de la venta. Usuario toca 'Confirmar'. — **9** **Decisión** ¿Hay conexión a internet? Sí → enviar al backend. No → guardar offline (solo Pro). **10** **Subproceso** [Offline - Plan Pro] Guardar venta en SQLite local con estado='pendiente'. Confirmar localmente. — **11** **Proceso** [Online] Enviar POST /api/ventas con token JWT. — **12** **Proceso** Backend inicia transacción @Transactional. — **13** **Proceso** Para cada ítem: verificar stock_actual >= cantidad. — **14** **Decisión** ¿Algún producto sin stock suficiente? Sí → rollback + error. No → continuar. **15** **E/S** [Sin stock] Mostrar: 'Stock insuficiente para [producto]'. Volver al formulario. — **16** **Proceso** Crear registro en tabla ventas con tipo_pago=CONTADO. — **17** **Proceso** Crear registros en tabla items_venta con precios históricos. — **18** **Proceso** Descontar stock: UPDATE productos SET stock_actual = stock_actual - cantidad. — **19** **Proceso** Verificar si algún producto alcanzó stock mínimo → generar alerta. — **20** **Proceso** Commit de la transacción. — **21** **E/S** Mostrar confirmación de venta y regresar al Dashboard. — **22** **Inicio/Fin** FIN — Venta registrada. Stock actualizado. — |

| **DF-VEN-02  **— **Registrar Venta a Crédito (Fiado)** |
| --- |
| **Módulo** | Ventas |
| **Actor** | Propietario del negocio (autenticado, plan Pro) |
| **Trigger** | El usuario selecciona tipo de pago 'A crédito' en el formulario de venta. |
| **Descripción** | Extensión del flujo de venta que incluye la selección de cliente y la creación automática del crédito en cartera. |
| **N°** **Símbolo** **Paso / Acción** **Decisión / Resultado** **1** **Inicio/Fin** INICIO — Usuario selecciona 'A crédito' como tipo de pago. — **2** **E/S** Sistema solicita seleccionar o crear cliente. — **3** **Decisión** ¿El cliente ya existe? Sí → buscar y seleccionar. No → crear cliente nuevo. **4** **E/S** [Nuevo cliente] Mostrar formulario: nombre y teléfono. — **5** **Proceso** Crear registro en tabla clientes con usuario_id del token. — **6** **E/S** Sistema muestra cliente seleccionado y total del crédito a generar. — **7** **E/S** Usuario toca 'Confirmar venta'. — **8** **Proceso** Backend inicia transacción @Transactional. — **9** **Proceso** Crear registro en tabla ventas con tipo_pago=CREDITO y cliente_id. — **10** **Proceso** Crear registros en items_venta con precios históricos. — **11** **Proceso** Descontar stock de cada producto vendido. — **12** **Proceso** Crear automáticamente registro en tabla creditos: monto_total=total venta, monto_pagado=0, estado=PENDIENTE. — **13** **Proceso** Commit de la transacción. — **14** **E/S** Mostrar: 'Venta registrada. Crédito creado para [cliente]'. Regresar al Dashboard. — **15** **Inicio/Fin** FIN — Venta y crédito registrados en una sola transacción. — |

**3.5  ****Módulo de Compras**

| **DF-COM-01  **— **Registrar Compra a Proveedor** |
| --- |
| **Módulo** | Compras |
| **Actor** | Propietario del negocio (autenticado) |
| **Trigger** | El usuario toca 'Registrar compra' en el dashboard o módulo de compras. |
| **Descripción** | Flujo de registro de compra de productos a proveedor con actualización automática del stock. |
| **N°** **Símbolo** **Paso / Acción** **Decisión / Resultado** **1** **Inicio/Fin** INICIO — Usuario toca 'Registrar compra'. — **2** **E/S** Mostrar formulario de compra con selector de proveedor. — **3** **Decisión** ¿El usuario quiere seleccionar proveedor? Sí → buscar/crear proveedor. No → dejar en blanco. **4** **E/S** Usuario busca y selecciona el primer producto. — **5** **E/S** Usuario ingresa cantidad y precio de compra por unidad. — **6** **Proceso** Sistema calcula subtotal = cantidad × precio_unitario. — **7** **Decisión** ¿Usuario desea agregar más productos? Sí → volver al paso 4. No → continuar. **8** **E/S** Sistema muestra total de la compra. Usuario toca 'Confirmar compra'. — **9** **Proceso** Enviar POST /api/compras con token JWT. — **10** **Proceso** Backend inicia transacción @Transactional. — **11** **Proceso** Crear registro en tabla compras con proveedor_id (puede ser null). — **12** **Proceso** Crear registros en tabla items_compra. — **13** **Proceso** Incrementar stock: UPDATE productos SET stock_actual = stock_actual + cantidad. — **14** **Proceso** Actualizar precio_compra del producto con el nuevo valor registrado. — **15** **Proceso** Commit de la transacción. — **16** **E/S** Mostrar confirmación y regresar al Dashboard. — **17** **Inicio/Fin** FIN — Compra registrada. Stock aumentado. — |

**3.6  ****Módulo de Créditos**

| **DF-CRE-01  **— **Registrar Pago de Crédito** |
| --- |
| **Módulo** | Créditos |
| **Actor** | Propietario del negocio (autenticado, plan Pro) |
| **Trigger** | El usuario selecciona un crédito activo y toca 'Registrar pago'. |
| **Descripción** | Flujo para abonar o cancelar un crédito de cliente, con actualización automática del saldo y estado. |
| **N°** **Símbolo** **Paso / Acción** **Decisión / Resultado** **1** **Inicio/Fin** INICIO — Usuario selecciona crédito y toca 'Registrar pago'. — **2** **E/S** Sistema muestra: monto total, monto pagado y saldo pendiente del crédito. — **3** **E/S** Usuario ingresa el monto del pago. — **4** **Proceso** Sistema valida que el monto sea > 0 y ≤ saldo_pendiente. — **5** **Decisión** ¿El monto es válido? Sí → continuar. No → mostrar error. **6** **E/S** [Inválido] Mostrar: 'El pago no puede superar el saldo de $X'. Volver al paso 3. — **7** **Proceso** Enviar POST /api/creditos/{id}/pagos con token JWT. — **8** **Proceso** Backend inicia transacción @Transactional. — **9** **Proceso** Crear registro en tabla pagos_credito. — **10** **Proceso** Actualizar crédito: monto_pagado += monto. saldo_pendiente = monto_total - monto_pagado. — **11** **Decisión** ¿saldo_pendiente = 0? Sí → estado = PAGADO_TOTAL. No → estado = PAGADO_PARCIAL. **12** **Proceso** Actualizar estado del crédito en tabla creditos. — **13** **Proceso** Commit de la transacción. — **14** **E/S** Mostrar nuevo saldo pendiente y confirmación del pago. — **15** **Inicio/Fin** FIN — Pago registrado. Estado del crédito actualizado. — |

**3.7  ****Sistema de Sincronización Offline**

| **DF-SYN-01  **— **Sincronización Offline → Online** |
| --- |
| **Módulo** | Sistema / Offline |
| **Actor** | Sistema (automático al detectar conexión) |
| **Trigger** | NetInfo detecta que el dispositivo recuperó conexión a internet. |
| **Descripción** | Flujo automático de sincronización de registros pendientes (ventas/compras) desde SQLite local hacia el backend. |
| **N°** **Símbolo** **Paso / Acción** **Decisión / Resultado** **1** **Inicio/Fin** INICIO — NetInfo detecta conexión restablecida. — **2** **Proceso** Sistema activa proceso de sincronización en segundo plano (background thread). — **3** **Proceso** Consultar tabla cola_sync en SQLite: SELECT * WHERE estado='pendiente' ORDER BY timestamp ASC. — **4** **Decisión** ¿Hay registros pendientes? Sí → procesar. No → finalizar sin cambios. **5** **Proceso** Tomar el primer registro pendiente de la cola. — **6** **Proceso** Enviar petición al endpoint correspondiente (POST /api/ventas, POST /api/compras, etc.) con el payload del registro. — **7** **Decisión** ¿El backend retorna éxito (HTTP 200/201)? Sí → marcar sincronizado. No → evaluar error. **8** **Proceso** [Éxito] UPDATE cola_sync SET estado='sincronizado' WHERE id = registro.id. — **9** **Decisión** [Error] ¿Es conflicto de datos (HTTP 409)? Sí → resolver por timestamp. No → marcar como error. **10** **Proceso** [Conflicto] Comparar timestamps: priorizar el registro más reciente. Actualizar en BD. — **11** **Proceso** [Error no recuperable] Marcar registro como estado='error' para revisión manual. — **12** **Decisión** ¿Quedan más registros pendientes en la cola? Sí → volver al paso 5. No → finalizar. **13** **Proceso** Actualizar UI: quitar indicador offline. Refrescar datos del dashboard. — **14** **E/S** Mostrar notificación: 'Datos sincronizados correctamente'. — **15** **Inicio/Fin** FIN — Cola de sincronización procesada. — |

Próximo documento:

**Diagrama de Clases  —  AgroSIG v1.0**

*AgroSIG  ·  Ingeniería de Sistemas  ·  Universidad de Córdoba  ·  2026*

