**AgroSIG**  |  Casos de Uso  |  v1.0

**AgroSIG**

Sistema de Gestión e Inventario Agropecuario

**ESPECIFICACIÓN DE CASOS DE USO**

Use Case Specification  —  Versión 1.0

*Flujos principales · Flujos alternativos · Reglas de negocio*

| **Proyecto** | AgroSIG — Sistema de Gestión Agropecuaria |
| --- | --- |
| **Tipo de doc.** | Especificación de Casos de Uso |
| **Total CU** | 12 casos de uso |
| **Módulos** | Auth, Inventario, Ventas, Compras, Créditos, Dashboard, Reportes |
| **Versión** | 1.0 |
| **Fecha** | Junio 2026 |
| **Estado** | Borrador en revisión |
| **Autor** | Alcides Damián Mejía Muñóz |
| **Institución** | Universidad de Córdoba  —  Semillero Innovarium |

**  ****Historial de Revisiones**

| **Versión** | **Fecha** | **Descripción** | **Autor** |
| --- | --- | --- | --- |
| 1.0 | Junio 2026 | Versión inicial — Casos de Uso AgroSIG | A. Mejía |

**1.  Introducción**

**1.1  ****Propósito**

Este documento especifica los Casos de Uso del sistema AgroSIG. Complementa las Historias de Usuario (HU) describiendo con mayor precisión los flujos de interacción entre los actores y el sistema: el flujo principal paso a paso, los flujos alternativos y de excepción, y las reglas de negocio aplicables en cada escenario.

**1.2  ****Actores del sistema**

| **Actor** | **Descripción** |
| --- | --- |
| **Propietario del negocio** | Usuario registrado y autenticado. Actor principal de todos los casos de uso funcionales. Interactúa con la app móvil. |
| **Sistema (automático)** | El propio backend ejecuta acciones programadas sin intervención del usuario (jobs @Scheduled, triggers transaccionales). |
| **Usuario no registrado** | Visitante que aún no tiene cuenta. Solo puede acceder a registro y login. |

**1.3  ****Convenciones**

- ID: formato CU-MODULO-NN (ej. CU-VEN-01 = Caso de Uso de Ventas número 1).

- FA-NN: Flujo Alternativo o de excepción número NN dentro del caso de uso.

- RN: Regla de Negocio aplicable al caso de uso.

- Los pasos del flujo principal están numerados secuencialmente.

- Los flujos alternativos referencian el paso del flujo principal donde ocurre la desviación.

**2.  Resumen de Casos de Uso**

El sistema AgroSIG tiene 12 casos de uso especificados en esta versión:

| **ID** | **Nombre del caso de uso** | **Módulo** | **Actor** | **Relación HU** |
| --- | --- | --- | --- | --- |
| **CU-AUTH-01** | Registrar cuenta de usuario | Autenticación | Usuario no registrado | HU-AUTH-01 |
| **CU-AUTH-02** | Iniciar sesión | Autenticación | Usuario registrado | HU-AUTH-02 |
| **CU-INV-01** | Registrar producto en inventario | Inventario | Propietario del negocio | HU-INV-01 |
| **CU-INV-02** | Actualizar stock por venta | Inventario | Sistema | HU-INV-01, HU-VEN-01 |
| **CU-VEN-01** | Registrar venta a contado | Ventas | Propietario del negocio | HU-VEN-01 |
| **CU-VEN-02** | Registrar venta a crédito | Ventas | Propietario del negocio | HU-VEN-02 |
| **CU-VEN-03** | Anular venta | Ventas | Propietario del negocio | HU-VEN-03 |
| **CU-COM-01** | Registrar compra a proveedor | Compras | Propietario del negocio | HU-COM-01 |
| **CU-CRE-01** | Registrar pago de crédito | Créditos | Propietario del negocio | HU-CRE-02 |
| **CU-CRE-02** | Marcar crédito como vencido (automático) | Créditos | Sistema | HU-CRE-03 |
| **CU-DASH-01** | Visualizar resumen del negocio | Dashboard | Propietario del negocio | HU-DASH-01 |
| **CU-REP-01** | Generar y compartir reporte PDF | Reportes | Propietario del negocio | HU-REP-01, HU-REP-02 |

