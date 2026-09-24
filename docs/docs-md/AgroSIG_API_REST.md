**AgroSIG**  |  Especificación de API REST  |  v1.0

**AgroSIG**

Sistema de Gestión e Inventario Agropecuario

**ESPECIFICACIÓN DE API REST**

Contrato de Integración Backend ↔ Frontend  —  Versión 1.0

*Spring Boot 3.3  ·  REST  ·  JWT  ·  JSON*

| **Proyecto** | AgroSIG — Sistema de Gestión Agropecuaria |
| --- | --- |
| **Tipo de doc.** | Especificación de API REST — Contrato Backend/Frontend |
| **Total endpoints** | 21 endpoints especificados |
| **Base URL** | https://api.agrosig.app  (producción)  │  http://localhost:8080  (desarrollo) |
| **Autenticación** | JWT Bearer Token — Authorization: Bearer {token} |
| **Formato** | JSON  (application/json)  en todas las peticiones y respuestas |
| **Versión** | 1.0 |
| **Fecha** | Junio 2026 |
| **Estado** | Borrador en revisión |
| **Autor** | Alcides Damián Mejía Muñóz |
| **Institución** | Universidad de Córdoba  —  Semillero Innovarium |

## **  ****Historial de Revisiones**

| **Versión** | **Fecha** | **Descripción** | **Autor** |
| --- | --- | --- | --- |
| 1.0 | Junio 2026 | Versión inicial — Especificación de API REST AgroSIG | A. Mejía |

# **1.  Introducción**

## **1.1  ****Propósito**

Este documento especifica la API REST del backend de AgroSIG. Define el contrato de integración entre el servidor Spring Boot y la aplicación móvil React Native: cada endpoint con su método HTTP, URL, parámetros, cuerpo de petición, posibles respuestas con códigos de estado y ejemplos JSON reales.

Es el documento de referencia para el desarrollo del backend (qué construir) y del frontend (cómo consumirlo). También es la base para configurar Postman y las pruebas de integración.

## **1.2  ****Convenciones generales**

- Base URL desarrollo: http://localhost:8080

- Base URL producción: https://api.agrosig.app

- Todas las peticiones y respuestas usan Content-Type: application/json.

- Autenticación: header Authorization: Bearer {token} en todos los endpoints protegidos.

- Todas las respuestas siguen la estructura ApiRespuesta<T>: { success, mensaje, data }.

- Las fechas siguen el formato ISO 8601: 2026-06-27T20:30:00.

- Los valores monetarios son BigDecimal con 2 decimales: 95000.00.

- La paginación usa los parámetros page (desde 0) y size (default 20).

## **1.3  ****Códigos de respuesta HTTP**

| **Código** | **Nombre** | **Cuándo se usa** |
| --- | --- | --- |
| **200** | **OK** | Consulta exitosa (GET, PUT, PATCH). |
| **201** | **Created** | Recurso creado exitosamente (POST). |
| **204** | **No Content** | Operación exitosa sin cuerpo de respuesta (DELETE). |
| **400** | **Bad Request** | Datos de entrada inválidos, campos faltantes o formato incorrecto. |
| **401** | **Unauthorized** | Token JWT ausente, inválido o expirado. |
| **403** | **Forbidden** | Token válido pero sin permiso (plan insuficiente o recurso de otro usuario). |
| **404** | **Not Found** | El recurso solicitado no existe. |
| **409** | **Conflict** | Conflicto de datos: duplicado, stock insuficiente o estado inválido. |
| **500** | **Internal Server Error** | Error inesperado del servidor. |

# **2.  Resumen de Endpoints**

AgroSIG v1.0 expone 21 endpoints REST organizados en 7 módulos:

| **ID** | **Método** | **Endpoint** | **Módulo** | **Auth** | **Plan** |
| --- | --- | --- | --- | --- | --- |
| **EP-AUTH-01** | **POST** | /api/auth/registro | auth | JWT | **Starter** |
| **EP-AUTH-02** | **POST** | /api/auth/login | auth | JWT | **Starter** |
| **EP-INV-01** | **POST** | /api/inventario/productos | inventario | JWT | **Starter** |
| **EP-INV-02** | **GET** | /api/inventario/productos | inventario | JWT | **Starter** |
| **EP-INV-03** | **PUT** | /api/inventario/productos/{id} | inventario | JWT | **Starter** |
| **EP-INV-04** | **DELETE** | /api/inventario/productos/{id} | inventario | JWT | **Starter** |
| **EP-INV-05** | **GET** | /api/inventario/productos/stock-bajo | inventario | JWT | **Starter** |
| **EP-VEN-01** | **POST** | /api/ventas | ventas | JWT | **Starter** |
| **EP-VEN-02** | **GET** | /api/ventas | ventas | JWT | **Starter** |
| **EP-VEN-03** | **GET** | /api/ventas/{id} | ventas | JWT | **Starter** |
| **EP-VEN-04** | **PATCH** | /api/ventas/{id}/anular | ventas | JWT | **Starter** |
| **EP-COM-01** | **POST** | /api/compras | compras | JWT | **Starter** |
| **EP-COM-02** | **GET** | /api/compras | compras | JWT | **Starter** |
| **EP-COM-03** | **GET** | /api/compras/proveedores | compras | JWT | **Starter** |
| **EP-CRE-01** | **GET** | /api/creditos | creditos | JWT | **Pro** |
| **EP-CRE-02** | **POST** | /api/creditos/{id}/pagos | creditos | JWT | **Pro** |
| **EP-CRE-03** | **GET** | /api/creditos/{id}/pagos | creditos | JWT | **Pro** |
| **EP-CRE-04** | **GET** | /api/creditos/clientes | creditos | JWT | **Pro** |
| **EP-DASH-01** | **GET** | /api/dashboard/resumen | dashboard | JWT | **Starter** |
| **EP-REP-01** | **GET** | /api/reportes/ventas | reportes | JWT | **Pro** |
| **EP-REP-02** | **GET** | /api/reportes/inventario | reportes | JWT | **Pro** |

# **3.  Especificación Detallada de Endpoints**

## **3.1  ****Módulo de Autenticación  —  /api/auth**

| **EP-AUTH-01  **— **Registrar usuario** |
| --- |
| **POST** | **/api/auth/registro** |
| **Descripción** | Crea una nueva cuenta de usuario. Hashea la contraseña con BCrypt y retorna un token JWT listo para usar. |
| **Autenticación** | Ninguna — endpoint público |
| **Plan requerido** | Starter |
| **Body (JSON)** | {   "nombre": "Carlos Martínez",   "correo": "carlos@negocio.com",   "contrasena": "miClave123" } |
| **Respuestas** | **201 **— Cuenta creada. Retorna token JWT y datos del usuario. **400 **— Datos inválidos: correo sin formato, contraseña corta, campos vacíos. **409 **— El correo ya está registrado en el sistema. |
| **Ejemplo respuesta** | {   "success": true,   "mensaje": "Cuenta creada exitosamente",   "data": {     "token": "eyJhbGciOiJIUzI1NiJ9...",     "tipo": "Bearer",     "correo": "carlos@negocio.com",     "nombre": "Carlos Martínez",     "plan": "STARTER"   } } |
| ***💡 Nota técnica: ****La contraseña nunca se retorna en la respuesta. Token con expiración de 24h.* |

| **EP-AUTH-02  **— **Iniciar sesión** |
| --- |
| **POST** | **/api/auth/login** |
| **Descripción** | Autentica al usuario con correo y contraseña. Retorna un token JWT válido por 24 horas. |
| **Autenticación** | Ninguna — endpoint público |
| **Plan requerido** | Starter |
| **Body (JSON)** | {   "correo": "carlos@negocio.com",   "contrasena": "miClave123" } |
| **Respuestas** | **200 **— Login exitoso. Retorna token JWT y datos básicos del usuario. **401 **— Credenciales incorrectas (correo o contraseña inválidos). **400 **— Campos vacíos o formato de correo inválido. |
| **Ejemplo respuesta** | {   "success": true,   "mensaje": "Sesión iniciada",   "data": {     "token": "eyJhbGciOiJIUzI1NiJ9...",     "tipo": "Bearer",     "correo": "carlos@negocio.com",     "nombre": "Carlos Martínez",     "plan": "STARTER"   } } |
| ***💡 Nota técnica: ****El mensaje de error no especifica si falló el correo o la contraseña (seguridad contra enumeración).* |

