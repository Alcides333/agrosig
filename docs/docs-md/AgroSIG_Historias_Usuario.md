**AgroSIG**  |  Historias de Usuario  |  v1.0

**AgroSIG**

Sistema de Gestión e Inventario Agropecuario

**HISTORIAS DE USUARIO**

User Stories con Criterios de Aceptación  —  Versión 1.0

*Formato: Como [rol] quiero [acción] para [beneficio]*

| **Proyecto** | AgroSIG — Sistema de Gestión Agropecuaria |
| --- | --- |
| **Tipo de doc.** | Historias de Usuario con Criterios de Aceptación |
| **Total HU** | 20 historias de usuario |
| **Módulos** | Auth, Inventario, Ventas, Compras, Créditos, Dashboard, Reportes |
| **Versión** | 1.0 |
| **Fecha** | Junio 2026 |
| **Estado** | Borrador en revisión |
| **Autor** | Alcides Damián Mejía Muñóz |
| **Institución** | Universidad de Córdoba  —  Semillero Innovarium |

## **  ****Historial de Revisiones**

| **Versión** | **Fecha** | **Descripción** | **Autor** |
| --- | --- | --- | --- |
| 1.0 | Junio 2026 | Versión inicial — Historias de Usuario AgroSIG | A. Mejía |

# **1.  Introducción**

## **1.1  ****Propósito**

Este documento contiene las Historias de Usuario (HU) del sistema AgroSIG. Cada historia describe una funcionalidad desde la perspectiva del usuario final, siguiendo el formato estándar del desarrollo ágil: Como [rol], quiero [acción], para [beneficio]. Cada historia incluye criterios de aceptación verificables y notas técnicas de implementación.

## **1.2  ****Roles del sistema**

En la versión 1.0 de AgroSIG existe un único rol de usuario:

- Propietario del negocio (Don Carlos): usuario registrado que gestiona su propio negocio agropecuario. Tiene acceso completo a todos los módulos según su plan (Starter o Pro).

## **1.3  ****Convenciones**

- ID: formato HU-MODULO-NN (ej. HU-VEN-01 = Historia de Usuario de Ventas número 1).

- CA-NN: Criterio de Aceptación número NN dentro de la historia.

- Prioridad Alta: debe implementarse en el MVP (primeras versiones).

- Prioridad Media: importante, puede diferirse al siguiente sprint.

- Plan Starter: disponible en el plan gratuito.

- Plan Pro: requiere suscripción paga ($20.000 COP/mes).

- Sprint: sprint sugerido de implementación (referencial, sujeto a ajuste).

# **2.  Resumen de Historias de Usuario**

La siguiente tabla consolida las 20 historias de usuario identificadas para AgroSIG v1.0:

| **ID** | **Título** | **Módulo** | **Prioridad** | **Plan** | **Sprint** |
| --- | --- | --- | --- | --- | --- |
| **HU-AUTH-01** | Registrar cuenta de usuario | Autenticación | **Alta** | **Starter** | Sprint 1 |
| **HU-AUTH-02** | Iniciar sesión | Autenticación | **Alta** | **Starter** | Sprint 1 |
| **HU-AUTH-03** | Cerrar sesión | Autenticación | **Alta** | **Starter** | Sprint 1 |
| **HU-AUTH-04** | Mantener sesión activa (token expirado) | Autenticación | **Alta** | **Starter** | Sprint 1 |
| **HU-INV-01** | Registrar producto en inventario | Inventario | **Alta** | **Starter** | Sprint 1 |
| **HU-INV-02** | Consultar y buscar inventario | Inventario | **Alta** | **Starter** | Sprint 1 |
| **HU-INV-03** | Editar producto | Inventario | **Alta** | **Starter** | Sprint 1 |
| **HU-INV-04** | Alerta de stock mínimo | Inventario | **Alta** | **Pro** | Sprint 3 |
| **HU-VEN-01** | Registrar venta a contado | Ventas | **Alta** | **Starter** | Sprint 2 |
| **HU-VEN-02** | Registrar venta a crédito (fiado) | Ventas | **Alta** | **Pro** | Sprint 2 |
| **HU-VEN-03** | Consultar historial de ventas | Ventas | **Alta** | **Starter** | Sprint 2 |
| **HU-VEN-04** | Registrar venta sin conexión (offline) | Ventas | **Alta** | **Pro** | Sprint 4 |
| **HU-COM-01** | Registrar compra a proveedor | Compras | **Alta** | **Starter** | Sprint 2 |
| **HU-COM-02** | Gestionar proveedores | Compras | **Media** | **Starter** | Sprint 3 |
| **HU-CRE-01** | Ver cartera de créditos activos | Créditos | **Alta** | **Pro** | Sprint 2 |
| **HU-CRE-02** | Registrar pago de crédito | Créditos | **Alta** | **Pro** | Sprint 2 |
| **HU-CRE-03** | Alerta de crédito próximo a vencer | Créditos | **Alta** | **Pro** | Sprint 3 |
| **HU-DASH-01** | Ver resumen del negocio en el dashboard | Dashboard | **Alta** | **Starter** | Sprint 1 |
| **HU-REP-01** | Generar reporte de ventas en PDF | Reportes | **Alta** | **Pro** | Sprint 3 |
| **HU-REP-02** | Generar reporte de inventario | Reportes | **Alta** | **Pro** | Sprint 3 |