**3.  Especificación Detallada**

**3.1  ****Módulo de Autenticación**

| **CU-AUTH-01  **— **Registrar cuenta de usuario** |
| --- |
| **Actor principal** | Usuario no registrado |
| **Módulo** | Autenticación |
| **Precondición** | El usuario no tiene cuenta en AgroSIG. Tiene acceso a la pantalla de registro. |
| **Postcondición** | Se crea una cuenta de usuario en la base de datos. El usuario es redirigido al dashboard con sesión activa. |
| **Relaciones HU** | HU-AUTH-01 |
| **Flujo principal** | **1. **El usuario abre AgroSIG por primera vez y selecciona 'Crear cuenta'. **2. **El sistema muestra el formulario de registro con campos: nombre, correo y contraseña. **3. **El usuario completa todos los campos y toca 'Registrarse'. **4. **El sistema valida el formato del correo y que la contraseña tenga al menos 8 caracteres. **5. **El sistema verifica que el correo no esté registrado previamente. **6. **El sistema hashea la contraseña con BCrypt y crea el registro en la tabla usuarios. **7. **El sistema emite un token JWT y lo guarda en expo-secure-store. **8. **El sistema redirige al usuario al dashboard con sesión activa. |
| **Flujos alternativos / excepciones** | **FA-01: Correo ya registrado** **  1. **En el paso 5, el sistema detecta que el correo ya existe. **  2. **Muestra el mensaje: 'Este correo ya tiene una cuenta registrada'. **  3. **El formulario permanece visible para que el usuario corrija el correo. **FA-02: Datos inválidos** **  1. **En el paso 4, algún campo no cumple la validación (correo sin dominio, contraseña corta). **  2. **El sistema resalta el campo con error y muestra un mensaje descriptivo. **  3. **El sistema no envía la petición al backend hasta que todos los campos sean válidos. |
| **Reglas de negocio** | **RN  **La contraseña debe tener mínimo 8 caracteres. **RN  **El correo electrónico debe tener formato válido (usuario@dominio.ext). **RN  **La contraseña nunca se almacena en texto plano — siempre BCrypt strength 10. **RN  **El plan asignado por defecto es STARTER. |

| **CU-AUTH-02  **— **Iniciar sesión** |
| --- |
| **Actor principal** | Usuario registrado |
| **Módulo** | Autenticación |
| **Precondición** | El usuario tiene cuenta activa en AgroSIG. Está en la pantalla de login. |
| **Postcondición** | El usuario accede al dashboard con token JWT válido almacenado en el dispositivo. |
| **Relaciones HU** | HU-AUTH-02 |
| **Flujo principal** | **1. **El usuario ingresa su correo y contraseña en la pantalla de login. **2. **El usuario toca 'Iniciar sesión'. **3. **El sistema envía las credenciales al endpoint POST /api/auth/login. **4. **El backend valida el correo en la base de datos y compara la contraseña con el hash BCrypt. **5. **El backend emite un token JWT firmado con expiración de 24 horas. **6. **La app guarda el token en expo-secure-store del dispositivo. **7. **La app redirige al dashboard. |
| **Flujos alternativos / excepciones** | **FA-01: Credenciales incorrectas** **  1. **En el paso 4, el correo no existe o la contraseña no coincide. **  2. **El backend retorna HTTP 401. **  3. **El sistema muestra: 'Correo o contraseña incorrectos' sin especificar cuál falla. **  4. **El formulario permanece visible para reintento. **FA-02: Token existente válido** **  1. **Al abrir la app, si existe token válido en expo-secure-store. **  2. **El sistema salta el login y redirige directamente al dashboard. |
| **Reglas de negocio** | **RN  **El mensaje de error no debe indicar si el correo o la contraseña es lo incorrecto (evitar enumeración de usuarios). **RN  **El token JWT tiene expiración fija de 24 horas. **RN  **Máximo 5 intentos fallidos consecutivos bloquea el login temporalmente (v1.1). |