## **3.2  ****Módulo de Inventario  —  /api/inventario**

| **EP-INV-01  **— **Crear producto** |
| --- |
| **POST** | **/api/inventario/productos** |
| **Descripción** | Registra un nuevo producto en el inventario del usuario autenticado. |
| **Autenticación** | Bearer token JWT requerido |
| **Plan requerido** | Starter |
| **Body (JSON)** | {   "nombre": "Concentrado Purina Pollo",   "categoriaId": 1,   "unidadMedida": "bulto",   "precioCompra": 85000.00,   "precioVenta": 95000.00,   "stockInicial": 20,   "stockMinimo": 5 } |
| **Respuestas** | **201 **— Producto creado exitosamente. **400 **— Campos inválidos o faltantes (nombre vacío, precio negativo, etc.). **401 **— Token JWT inválido o expirado. **409 **— Ya existe un producto con ese nombre para este usuario. |
| **Ejemplo respuesta** | {   "success": true,   "mensaje": "Producto registrado",   "data": {     "id": 12,     "nombre": "Concentrado Purina Pollo",     "categoria": "Concentrados",     "unidadMedida": "bulto",     "precioCompra": 85000.00,     "precioVenta": 95000.00,     "stockActual": 20,     "stockMinimo": 5,     "estado": "NORMAL"   } } |
| ***💡 Nota técnica: ****El campo estado se calcula: NORMAL / STOCK_BAJO / SIN_STOCK según stockActual vs stockMinimo.* |

| **EP-INV-02  **— **Listar productos** |
| --- |
| **GET** | **/api/inventario/productos** |
| **Descripción** | Retorna el listado paginado de productos del usuario. Soporta búsqueda por nombre y filtro por categoría. |
| **Autenticación** | Bearer token JWT requerido |
| **Plan requerido** | Starter |
| **Parámetros** | **search ***(query) *— Texto para buscar por nombre (mínimo 2 caracteres) **categoriaId ***(query) *— ID de categoría para filtrar productos **page ***(query) *— Número de página (desde 0) **size ***(query) *— Elementos por página (default: 20) |
| **Respuestas** | **200 **— Listado paginado de productos. **401 **— Token JWT inválido o expirado. |
| **Ejemplo respuesta** | {   "success": true,   "data": {     "content": [       { "id": 12, "nombre": "Concentrado Purina", "stockActual": 20, "estado": "NORMAL" }     ],     "totalElements": 45,     "totalPages": 3,     "number": 0   } } |
| ***💡 Nota técnica: ****Solo retorna productos activos (activo=true) del usuario autenticado. Aislamiento multi-tenant garantizado.* |

| **EP-INV-03  **— **Actualizar producto** |
| --- |
| **PUT** | **/api/inventario/productos/{id}** |
| **Descripción** | Actualiza los datos de un producto existente. No modifica el stockActual (este solo cambia vía ventas y compras). |
| **Autenticación** | Bearer token JWT requerido |
| **Plan requerido** | Starter |
| **Parámetros** | **id ***(path) *— ID del producto a actualizar* *requerido* |
| **Body (JSON)** | {   "nombre": "Concentrado Purina Pollo 40kg",   "precioVenta": 98000.00,   "stockMinimo": 8 } |
| **Respuestas** | **200 **— Producto actualizado correctamente. **400 **— Datos inválidos. **401 **— Token inválido. **403 **— El producto no pertenece al usuario autenticado. **404 **— Producto no encontrado. |
| ***💡 Nota técnica: ****El stockActual no puede modificarse directamente. Solo cambia mediante ventas y compras.* |