# **3.  Historias de Usuario por Módulo**

## **3.1  ****Módulo de Autenticación**

| **HU-AUTH-01  **— **Registrar cuenta de usuario** |
| --- |
| Módulo: Autenticación | **Prioridad: Alta** | **Plan: Starter** | Sprint: Sprint 1 |
| **Como **propietario de un micronegocio agropecuario **quiero **registrar una cuenta en AgroSIG con mi nombre, correo y contraseña **para **poder acceder al sistema y comenzar a gestionar mi negocio desde el celular |
| **Criterios de aceptación** |
| **CA-01  **El formulario solicita: nombre completo, correo electrónico y contraseña (mínimo 8 caracteres). |
| **CA-02  **Si el correo ya está registrado, el sistema muestra el mensaje: 'Este correo ya tiene una cuenta registrada'. |
| **CA-03  **Al registrarse exitosamente, el sistema muestra una confirmación y redirige al dashboard. |
| **CA-04  **La contraseña se almacena hasheada con BCrypt — nunca en texto plano. |
| **CA-05  **El campo correo valida formato correcto antes de enviar (ej. rechaza 'usuario@' sin dominio). |
| ***Nota técnica: ****POST /api/auth/registro. Validación con Bean Validation (@Email, @NotBlank, @Size). Respuesta: AuthRespuestaDto con token JWT.* |

| **HU-AUTH-02  **— **Iniciar sesión** |
| --- |
| Módulo: Autenticación | **Prioridad: Alta** | **Plan: Starter** | Sprint: Sprint 1 |
| **Como **usuario registrado en AgroSIG **quiero **iniciar sesión con mi correo y contraseña **para **acceder a mis datos y comenzar a registrar ventas, compras e inventario |
| **Criterios de aceptación** |
| **CA-01  **El sistema solicita correo y contraseña para autenticarse. |
| **CA-02  **Si las credenciales son correctas, el sistema emite un token JWT con expiración de 24 horas y redirige al dashboard. |
| **CA-03  **Si las credenciales son incorrectas, muestra: 'Correo o contraseña incorrectos' sin especificar cuál falla (seguridad). |
| **CA-04  **El token se guarda en expo-secure-store del dispositivo, nunca en AsyncStorage. |
| **CA-05  **Si el usuario ya tiene sesión activa y abre la app, va directo al dashboard sin pedir login. |
| ***Nota técnica: ****POST /api/auth/login. JwtProveedor genera token firmado. JwtFiltro valida en cada petición posterior.* |