**3.2  ****Módulo de Inventario**

| **CU-INV-01  **— **Registrar producto en inventario** |
| --- |
| **Actor principal** | Propietario del negocio (autenticado) |
| **Módulo** | Inventario |
| **Precondición** | El usuario tiene sesión activa. Está en la pantalla de inventario. |
| **Postcondición** | El producto queda registrado en la base de datos asociado al usuario. El stock inicial queda establecido. |
| **Relaciones HU** | HU-INV-01 |
| **Flujo principal** | **1. **El usuario toca el botón '+' en la pantalla de inventario. **2. **El sistema muestra el formulario de registro de producto. **3. **El usuario ingresa: nombre, categoría (opcional), unidad de medida, precio de compra, precio de venta, stock inicial y stock mínimo. **4. **El usuario toca 'Guardar'. **5. **El sistema valida los campos obligatorios y los tipos de datos. **6. **El sistema verifica que no exista otro producto con el mismo nombre para ese usuario. **7. **El sistema crea el registro en la tabla productos con usuario_id del token JWT. **8. **El sistema actualiza el listado de inventario y muestra el nuevo producto. |
| **Flujos alternativos / excepciones** | **FA-01: Nombre duplicado** **  1. **En el paso 6, ya existe un producto con ese nombre para el usuario. **  2. **El sistema muestra: 'Ya tienes un producto con ese nombre'. **  3. **El formulario permanece abierto para corrección. **FA-02: Precio de venta menor al de compra** **  1. **El sistema detecta que precio_venta < precio_compra. **  2. **Muestra advertencia: 'El precio de venta es menor al de compra. ¿Desea continuar?'. **  3. **Si el usuario confirma, se guarda de todas formas (advertencia, no bloqueo). |
| **Reglas de negocio** | **RN  **El stock mínimo en 0 deshabilita las alertas para ese producto. **RN  **El precio de compra puede ser 0 si se desconoce el costo. **RN  **El usuario solo puede ver y editar sus propios productos (aislamiento multi-tenant). |

| **CU-INV-02  **— **Actualizar stock por venta** |
| --- |
| **Actor principal** | Sistema (automático al confirmar venta) |
| **Módulo** | Inventario |
| **Precondición** | Existe una venta confirmada con ítems asociados a productos del inventario. |
| **Postcondición** | El stock_actual de cada producto vendido se reduce en la cantidad vendida. Si alguno alcanza el stock mínimo, se genera alerta. |
| **Relaciones HU** | HU-INV-01, HU-VEN-01 |
| **Flujo principal** | **1. **El sistema recibe la confirmación de una venta (llamada interna desde VentaServicioImpl). **2. **Para cada ítem de la venta, el sistema recupera el producto correspondiente. **3. **El sistema verifica que stock_actual >= cantidad vendida. **4. **El sistema ejecuta: stock_actual = stock_actual - cantidad para cada producto. **5. **El sistema guarda los precios históricos en items_venta (precio_unitario_venta y precio_unitario_costo). **6. **El sistema verifica si algún producto alcanzó o bajó del stock_minimo. **7. **Si hay productos en stock mínimo, el sistema registra la alerta y (plan Pro) envía notificación push. |
| **Flujos alternativos / excepciones** | **FA-01: Stock insuficiente** **  1. **En el paso 3, stock_actual < cantidad solicitada para algún producto. **  2. **El sistema lanza NegocioException: 'Stock insuficiente para [nombre producto]'. **  3. **La venta no se confirma. Se hace rollback de toda la transacción. **  4. **El usuario ve el mensaje de error con el producto afectado. |
| **Reglas de negocio** | **RN  **Toda la operación ocurre dentro de una transacción @Transactional — si falla un producto, se revierten todos. **RN  **El precio histórico se copia al momento de la venta para preservar el margen aunque cambie el precio del producto. |