| **EP-INV-04  **— **Eliminar producto** |
| --- |
| **DELETE** | **/api/inventario/productos/{id}** |
| **Descripción** | Desactiva un producto (soft delete: activo=false). No elimina físicamente el registro. |
| **Autenticación** | Bearer token JWT requerido |
| **Plan requerido** | Starter |
| **Parámetros** | **id ***(path) *— ID del producto a desactivar* *requerido* |
| **Respuestas** | **204 **— Producto desactivado correctamente. Sin cuerpo en la respuesta. **401 **— Token inválido. **403 **— El producto no pertenece al usuario autenticado. **404 **— Producto no encontrado. **409 **— El producto tiene ventas o compras asociadas activas. |
| ***💡 Nota técnica: ****Soft delete: el producto queda con activo=false y desaparece de los listados pero el historial se conserva.* |

| **EP-INV-05  **— **Productos con stock bajo** |
| --- |
| **GET** | **/api/inventario/productos/stock-bajo** |
| **Descripción** | Retorna los productos cuyo stockActual es menor o igual al stockMinimo definido. |
| **Autenticación** | Bearer token JWT requerido |
| **Plan requerido** | Starter |
| **Respuestas** | **200 **— Lista de productos en estado STOCK_BAJO o SIN_STOCK. **401 **— Token inválido. |
| ***💡 Nota técnica: ****Endpoint usado por el dashboard para mostrar el contador de alertas de stock.* |

## **3.3  ****Módulo de Ventas  —  /api/ventas**

| **EP-VEN-01  **— **Registrar venta** |
| --- |
| **POST** | **/api/ventas** |
| **Descripción** | Registra una venta con uno o más productos. Descuenta el stock automáticamente. Si tipoPago=CREDITO, crea el crédito automáticamente. |
| **Autenticación** | Bearer token JWT requerido |
| **Plan requerido** | Starter / Pro (crédito) |
| **Body (JSON)** | {   "tipoPago": "CONTADO",   "clienteId": null,   "items": [     { "productoId": 12, "cantidad": 3 },     { "productoId": 7,  "cantidad": 1 }   ] } |
| **Respuestas** | **201 **— Venta registrada. Stock descontado. Si tipoPago=CREDITO, crédito creado. **400 **— Items vacíos, cantidades negativas o tipo de pago inválido. **401 **— Token inválido. **409 **— Stock insuficiente para alguno de los productos solicitados. |
| **Ejemplo respuesta** | {   "success": true,   "mensaje": "Venta registrada exitosamente",   "data": {     "id": 88,     "total": 299500.00,     "tipoPago": "CONTADO",     "estado": "ACTIVA",     "fechaVenta": "2026-06-27T20:30:00",     "items": [       { "productoId": 12, "nombre": "Concentrado", "cantidad": 3, "subtotal": 285000.00 },       { "productoId": 7,  "nombre": "Vacuna",      "cantidad": 1, "subtotal": 14500.00  }     ]   } } |
| ***💡 Nota técnica: ****Toda la operación ocurre en @Transactional. Si falla algún producto, hace rollback completo.* |

| **EP-VEN-02  **— **Listar ventas** |
| --- |
| **GET** | **/api/ventas** |
| **Descripción** | Retorna el historial paginado de ventas del usuario, con filtros por fecha y tipo de pago. |
| **Autenticación** | Bearer token JWT requerido |
| **Plan requerido** | Starter |
| **Parámetros** | **desde ***(query) *— Fecha inicio del filtro (ISO 8601: 2026-06-01) **hasta ***(query) *— Fecha fin del filtro (ISO 8601: 2026-06-30) **tipoPago ***(query) *— CONTADO o CREDITO **page ***(query) *— Número de página (desde 0) **size ***(query) *— Elementos por página (default: 20) |
| **Respuestas** | **200 **— Historial paginado de ventas con totales del período. **401 **— Token inválido. |
| ***💡 Nota técnica: ****La respuesta incluye totalVentasPeriodo y cantidadTransacciones para el dashboard.* |