| **HU-AUTH-03  **— **Cerrar sesión** |
| --- |
| Módulo: Autenticación | **Prioridad: Alta** | **Plan: Starter** | Sprint: Sprint 1 |
| **Como **usuario autenticado en AgroSIG **quiero **poder cerrar mi sesión desde la app **para **proteger mis datos si alguien más usa mi celular |
| **Criterios de aceptación** |
| **CA-01  **La opción de cerrar sesión está disponible en el menú de configuración o perfil. |
| **CA-02  **Al cerrar sesión, el token JWT se elimina de expo-secure-store del dispositivo. |
| **CA-03  **El sistema redirige inmediatamente a la pantalla de login. |
| **CA-04  **Al intentar navegar atrás después de cerrar sesión, el sistema redirige al login (no permite volver al dashboard). |
| ***Nota técnica: ****Operación solo del lado del cliente — eliminar token local. No hay endpoint de logout en v1.0 (JWT stateless).* |

| **HU-AUTH-04  **— **Mantener sesión activa (token expirado)** |
| --- |
| Módulo: Autenticación | **Prioridad: Alta** | **Plan: Starter** | Sprint: Sprint 1 |
| **Como **usuario que lleva tiempo sin usar la app **quiero **ser redirigido al login automáticamente cuando mi sesión expire **para **saber que debo volver a autenticarme sin perder mis datos |
| **Criterios de aceptación** |
| **CA-01  **Si el token JWT ha expirado (más de 24h), el interceptor de Axios detecta el HTTP 401 y redirige al login. |
| **CA-02  **El sistema muestra el mensaje: 'Tu sesión ha expirado. Inicia sesión de nuevo.' |
| **CA-03  **Las operaciones offline registradas antes de la expiración no se pierden — permanecen en SQLite local. |
| **CA-04  **Al iniciar sesión nuevamente, el proceso de sincronización offline se retoma automáticamente. |
| ***Nota técnica: ****Interceptor Axios en src/lib/axios.ts captura error 401 y dispara logout + redirección.* |

## **3.2  ****Módulo de Inventario**

| **HU-INV-01  **— **Registrar producto en inventario** |
| --- |
| Módulo: Inventario | **Prioridad: Alta** | **Plan: Starter** | Sprint: Sprint 1 |
| **Como **propietario del negocio **quiero **registrar un nuevo producto en mi inventario con nombre, precio de compra, precio de venta y stock inicial **para **tener un control digital de mis productos y saber cuánto tengo disponible en todo momento |
| **Criterios de aceptación** |
| **CA-01  **El formulario solicita: nombre, categoría (opcional), unidad de medida, precio de compra, precio de venta, stock inicial y stock mínimo. |
| **CA-02  **El campo precio de venta es obligatorio; el precio de compra puede ser 0 si se desconoce. |
| **CA-03  **El stock mínimo define el umbral de alerta — si se deja en 0, no se generan alertas para ese producto. |
| **CA-04  **Al guardar, el producto aparece inmediatamente en el listado de inventario. |
| **CA-05  **El sistema valida que el precio de venta sea mayor o igual al precio de compra (advertencia, no bloqueo). |
| **CA-06  **El nombre del producto no puede estar duplicado dentro del mismo usuario. |
| ***Nota técnica: ****POST /api/inventario/productos. ProductoServicioImpl valida stock y precios. MapStruct convierte Entidad↔DTO.* |

| **HU-INV-02  **— **Consultar y buscar inventario** |
| --- |
| Módulo: Inventario | **Prioridad: Alta** | **Plan: Starter** | Sprint: Sprint 1 |
| **Como **propietario del negocio **quiero **ver el listado completo de mis productos con su stock actual y poder buscarlos por nombre o categoría **para **saber rápidamente qué tengo disponible antes de atender a un cliente |
| **Criterios de aceptación** |
| **CA-01  **El listado muestra: nombre, categoría, stock actual, unidad de medida y estado (Normal / Stock bajo / Sin stock). |
| **CA-02  **El estado 'Stock bajo' se muestra cuando stock_actual <= stock_minimo. 'Sin stock' cuando stock_actual = 0. |
| **CA-03  **La búsqueda por nombre filtra en tiempo real mientras el usuario escribe (mínimo 2 caracteres). |
| **CA-04  **El filtro por categoría muestra solo los productos de esa categoría. |
| **CA-05  **Los productos sin stock aparecen al final del listado destacados visualmente. |
| **CA-06  **El listado funciona en modo offline usando los datos del último sincronizado. |
| ***Nota técnica: ****GET /api/inventario/productos?search=**&**categoria=. Endpoint paginado con Pageable de Spring.* |