**3.3  ****Módulo de Ventas**

| **CU-VEN-01  **— **Registrar venta a contado** |
| --- |
| **Actor principal** | Propietario del negocio (autenticado) |
| **Módulo** | Ventas |
| **Precondición** | El usuario tiene sesión activa. Tiene al menos un producto con stock > 0 en su inventario. |
| **Postcondición** | La venta queda registrada. El stock de los productos vendidos se descuenta automáticamente. |
| **Relaciones HU** | HU-VEN-01 |
| **Flujo principal** | **1. **El usuario toca 'Registrar venta' desde el dashboard o el módulo de ventas. **2. **El sistema muestra el formulario de venta vacío. **3. **El usuario busca y selecciona el primer producto por nombre. **4. **El usuario indica la cantidad del producto seleccionado. **5. **El sistema calcula y muestra el subtotal (cantidad × precio_venta). **6. **El usuario puede agregar más productos repitiendo los pasos 3-5. **7. **El usuario selecciona tipo de pago: 'Contado'. **8. **El sistema muestra el total de la venta. **9. **El usuario confirma la venta tocando 'Confirmar'. **10. **El sistema crea el registro en ventas e items_venta, descuenta el stock y retorna confirmación. **11. **La app muestra mensaje de éxito y regresa al dashboard. |
| **Flujos alternativos / excepciones** | **FA-01: Stock insuficiente** **  1. **Al confirmar, algún producto no tiene stock suficiente. **  2. **El sistema muestra: 'No tienes suficiente stock de [producto]'. **  3. **La venta no se registra. **FA-02: Sin conexión (offline)** **  1. **El dispositivo no tiene conexión al momento de confirmar. **  2. **La app guarda la venta en SQLite local con estado 'pendiente'. **  3. **Muestra confirmación local al usuario. **  4. **Al recuperar conexión, sincroniza automáticamente (solo plan Pro). |
| **Reglas de negocio** | **RN  **El total = SUM(cantidad × precio_venta) de todos los ítems. **RN  **Se debe registrar al menos un ítem para poder confirmar la venta. **RN  **La fecha y hora se asignan automáticamente en el servidor al confirmar. |

| **CU-VEN-02  **— **Registrar venta a crédito** |
| --- |
| **Actor principal** | Propietario del negocio (autenticado, plan Pro) |
| **Módulo** | Ventas |
| **Precondición** | El usuario tiene plan Pro activo y sesión iniciada. Tiene productos con stock disponible. |
| **Postcondición** | La venta queda registrada con tipo_pago=CREDITO. Se crea automáticamente un registro en créditos con estado PENDIENTE. |
| **Relaciones HU** | HU-VEN-02 |
| **Flujo principal** | **1. **El usuario sigue el flujo de registrar venta (pasos 1-7 de CU-VEN-01). **2. **En el paso 7, el usuario selecciona tipo de pago: 'A crédito'. **3. **El sistema solicita seleccionar o crear un cliente. **4. **El usuario busca el cliente por nombre o toca 'Nuevo cliente'. **5. **Si es nuevo cliente, ingresa nombre y teléfono y confirma. **6. **El sistema muestra el cliente seleccionado y el total del crédito a generar. **7. **El usuario confirma la venta. **8. **El sistema crea la venta, los ítems, descuenta el stock y crea automáticamente un crédito con monto_total = total de la venta. **9. **La app muestra confirmación: 'Venta registrada. Crédito creado para [cliente]'. |
| **Flujos alternativos / excepciones** | **FA-01: Cliente sin seleccionar** **  1. **El usuario intenta confirmar sin seleccionar cliente. **  2. **El sistema muestra: 'Debes seleccionar un cliente para registrar un fiado'. **  3. **No permite continuar hasta que se seleccione un cliente. |
| **Reglas de negocio** | **RN  **El crédito generado tiene monto_total igual al total de la venta. **RN  **El monto_pagado inicial es 0.00 y el estado es PENDIENTE. **RN  **Toda la operación (venta + crédito) ocurre en una única transacción @Transactional. |