| **EP-VEN-03  **— **Detalle de venta** |
| --- |
| **GET** | **/api/ventas/{id}** |
| **Descripción** | Retorna el detalle completo de una venta: productos, cantidades, precios históricos y total. |
| **Autenticación** | Bearer token JWT requerido |
| **Plan requerido** | Starter |
| **Parámetros** | **id ***(path) *— ID de la venta* *requerido* |
| **Respuestas** | **200 **— Detalle completo de la venta con todos sus ítems. **401 **— Token inválido. **403 **— La venta no pertenece al usuario autenticado. **404 **— Venta no encontrada. |
| ***💡 Nota técnica: ****Retorna los precios históricos del momento de la venta, no los precios actuales del producto.* |

| **EP-VEN-04  **— **Anular venta** |
| --- |
| **PATCH** | **/api/ventas/{id}/anular** |
| **Descripción** | Cambia el estado de la venta a ANULADA y revierte el stock de todos los productos involucrados. |
| **Autenticación** | Bearer token JWT requerido |
| **Plan requerido** | Starter |
| **Parámetros** | **id ***(path) *— ID de la venta a anular* *requerido* |
| **Respuestas** | **200 **— Venta anulada. Stock revertido. **400 **— La venta ya está anulada. **401 **— Token inválido. **403 **— La venta no pertenece al usuario autenticado. **404 **— Venta no encontrada. |
| ***💡 Nota técnica: ****Si la venta tenía un crédito asociado y ese crédito ya tiene pagos, el crédito no se anula automáticamente.* |

## **3.4  ****Módulo de Compras  —  /api/compras**

| **EP-COM-01  **— **Registrar compra** |
| --- |
| **POST** | **/api/compras** |
| **Descripción** | Registra una compra a proveedor. Aumenta el stock automáticamente y actualiza el precio de compra de cada producto. |
| **Autenticación** | Bearer token JWT requerido |
| **Plan requerido** | Starter |
| **Body (JSON)** | {   "proveedorId": 3,   "items": [     { "productoId": 12, "cantidad": 10, "precioUnitario": 83000.00 },     { "productoId": 5,  "cantidad": 5,  "precioUnitario": 12000.00 }   ] } |
| **Respuestas** | **201 **— Compra registrada. Stock aumentado. Precio de compra actualizado. **400 **— Items vacíos o precios negativos. **401 **— Token inválido. |
| ***💡 Nota técnica: ****El proveedorId es opcional. Si se omite, la compra queda sin proveedor asociado.* |

| **EP-COM-02  **— **Listar compras** |
| --- |
| **GET** | **/api/compras** |
| **Descripción** | Retorna el historial paginado de compras del usuario, con filtros por fecha y proveedor. |
| **Autenticación** | Bearer token JWT requerido |
| **Plan requerido** | Starter |
| **Parámetros** | **desde ***(query) *— Fecha inicio (ISO 8601) **hasta ***(query) *— Fecha fin (ISO 8601) **proveedorId ***(query) *— ID del proveedor para filtrar **page ***(query) *— Número de página |
| **Respuestas** | **200 **— Historial paginado de compras. **401 **— Token inválido. |
|  |

| **EP-COM-03  **— **CRUD Proveedores** |
| --- |
| **GET** | **/api/compras/proveedores** |
| **Descripción** | Gestión completa de proveedores: GET lista todos, POST crea uno, PUT actualiza, DELETE desactiva. |
| **Autenticación** | Bearer token JWT requerido |
| **Plan requerido** | Starter |
| **Respuestas** | **200 **— Lista de proveedores activos del usuario. **201 **— Proveedor creado (cuando se usa POST). **401 **— Token inválido. |
| ***💡 Nota técnica: ****Endpoints adicionales: POST /proveedores, PUT /proveedores/{id}, DELETE /proveedores/{id}.* |

## **3.5  ****Módulo de Créditos  —  /api/creditos**