| **HU-INV-03  **— **Editar producto** |
| --- |
| Módulo: Inventario | **Prioridad: Alta** | **Plan: Starter** | Sprint: Sprint 1 |
| **Como **propietario del negocio **quiero **poder editar los datos de un producto existente (precio, stock mínimo, categoría) **para **mantener la información actualizada cuando cambien los precios o las condiciones del negocio |
| **Criterios de aceptación** |
| **CA-01  **Al tocar un producto en el listado, se abre el formulario de edición con los datos actuales precargados. |
| **CA-02  **Se pueden editar todos los campos excepto el stock actual (este solo cambia mediante ventas y compras). |
| **CA-03  **Al guardar, los cambios se reflejan inmediatamente en el listado. |
| **CA-04  **El historial de ventas previas conserva los precios originales del momento de la venta (precio histórico). |
| ***Nota técnica: ****PUT /api/inventario/productos/{id}. El stock_actual NO se edita directamente — solo vía ventas/compras.* |

| **HU-INV-04  **— **Alerta de stock mínimo** |
| --- |
| Módulo: Inventario | **Prioridad: Alta** | **Plan: Pro** | Sprint: Sprint 3 |
| **Como **propietario del negocio **quiero **recibir una alerta cuando el stock de un producto llegue a su nivel mínimo **para **poder hacer el pedido al proveedor a tiempo y no quedarme sin mercancía |
| **Criterios de aceptación** |
| **CA-01  **Después de registrar una venta, el sistema verifica si algún producto vendido alcanzó o bajó del stock mínimo. |
| **CA-02  **Si hay productos en stock mínimo, aparece un indicador visual en el dashboard (ícono de alerta con número). |
| **CA-03  **En plan Pro, se envía adicionalmente una notificación push al dispositivo. |
| **CA-04  **La alerta muestra: nombre del producto, stock actual y stock mínimo definido. |
| **CA-05  **El usuario puede ver todas las alertas activas desde una pantalla de notificaciones. |
| ***Nota técnica: ****Verificación en VentaServicioImpl tras cada venta. Notificación push con Firebase FCM (plan Pro).* |

## **3.3  ****Módulo de Ventas**

| **HU-VEN-01  **— **Registrar venta a contado** |
| --- |
| Módulo: Ventas | **Prioridad: Alta** | **Plan: Starter** | Sprint: Sprint 2 |
| **Como **propietario del negocio **quiero **registrar una venta con uno o más productos y que el pago sea de contado **para **tener un registro de mis ingresos y que el inventario se actualice automáticamente |
| **Criterios de aceptación** |
| **CA-01  **Puedo agregar uno o más productos a la venta buscándolos por nombre. |
| **CA-02  **Por cada producto indico la cantidad — el sistema muestra el subtotal calculado automáticamente. |
| **CA-03  **El sistema muestra el total de la venta antes de confirmar. |
| **CA-04  **Al confirmar la venta, el stock de cada producto se descuenta automáticamente. |
| **CA-05  **Si la cantidad solicitada supera el stock disponible, el sistema muestra una advertencia antes de confirmar. |
| **CA-06  **La venta queda registrada con fecha y hora automática. |
| **CA-07  **El proceso completo toma menos de 60 segundos para una venta de 1-3 productos. |
| ***Nota técnica: ****POST /api/ventas con tipo_pago=CONTADO. VentaServicioImpl descuenta stock en transacción @Transactional.* |