| **CU-VEN-03  **— **Anular venta** |
| --- |
| **Actor principal** | Propietario del negocio (autenticado) |
| **Módulo** | Ventas |
| **Precondición** | Existe una venta con estado ACTIVA registrada por el usuario. |
| **Postcondición** | La venta queda con estado ANULADA. El stock de los productos se revierte (aumenta). |
| **Relaciones HU** | HU-VEN-03 |
| **Flujo principal** | **1. **El usuario accede al historial de ventas y selecciona la venta a anular. **2. **El sistema muestra el detalle de la venta. **3. **El usuario toca 'Anular venta'. **4. **El sistema solicita confirmación: '¿Seguro que deseas anular esta venta? El stock será revertido.' **5. **El usuario confirma la anulación. **6. **El sistema cambia el estado de la venta a ANULADA. **7. **El sistema recorre los ítems de la venta y suma la cantidad al stock_actual de cada producto. **8. **Si la venta tenía un crédito asociado, el crédito pasa a estado ANULADO. **9. **El sistema muestra confirmación de anulación. |
| **Flujos alternativos / excepciones** | **FA-01: Venta ya anulada** **  1. **La venta seleccionada ya tiene estado ANULADA. **  2. **El sistema muestra: 'Esta venta ya fue anulada anteriormente'. **  3. **No se permite anular dos veces. |
| **Reglas de negocio** | **RN  **Solo se pueden anular ventas propias del usuario autenticado. **RN  **La anulación revierte el stock completo de todos los ítems en @Transactional. **RN  **Los créditos con pagos parciales registrados no se pueden anular automáticamente — requiere gestión manual. |

**3.4  ****Módulo de Compras**

| **CU-COM-01  **— **Registrar compra a proveedor** |
| --- |
| **Actor principal** | Propietario del negocio (autenticado) |
| **Módulo** | Compras |
| **Precondición** | El usuario tiene sesión activa. Tiene al menos un producto registrado en inventario. |
| **Postcondición** | La compra queda registrada. El stock de los productos comprados aumenta automáticamente. |
| **Relaciones HU** | HU-COM-01 |
| **Flujo principal** | **1. **El usuario toca 'Registrar compra' desde el dashboard o el módulo de compras. **2. **El sistema muestra el formulario de compra. **3. **El usuario selecciona el proveedor (opcional) o lo deja en blanco. **4. **El usuario busca y selecciona el primer producto a registrar. **5. **El usuario indica la cantidad y el precio de compra por unidad. **6. **El sistema calcula y muestra el subtotal. **7. **El usuario puede agregar más productos repitiendo los pasos 4-6. **8. **El usuario toca 'Confirmar compra'. **9. **El sistema crea los registros en compras e items_compra. **10. **El sistema incrementa el stock_actual de cada producto con la cantidad comprada. **11. **El sistema actualiza el precio_compra del producto con el nuevo valor registrado. **12. **La app muestra mensaje de éxito. |
| **Flujos alternativos / excepciones** | **FA-01: Sin conexión** **  1. **El dispositivo no tiene conexión. **  2. **La compra se guarda en SQLite local (plan Pro). **  3. **Se sincroniza al recuperar conexión. |
| **Reglas de negocio** | **RN  **El proveedor es opcional — una compra puede registrarse sin proveedor. **RN  **El precio_compra del producto se actualiza al valor más reciente para futuros cálculos de ganancia. **RN  **Toda la operación ocurre en @Transactional. |

**3.5  ****Módulo de Créditos**