| **EP-CRE-01  **— **Listar créditos activos** |
| --- |
| **GET** | **/api/creditos** |
| **Descripción** | Retorna todos los créditos activos (PENDIENTE, PAGADO_PARCIAL, VENCIDO) del usuario con el total de cartera. |
| **Autenticación** | Bearer token JWT requerido |
| **Plan requerido** | Pro |
| **Parámetros** | **estado ***(query) *— PENDIENTE, PAGADO_PARCIAL, PAGADO_TOTAL, VENCIDO o ALL **clienteId ***(query) *— Filtrar por cliente específico |
| **Respuestas** | **200 **— Lista de créditos con totalCarteraPendiente calculado. **401 **— Token inválido. **403 **— Plan Starter no tiene acceso a este módulo. |
| **Ejemplo respuesta** | {   "success": true,   "data": {     "creditos": [       {         "id": 15,         "cliente": "Pedro Hernández",         "montoTotal": 150000.00,         "montoPagado": 50000.00,         "saldoPendiente": 100000.00,         "estado": "PAGADO_PARCIAL",         "fechaLimite": "2026-07-15"       }     ],     "totalCarteraPendiente": 450000.00   } } |
| ***💡 Nota técnica: ****Requiere plan Pro. El backend verifica plan del usuario autenticado antes de procesar.* |

| **EP-CRE-02  **— **Registrar pago de crédito** |
| --- |
| **POST** | **/api/creditos/{id}/pagos** |
| **Descripción** | Registra un pago parcial o total sobre un crédito. Actualiza saldo y estado automáticamente. |
| **Autenticación** | Bearer token JWT requerido |
| **Plan requerido** | Pro |
| **Parámetros** | **id ***(path) *— ID del crédito sobre el que se registra el pago* *requerido* |
| **Body (JSON)** | {   "monto": 50000.00,   "observaciones": "Abonó en efectivo" } |
| **Respuestas** | **200 **— Pago registrado. Saldo y estado del crédito actualizados. **400 **— El monto supera el saldo pendiente o es negativo. **401 **— Token inválido. **403 **— El crédito no pertenece al usuario autenticado. **404 **— Crédito no encontrado. |
| **Ejemplo respuesta** | {   "success": true,   "mensaje": "Pago registrado",   "data": {     "creditoId": 15,     "montoPagado": 100000.00,     "saldoPendiente": 50000.00,     "estado": "PAGADO_PARCIAL",     "ultimoPago": { "monto": 50000.00, "fecha": "2026-06-27T20:45:00" }   } } |
| ***💡 Nota técnica: ****Operación en @Transactional. Si saldoPendiente llega a 0, estado cambia a PAGADO_TOTAL automáticamente.* |

| **EP-CRE-03  **— **Historial de pagos de un crédito** |
| --- |
| **GET** | **/api/creditos/{id}/pagos** |
| **Descripción** | Retorna todos los pagos registrados sobre un crédito específico, ordenados por fecha. |
| **Autenticación** | Bearer token JWT requerido |
| **Plan requerido** | Pro |
| **Parámetros** | **id ***(path) *— ID del crédito* *requerido* |
| **Respuestas** | **200 **— Lista de pagos del crédito ordenados cronológicamente. **401 **— Token inválido. **403 **— El crédito no pertenece al usuario autenticado. **404 **— Crédito no encontrado. |
|  |

| **EP-CRE-04  **— **Gestión de clientes** |
| --- |
| **GET** | **/api/creditos/clientes** |
| **Descripción** | Gestión completa de clientes del módulo de créditos: GET lista, POST crea, PUT actualiza. |
| **Autenticación** | Bearer token JWT requerido |
| **Plan requerido** | Pro |
| **Parámetros** | **search ***(query) *— Buscar cliente por nombre |
| **Respuestas** | **200 **— Lista de clientes activos del usuario. **201 **— Cliente creado (cuando se usa POST). **401 **— Token inválido. |
| ***💡 Nota técnica: ****Endpoints adicionales: POST /clientes, PUT /clientes/{id}. No se eliminan clientes con créditos activos.* |

## **3.6  ****Módulo de Dashboard  —  /api/dashboard**