| **HU-VEN-02  **— **Registrar venta a crédito (fiado)** |
| --- |
| Módulo: Ventas | **Prioridad: Alta** | **Plan: Pro** | Sprint: Sprint 2 |
| **Como **propietario del negocio **quiero **registrar una venta a crédito asociada a un cliente **para **que quede registrado el fiado automáticamente en la cartera sin tener que anotarlo aparte |
| **Criterios de aceptación** |
| **CA-01  **Al seleccionar 'A crédito' como tipo de pago, el sistema solicita seleccionar o crear un cliente. |
| **CA-02  **Se puede crear un cliente nuevo directamente desde el formulario de venta (nombre y teléfono). |
| **CA-03  **Al confirmar, el sistema crea la venta y genera automáticamente un registro en créditos con el total de la venta. |
| **CA-04  **El stock se descuenta igual que en una venta a contado. |
| **CA-05  **El nuevo crédito aparece inmediatamente en el módulo de créditos con estado PENDIENTE. |
| **CA-06  **El cliente puede ser buscado por nombre desde el formulario. |
| ***Nota técnica: ****Si tipo_pago=CREDITO, VentaServicioImpl llama a CreditoServicio.crearDesdeVenta() en la misma transacción.* |

| **HU-VEN-03  **— **Consultar historial de ventas** |
| --- |
| Módulo: Ventas | **Prioridad: Alta** | **Plan: Starter** | Sprint: Sprint 2 |
| **Como **propietario del negocio **quiero **ver el historial de mis ventas con filtros por fecha y tipo de pago **para **revisar cuánto vendí en el día, la semana o el mes y controlar mis ingresos |
| **Criterios de aceptación** |
| **CA-01  **El historial muestra: fecha, total, tipo de pago y estado de cada venta. |
| **CA-02  **Puedo filtrar por rango de fechas (hoy, esta semana, este mes o rango personalizado). |
| **CA-03  **Puedo filtrar por tipo de pago (contado, crédito o todos). |
| **CA-04  **Al tocar una venta puedo ver su detalle completo: productos, cantidades y precios. |
| **CA-05  **El historial muestra el total acumulado del período seleccionado. |
| ***Nota técnica: ****GET /api/ventas?desde=**&**hasta=**&**tipoPago=. Paginado con Spring Pageable.* |

| **HU-VEN-04  **— **Registrar venta sin conexión (offline)** |
| --- |
| Módulo: Ventas | **Prioridad: Alta** | **Plan: Pro** | Sprint: Sprint 4 |
| **Como **propietario del negocio en una zona rural sin señal **quiero **poder registrar ventas aunque no tenga conexión a internet **para **no perder ninguna venta por falta de señal y que todo quede guardado en el celular |
| **Criterios de aceptación** |
| **CA-01  **La app detecta automáticamente cuando no hay conexión y activa el modo offline (indicador visible). |
| **CA-02  **En modo offline puedo registrar ventas normalmente usando el inventario en caché local. |
| **CA-03  **Las ventas offline se guardan en SQLite local con estado 'pendiente de sincronizar'. |
| **CA-04  **Al recuperar la conexión, la app sincroniza automáticamente las ventas pendientes en segundo plano. |
| **CA-05  **Durante la sincronización la app sigue siendo usable — no se bloquea la interfaz. |
| **CA-06  **El usuario recibe una notificación cuando la sincronización se completa exitosamente. |
| ***Nota técnica: ****NetInfo detecta cambio de conectividad. Cola de sync en tabla cola_sync con SQLite. Sync en background.* |

## **3.4  ****Módulo de Compras**

| **HU-COM-01  **— **Registrar compra a proveedor** |
| --- |
| Módulo: Compras | **Prioridad: Alta** | **Plan: Starter** | Sprint: Sprint 2 |
| **Como **propietario del negocio **quiero **registrar una compra de productos a un proveedor **para **que el inventario se actualice automáticamente con las nuevas entradas de mercancía |
| **Criterios de aceptación** |
| **CA-01  **Puedo seleccionar el proveedor (opcional) o dejar el campo en blanco. |
| **CA-02  **Agrego uno o más productos con su cantidad y precio de compra. |
| **CA-03  **Al confirmar, el stock de cada producto se incrementa automáticamente con la cantidad comprada. |
| **CA-04  **El precio de compra registrado actualiza el precio_compra del producto para futuros cálculos de ganancia. |
| **CA-05  **La compra queda registrada con fecha y hora automática. |
| **CA-06  **Puedo ver el total de la compra antes de confirmar. |
| ***Nota técnica: ****POST /api/compras. CompraServicioImpl incrementa stock en @Transactional. Actualiza precio_compra del producto.* |