| **CU-CRE-01  **— **Registrar pago de crédito** |
| --- |
| **Actor principal** | Propietario del negocio (autenticado, plan Pro) |
| **Módulo** | Créditos |
| **Precondición** | Existe un crédito con estado PENDIENTE o PAGADO_PARCIAL para un cliente del usuario. |
| **Postcondición** | El pago queda registrado en pagos_credito. El saldo_pendiente del crédito se actualiza. El estado del crédito cambia según corresponda. |
| **Relaciones HU** | HU-CRE-02 |
| **Flujo principal** | **1. **El usuario accede al módulo de créditos y selecciona el crédito del cliente. **2. **El sistema muestra el detalle: monto total, pagado hasta ahora y saldo pendiente. **3. **El usuario toca 'Registrar pago'. **4. **El usuario ingresa el monto del pago. **5. **El sistema verifica que el monto no supere el saldo_pendiente. **6. **El sistema crea el registro en pagos_credito. **7. **El sistema recalcula: monto_pagado = monto_pagado + pago. saldo_pendiente = monto_total - monto_pagado. **8. **Si saldo_pendiente = 0, el estado cambia a PAGADO_TOTAL. **9. **Si saldo_pendiente > 0, el estado cambia a PAGADO_PARCIAL. **10. **La app muestra el nuevo saldo pendiente y confirma el registro del pago. |
| **Flujos alternativos / excepciones** | **FA-01: Monto mayor al saldo** **  1. **En el paso 5, el monto ingresado supera el saldo pendiente. **  2. **El sistema muestra: 'El pago no puede superar el saldo pendiente de $X'. **  3. **No se registra el pago hasta que se corrija el monto. |
| **Reglas de negocio** | **RN  **Un pago no puede ser negativo ni mayor al saldo pendiente. **RN  **El recalculo de saldo y estado ocurre en @Transactional. **RN  **El historial de pagos es inmutable — no se puede editar ni eliminar un pago registrado. |

| **CU-CRE-02  **— **Marcar crédito como vencido (automático)** |
| --- |
| **Actor principal** | Sistema (job programado diario) |
| **Módulo** | Créditos |
| **Precondición** | Existen créditos con fecha_limite definida cuya fecha ya pasó y el estado no es PAGADO_TOTAL. |
| **Postcondición** | Los créditos vencidos cambian a estado VENCIDO. Se envían notificaciones push (plan Pro). |
| **Relaciones HU** | HU-CRE-03 |
| **Flujo principal** | **1. **El job @Scheduled se ejecuta diariamente a las 7:00 AM (hora Colombia). **2. **El sistema consulta todos los créditos donde: fecha_limite < fecha_actual AND estado IN (PENDIENTE, PAGADO_PARCIAL). **3. **Para cada crédito encontrado, el sistema actualiza el estado a VENCIDO. **4. **El sistema registra la alerta en el sistema de notificaciones. **5. **Para usuarios con plan Pro, el sistema envía notificación push con: nombre del cliente, saldo pendiente y días vencido. **6. **El proceso termina y registra el resultado en el log del sistema. |
| **Flujos alternativos / excepciones** | **FA-01: Sin créditos vencidos** **  1. **La consulta no retorna ningún crédito. **  2. **El job termina sin realizar cambios. |
| **Reglas de negocio** | **RN  **Solo los créditos con fecha_limite definida pueden vencerse automáticamente. **RN  **Un crédito con estado PAGADO_TOTAL no se marca como VENCIDO aunque haya pasado la fecha límite. **RN  **El job debe ser idempotente — ejecutarlo múltiples veces no produce efectos secundarios. |

**3.6  ****Módulo de Dashboard**