| **EP-DASH-01  **— **Resumen del negocio** |
| --- |
| **GET** | **/api/dashboard/resumen** |
| **Descripción** | Retorna en una sola llamada todas las métricas del dashboard: ventas del día/mes, ganancia estimada, stock bajo y cartera pendiente. |
| **Autenticación** | Bearer token JWT requerido |
| **Plan requerido** | Starter / Pro |
| **Respuestas** | **200 **— Objeto de resumen con todas las métricas del negocio. **401 **— Token inválido. |
| **Ejemplo respuesta** | {   "success": true,   "data": {     "ventasHoy": 285000.00,     "ventasMes": 4350000.00,     "gananciaEstimadaMes": 890000.00,     "productosStockBajo": 3,     "productosSinStock": 1,     "totalCarteraPendiente": 450000.00,     "ultimosMovimientos": [       { "tipo": "VENTA", "monto": 95000.00, "fecha": "2026-06-27T18:30:00" },       { "tipo": "COMPRA", "monto": 830000.00, "fecha": "2026-06-27T10:00:00" }     ],     "alertasActivas": 4   } } |
| ***💡 Nota técnica: ****totalCarteraPendiente y alertasActivas solo se incluyen para usuarios con plan Pro. Starter recibe null en esos campos.* |

## **3.7  ****Módulo de Reportes  —  /api/reportes**

| **EP-REP-01  **— **Reporte de ventas (PDF)** |
| --- |
| **GET** | **/api/reportes/ventas** |
| **Descripción** | Genera y retorna un reporte de ventas en formato PDF binario para el período especificado. |
| **Autenticación** | Bearer token JWT requerido |
| **Plan requerido** | Pro |
| **Parámetros** | **desde ***(query) *— Fecha inicio del período (ISO 8601: 2026-06-01)* *requerido* **hasta ***(query) *— Fecha fin del período (ISO 8601: 2026-06-30)* *requerido* |
| **Respuestas** | **200 **— Archivo PDF binario. Content-Type: application/pdf. **400 **— Fechas inválidas o rango mayor a 1 año. **401 **— Token inválido. **403 **— Plan Starter no tiene acceso a reportes. **204 **— Sin datos para el período seleccionado. |
| ***💡 Nota técnica: ****El frontend descarga el binario y usa expo-sharing para compartir por WhatsApp u otras apps.* |

| **EP-REP-02  **— **Reporte de inventario (PDF)** |
| --- |
| **GET** | **/api/reportes/inventario** |
| **Descripción** | Genera un reporte PDF del inventario actual con stock, precios y valorización total. |
| **Autenticación** | Bearer token JWT requerido |
| **Plan requerido** | Pro |
| **Respuestas** | **200 **— PDF del inventario actual. Content-Type: application/pdf. **401 **— Token inválido. **403 **— Plan Starter no tiene acceso. |
| ***💡 Nota técnica: ****Valorización = SUM(stockActual × precioCompra) por producto. Se genera en tiempo real, no se almacena.* |

# **4.  Guía de Pruebas con Postman**

## **4.1  ****Configuración inicial**

Para probar la API durante el desarrollo, sigue estos pasos en Postman:

- Crea una Collection llamada 'AgroSIG API'.

- Crea una variable de entorno: baseUrl = http://localhost:8080.

- Crea una variable: token = (vacía inicialmente).

- En el endpoint EP-AUTH-02 (Login), agrega este script en 'Tests': pm.environment.set('token', pm.response.json().data.token);

- En todos los demás endpoints, agrega en Headers: Authorization = Bearer {{token}}.

## **4.2  ****Orden de prueba sugerido**

Prueba los endpoints en este orden para garantizar que los datos previos existen:

- 1. EP-AUTH-01 — Registrar usuario

- 2. EP-AUTH-02 — Login (captura el token automáticamente)

- 3. EP-INV-01 — Crear productos (al menos 3 o 4 para tener datos)

- 4. EP-INV-02 — Listar productos (verificar que se crearon)

- 5. EP-COM-01 — Registrar compra (verificar que sube el stock)

- 6. EP-VEN-01 — Registrar venta (verificar que baja el stock)

- 7. EP-DASH-01 — Dashboard (verificar que muestra las métricas)

- 8. EP-CRE-01 — Listar créditos (si registraste ventas a crédito)

- 9. EP-REP-01 — Reporte PDF (descargar y verificar)

Próximo documento:

**Roadmap de Desarrollo  —  AgroSIG v1.0**

*AgroSIG  ·  Ingeniería de Sistemas  ·  Universidad de Córdoba  ·  2026*