| **HU-COM-02  **— **Gestionar proveedores** |
| --- |
| Módulo: Compras | **Prioridad: Media** | **Plan: Starter** | Sprint: Sprint 3 |
| **Como **propietario del negocio **quiero **tener un directorio de mis proveedores con nombre, teléfono y productos que suministran **para **contactarlos rápidamente cuando necesite hacer un pedido |
| **Criterios de aceptación** |
| **CA-01  **Puedo crear un proveedor con: nombre, teléfono y descripción de productos que suministra. |
| **CA-02  **El directorio de proveedores muestra nombre, teléfono y fecha del último pedido. |
| **CA-03  **Puedo editar o desactivar un proveedor — los desactivados no aparecen en el selector de compras. |
| **CA-04  **Puedo crear un proveedor directamente desde el formulario de registro de compras. |
| ***Nota técnica: ****CRUD en /api/compras/proveedores. Soft delete con campo activo=false.* |

## **3.5  ****Módulo de Créditos**

| **HU-CRE-01  **— **Ver cartera de créditos activos** |
| --- |
| Módulo: Créditos | **Prioridad: Alta** | **Plan: Pro** | Sprint: Sprint 2 |
| **Como **propietario del negocio **quiero **ver la lista de todos los clientes que me deben dinero con el saldo pendiente de cada uno **para **saber exactamente cuánto me deben en total y quién tiene deuda más antigua |
| **Criterios de aceptación** |
| **CA-01  **El listado muestra: nombre del cliente, monto total del crédito, monto pagado, saldo pendiente y estado. |
| **CA-02  **Los créditos se ordenan por defecto por fecha de crédito (más antiguos primero). |
| **CA-03  **El sistema muestra el total de cartera pendiente consolidado arriba del listado. |
| **CA-04  **Los créditos VENCIDOS aparecen destacados con color rojo. |
| **CA-05  **Puedo filtrar por estado: todos, pendientes, vencidos, pagados. |
| ***Nota técnica: ****GET /api/creditos?estado=. Incluye suma total de cartera en el DTO de respuesta.* |

| **HU-CRE-02  **— **Registrar pago de crédito** |
| --- |
| Módulo: Créditos | **Prioridad: Alta** | **Plan: Pro** | Sprint: Sprint 2 |
| **Como **propietario del negocio **quiero **registrar cuando un cliente me abona o paga completamente su crédito **para **mantener actualizada la cartera y saber exactamente cuánto me queda por cobrar |
| **Criterios de aceptación** |
| **CA-01  **Al tocar un crédito, puedo registrar un pago indicando el monto abonado. |
| **CA-02  **El sistema calcula automáticamente el nuevo saldo pendiente. |
| **CA-03  **Si el pago cubre el total, el estado cambia automáticamente a PAGADO_TOTAL. |
| **CA-04  **Si el pago es parcial, el estado cambia a PAGADO_PARCIAL. |
| **CA-05  **El historial de pagos del crédito muestra cada abono con fecha y monto. |
| **CA-06  **No se puede registrar un pago mayor al saldo pendiente. |
| ***Nota técnica: ****POST /api/creditos/{id}/pagos. CreditoServicioImpl recalcula saldo y actualiza estado en @Transactional.* |

| **HU-CRE-03  **— **Alerta de crédito próximo a vencer** |
| --- |
| Módulo: Créditos | **Prioridad: Alta** | **Plan: Pro** | Sprint: Sprint 3 |
| **Como **propietario del negocio **quiero **recibir una alerta cuando un crédito esté a 3 días o menos de su fecha límite **para **poder hacer el cobro a tiempo y no olvidarme de ningún fiado |
| **Criterios de aceptación** |
| **CA-01  **El sistema verifica diariamente los créditos con fecha_limite definida. |
| **CA-02  **Si un crédito vence en 3 días o menos, se muestra alerta en el dashboard. |
| **CA-03  **En plan Pro, se envía notificación push con el nombre del cliente y el saldo pendiente. |
| **CA-04  **Los créditos vencidos (fecha_limite pasada, estado != PAGADO_TOTAL) se marcan automáticamente como VENCIDO. |
| **CA-05  **La alerta indica: cliente, saldo pendiente y fecha límite. |
| ***Nota técnica: ****Job @Scheduled diario en CreditoServicioImpl. Actualiza estado a VENCIDO y dispara FCM si plan=PRO.* |