| **CU-DASH-01  **— **Visualizar resumen del negocio** |
| --- |
| **Actor principal** | Propietario del negocio (autenticado) |
| **Módulo** | Dashboard |
| **Precondición** | El usuario tiene sesión activa. Hay datos registrados (ventas, productos, créditos). |
| **Postcondición** | El dashboard muestra las métricas actualizadas del negocio en tiempo real. |
| **Relaciones HU** | HU-DASH-01 |
| **Flujo principal** | **1. **El usuario inicia sesión o navega al dashboard. **2. **La app envía petición GET /api/dashboard/resumen con el token JWT. **3. **El backend calcula: ventas del día, ventas del mes, ganancia estimada, productos con stock bajo, cartera pendiente (plan Pro) y últimos 5 movimientos. **4. **El backend retorna el DTO de resumen en una sola respuesta. **5. **La app renderiza las métricas en las tarjetas del dashboard. **6. **Si hay alertas activas (stock bajo, créditos vencidos), se muestra el indicador visual con el conteo. **7. **El usuario puede tocar cualquier métrica para navegar al módulo correspondiente. |
| **Flujos alternativos / excepciones** | **FA-01: Sin datos aún** **  1. **El usuario es nuevo y no tiene ventas ni productos. **  2. **El dashboard muestra los valores en cero con un mensaje de bienvenida. **  3. **Se muestran los accesos directos para comenzar: 'Agrega tu primer producto'. **FA-02: Sin conexión** **  1. **No hay conexión a internet. **  2. **El dashboard muestra los datos del último caché local disponible. **  3. **Se muestra el indicador de modo offline. |
| **Reglas de negocio** | **RN  **La ganancia estimada = SUM((precio_unitario_venta - precio_unitario_costo) × cantidad) de ventas del mes. **RN  **El endpoint /api/dashboard/resumen agrega todos los datos en una sola consulta para minimizar latencia. **RN  **Los datos del dashboard se actualizan cada vez que el usuario navega a él (no hay polling automático en v1.0). |

**3.7  ****Módulo de Reportes**

| **CU-REP-01  **— **Generar y compartir reporte PDF** |
| --- |
| **Actor principal** | Propietario del negocio (autenticado, plan Pro) |
| **Módulo** | Reportes |
| **Precondición** | El usuario tiene plan Pro activo. Tiene datos registrados en el período seleccionado. |
| **Postcondición** | Se genera un archivo PDF con el reporte solicitado. El usuario puede descargarlo o compartirlo. |
| **Relaciones HU** | HU-REP-01, HU-REP-02 |
| **Flujo principal** | **1. **El usuario accede al módulo de reportes. **2. **El sistema muestra las opciones: Reporte de ventas, Reporte de inventario, Reporte de créditos, Reporte de ganancias. **3. **El usuario selecciona el tipo de reporte. **4. **El usuario selecciona el período (para reportes de ventas y ganancias): hoy, esta semana, este mes o rango personalizado. **5. **El usuario toca 'Generar reporte'. **6. **La app envía la petición al backend con los parámetros seleccionados. **7. **El backend consulta los datos, genera el PDF y lo retorna como respuesta binaria. **8. **La app descarga el PDF y lo abre en el visor del dispositivo. **9. **El usuario puede compartirlo tocando el botón de compartir (WhatsApp, correo, etc.). |
| **Flujos alternativos / excepciones** | **FA-01: Sin datos en el período** **  1. **El backend no encuentra datos para el período seleccionado. **  2. **Retorna HTTP 204 o un PDF con mensaje: 'Sin registros para el período seleccionado'. **FA-02: Generación tardía** **  1. **El PDF tarda más de 5 segundos en generarse (dataset muy grande). **  2. **La app muestra un indicador de carga. **  3. **Si supera 30 segundos, muestra error y sugiere reducir el período. |
| **Reglas de negocio** | **RN  **El PDF incluye: encabezado con nombre del negocio, período y fecha de generación. **RN  **Solo usuarios con plan Pro pueden acceder al módulo de reportes. **RN  **El backend no almacena los PDFs generados — se generan bajo demanda en cada solicitud (v1.0). |

Próximo documento:

**Diagramas de Flujo  —  AgroSIG v1.0**

*AgroSIG  ·  Ingeniería de Sistemas  ·  Universidad de Córdoba  ·  2026*