## **3.6  ****Módulo de Dashboard**

| **HU-DASH-01  **— **Ver resumen del negocio en el dashboard** |
| --- |
| Módulo: Dashboard | **Prioridad: Alta** | **Plan: Starter** | Sprint: Sprint 1 |
| **Como **propietario del negocio **quiero **ver al abrir la app un resumen de cómo va mi negocio hoy **para **tomar decisiones rápidas sin tener que revisar cada módulo por separado |
| **Criterios de aceptación** |
| **CA-01  **El dashboard muestra: total de ventas del día, total de ventas del mes y ganancia estimada del mes. |
| **CA-02  **Muestra el número de productos con stock bajo o sin stock con acceso directo al inventario. |
| **CA-03  **Muestra accesos directos para: registrar venta, registrar compra y ver inventario. |
| **CA-04  **Muestra los últimos 5 movimientos (ventas o compras) con fecha y monto. |
| **CA-05  **En plan Pro, muestra el total de cartera pendiente y las alertas activas. |
| **CA-06  **El dashboard carga en menos de 2 segundos con conexión normal. |
| ***Nota técnica: ****GET /api/dashboard/resumen. Endpoint que agrega datos de ventas, inventario y créditos en una sola llamada.* |

## **3.7  ****Módulo de Reportes**

| **HU-REP-01  **— **Generar reporte de ventas en PDF** |
| --- |
| Módulo: Reportes | **Prioridad: Alta** | **Plan: Pro** | Sprint: Sprint 3 |
| **Como **propietario del negocio **quiero **generar un reporte PDF de mis ventas del período que yo elija **para **tener un documento que pueda guardar, imprimir o compartir con mi familia o contador |
| **Criterios de aceptación** |
| **CA-01  **Puedo seleccionar el período del reporte: día, semana, mes o rango personalizado. |
| **CA-02  **El reporte PDF incluye: total de ventas, número de transacciones, productos más vendidos y detalle por fecha. |
| **CA-03  **El PDF se genera en menos de 5 segundos para períodos de hasta 500 registros. |
| **CA-04  **Puedo compartir el PDF directamente por WhatsApp, correo u otras apps del celular. |
| **CA-05  **El reporte muestra el nombre del negocio y el período consultado en el encabezado. |
| ***Nota técnica: ****GET /api/reportes/ventas?desde=**&**hasta= retorna PDF binario. Backend usa iText o JasperReports.* |

| **HU-REP-02  **— **Generar reporte de inventario** |
| --- |
| Módulo: Reportes | **Prioridad: Alta** | **Plan: Pro** | Sprint: Sprint 3 |
| **Como **propietario del negocio **quiero **generar un reporte PDF de mi inventario actual con stock y valor total **para **saber cuánto vale mi mercancía en este momento y detectar productos sin movimiento |
| **Criterios de aceptación** |
| **CA-01  **El reporte incluye: listado de productos con stock actual, precio de compra, precio de venta y valor total (stock × precio compra). |
| **CA-02  **Muestra el valor total del inventario al final del reporte. |
| **CA-03  **Resalta los productos con stock bajo o sin stock. |
| **CA-04  **Puedo compartir el PDF por WhatsApp u otras apps. |
| ***Nota técnica: ****GET /api/reportes/inventario. Valorización = SUM(stock_actual × precio_compra) por producto.* |

Próximo documento:

**Casos de Uso  —  AgroSIG v1.0**

*AgroSIG  ·  Ingeniería de Sistemas  ·  Universidad de Córdoba  ·  2026*

