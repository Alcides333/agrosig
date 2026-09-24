**AgroSIG**  |  Modelo de Datos  —  Esquema de Base de Datos  |  v1.0

**AgroSIG**

Sistema de Gestión e Inventario Agropecuario

**MODELO DE DATOS**

Esquema de Base de Datos  —  Versión 1.0

MySQL 8.0  ·  Spring Data JPA  ·  Hibernate 6

| **Proyecto** | AgroSIG — Sistema de Gestión Agropecuaria |
| --- | --- |
| **Tipo de doc.** | Modelo de Datos — Esquema de Base de Datos |
| **Motor de BD** | MySQL 8.0 |
| **ORM** | Spring Data JPA / Hibernate 6.x |
| **Total tablas** | 11 tablas relacionales |
| **Versión** | 1.0 |
| **Fecha** | Junio 2026 |
| **Estado** | Borrador en revisión |
| **Autor** | Alcides Damián Mejía Muñóz |
| **Institución** | Universidad de Córdoba  —  Semillero Innovarium |

**  ****Historial de Revisiones**

| **Versión** | **Fecha** | **Descripción** | **Autor** |
| --- | --- | --- | --- |
| 1.0 | Junio 2026 | Versión inicial — Modelo de Datos AgroSIG | A. Mejía |

**1.  Introducción**

**1.1  ****Propósito**

Este documento describe el modelo de datos del sistema AgroSIG: las tablas de la base de datos relacional MySQL, sus columnas, tipos de datos, restricciones, relaciones y reglas de integridad referencial. Es la referencia directa para implementar las entidades JPA del backend y para interpretar correctamente los datos almacenados en el sistema.

**1.2  ****Convenciones del documento**

- Nomenclatura de tablas y columnas: snake_case en español (ej. precio_compra, fecha_venta).

- PK — Primary Key: clave primaria de la tabla, identificada con fondo verde.

- FK — Foreign Key: clave foránea que referencia otra tabla, identificada con fondo azul.

- NN — NOT NULL: el campo no acepta valores nulos.

- UQ — UNIQUE: el campo debe ser único en toda la tabla.

- DEFAULT: valor por defecto asignado automáticamente si no se provee.

- ENUM: campo con valores controlados y predefinidos.

**1.3  ****Resumen de tablas**

| **#** | **Tabla** | **Módulo** | **Descripción** |
| --- | --- | --- | --- |
| **1** | **usuarios** | modulo-usuarios | Cuentas de usuario y datos del negocio |
| **2** | **productos** | modulo-inventario | Catálogo de productos con precios y stock |
| **3** | **categorias** | modulo-inventario | Categorías personalizables para productos |
| **4** | **ventas** | modulo-ventas | Cabecera de cada transacción de venta |
| **5** | **items_venta** | modulo-ventas | Líneas de detalle de productos por venta |
| **6** | **proveedores** | modulo-compras | Datos de contacto de proveedores del negocio |
| **7** | **compras** | modulo-compras | Cabecera de cada compra a proveedor |
| **8** | **items_compra** | modulo-compras | Líneas de detalle de productos por compra |
| **9** | **clientes** | modulo-creditos | Clientes a quienes se otorgan créditos (fiados) |
| **10** | **creditos** | modulo-creditos | Registro principal de créditos otorgados |
| **11** | **pagos_credito** | modulo-creditos | Historial de pagos parciales o totales por crédito |

**2.  Módulo de Usuarios**

**2.1  ****Tabla: usuarios**

Almacena las cuentas de usuario del sistema. Cada usuario representa un negocio agropecuario independiente. Todos los datos del negocio (productos, ventas, créditos) están asociados a un usuario.

| **Tabla: ****usuarios** |
| --- |
| **Columna** | **Tipo SQL** | **Restricciones** | **Descripción** |
| **id** | **BIGINT** | PK, NN, AUTO_INCREMENT | Identificador único del usuario |
| nombre | **VARCHAR(100)** | NN | Nombre completo del propietario del negocio |
| nombre_negocio | **VARCHAR(150)** | NULL | Nombre del establecimiento o negocio (opcional) |
| correo | **VARCHAR(150)** | NN, UQ | Correo electrónico — usado para login y recuperación de contraseña |
| contrasena_hash | **VARCHAR(255)** | NN | Contraseña hasheada con BCrypt (strength 10) — nunca texto plano |
| telefono | **VARCHAR(20)** | NULL | Teléfono de contacto del propietario (opcional) |
| activo | **BOOLEAN** | NN, DEFAULT true | Indica si la cuenta está activa. false = cuenta deshabilitada |
| plan | **ENUM** | NN, DEFAULT 'STARTER' | Plan de suscripción: STARTER o PRO |
| fecha_registro | **DATETIME** | NN, DEFAULT CURRENT_TIMESTAMP | Fecha y hora en que se creó la cuenta |
| ultima_sesion | **DATETIME** | NULL | Timestamp del último login exitoso del usuario |

***Notas: ****Índices: INDEX(correo) para login rápido. La columna contrasena_hash nunca debe retornarse en DTOs de respuesta.*

**3.  Módulo de Inventario**

**3.1  ****Tabla: categorias**

Almacena las categorías personalizadas que el usuario crea para organizar sus productos. Cada usuario gestiona su propio catálogo de categorías de forma independiente.

| **Tabla: ****categorias** |
| --- |
| **Columna** | **Tipo SQL** | **Restricciones** | **Descripción** |
| **id** | **BIGINT** | PK, NN, AUTO_INCREMENT | Identificador único de la categoría |
| **usuario_id** | **BIGINT** | FK → usuarios.id, NN | Usuario propietario de esta categoría |
| nombre | **VARCHAR(80)** | NN | Nombre de la categoría (ej. Concentrados, Medicamentos) |
| descripcion | **VARCHAR(255)** | NULL | Descripción opcional de la categoría |
| activa | **BOOLEAN** | NN, DEFAULT true | Indica si la categoría está disponible para usar |

***Notas: ****Restricción UNIQUE(usuario_id, nombre): un usuario no puede tener dos categorías con el mismo nombre.*

**3.2  ****Tabla: productos**

Almacena el catálogo completo de productos del negocio. El stock se actualiza automáticamente al registrar ventas y compras. La columna stock_minimo define el umbral para disparar alertas.

| **Tabla: ****productos** |
| --- |
| **Columna** | **Tipo SQL** | **Restricciones** | **Descripción** |
| **id** | **BIGINT** | PK, NN, AUTO_INCREMENT | Identificador único del producto |
| **usuario_id** | **BIGINT** | FK → usuarios.id, NN | Usuario propietario del producto |
| **categoria_id** | **BIGINT** | FK → categorias.id, NULL | Categoría del producto (puede no tener) |
| nombre | **VARCHAR(150)** | NN | Nombre comercial del producto |
| descripcion | **TEXT** | NULL | Descripción detallada del producto |
| unidad_medida | **VARCHAR(30)** | NN, DEFAULT 'unidad' | Unidad: unidad, kg, litro, bulto, saco, etc. |
| precio_compra | **DECIMAL(12,2)** | NN, DEFAULT 0.00 | Precio al que el negocio compra el producto (costo) |
| precio_venta | **DECIMAL(12,2)** | NN | Precio al que el negocio vende el producto al cliente |
| stock_actual | **INT** | NN, DEFAULT 0 | Cantidad disponible actual en inventario |
| stock_minimo | **INT** | NN, DEFAULT 0 | Umbral mínimo — se emite alerta cuando stock_actual <= stock_minimo |
| activo | **BOOLEAN** | NN, DEFAULT true | false = producto dado de baja, no aparece en listados activos |
| fecha_creacion | **DATETIME** | NN, DEFAULT CURRENT_TIMESTAMP | Fecha de registro del producto |
| fecha_actualizacion | **DATETIME** | NULL, ON UPDATE CURRENT_TIMESTAMP | Última modificación del producto |

***Notas: ****Índices: INDEX(usuario_id), INDEX(categoria_id). DECIMAL(12,2) soporta valores hasta $9.999.999.999,99 COP.*

**4.  Módulo de Ventas**

**4.1  ****Tabla: ventas**

Almacena la cabecera de cada transacción de venta. Una venta puede tener múltiples productos (modelados en items_venta). Si el tipo de pago es CREDITO, se crea automáticamente un registro en la tabla creditos.

| **Tabla: ****ventas** |
| --- |
| **Columna** | **Tipo SQL** | **Restricciones** | **Descripción** |
| **id** | **BIGINT** | PK, NN, AUTO_INCREMENT | Identificador único de la venta |
| **usuario_id** | **BIGINT** | FK → usuarios.id, NN | Usuario que registró la venta |
| **cliente_id** | **BIGINT** | FK → clientes.id, NULL | Cliente asociado — obligatorio si tipo_pago = CREDITO |
| total | **DECIMAL(12,2)** | NN | Suma total de todos los ítems de la venta |
| tipo_pago | **ENUM** | NN | CONTADO: pago inmediato. CREDITO: genera registro en créditos |
| estado | **ENUM** | NN, DEFAULT 'ACTIVA' | ACTIVA, ANULADA. Las anuladas revierten el stock |
| observaciones | **TEXT** | NULL | Notas adicionales del vendedor sobre la transacción |
| fecha_venta | **DATETIME** | NN, DEFAULT CURRENT_TIMESTAMP | Fecha y hora del registro de la venta |
| sincronizado | **BOOLEAN** | NN, DEFAULT true | false = registrado offline, pendiente de sincronizar con el servidor |

***Notas: ****Índices: INDEX(usuario_id), INDEX(fecha_venta), INDEX(tipo_pago). Regla: si tipo_pago=CREDITO, cliente_id es obligatorio (validado en capa de servicio).*

**4.2  ****Tabla: items_venta**

Almacena el detalle de productos incluidos en cada venta. La columna precio_unitario_venta captura el precio al momento de la venta para preservar el histórico aunque el precio del producto cambie en el futuro.

| **Tabla: ****items_venta** |
| --- |
| **Columna** | **Tipo SQL** | **Restricciones** | **Descripción** |
| **id** | **BIGINT** | PK, NN, AUTO_INCREMENT | Identificador único del ítem |
| **venta_id** | **BIGINT** | FK → ventas.id, NN | Venta a la que pertenece este ítem |
| **producto_id** | **BIGINT** | FK → productos.id, NN | Producto vendido |
| cantidad | **INT** | NN | Cantidad de unidades vendidas del producto |
| precio_unitario_venta | **DECIMAL(12,2)** | NN | Precio de venta por unidad al momento de la transacción (histórico) |
| precio_unitario_costo | **DECIMAL(12,2)** | NN | Costo por unidad al momento de la transacción (para calcular ganancia) |
| subtotal | **DECIMAL(12,2)** | NN | cantidad × precio_unitario_venta |

***Notas: ****ON DELETE CASCADE desde ventas: si se elimina una venta, sus ítems se eliminan. El stock se descuenta al crear el ítem (validado en servicio).*

**5.  Módulo de Compras**

**5.1  ****Tabla: proveedores**

Almacena los datos de contacto de los proveedores del negocio. Cada usuario gestiona su propio directorio de proveedores.

| **Tabla: ****proveedores** |
| --- |
| **Columna** | **Tipo SQL** | **Restricciones** | **Descripción** |
| **id** | **BIGINT** | PK, NN, AUTO_INCREMENT | Identificador único del proveedor |
| **usuario_id** | **BIGINT** | FK → usuarios.id, NN | Usuario propietario del directorio |
| nombre | **VARCHAR(150)** | NN | Nombre o razón social del proveedor |
| telefono | **VARCHAR(20)** | NULL | Teléfono de contacto del proveedor |
| productos_que_suministra | **TEXT** | NULL | Descripción libre de los productos que distribuye |
| activo | **BOOLEAN** | NN, DEFAULT true | false = proveedor inactivo, no aparece en listados |
| fecha_creacion | **DATETIME** | NN, DEFAULT CURRENT_TIMESTAMP | Fecha de registro del proveedor |

**5.2  ****Tabla: compras**

Almacena la cabecera de cada compra realizada a un proveedor. Una compra puede tener múltiples productos (modelados en items_compra). Al confirmar una compra, el stock de los productos aumenta automáticamente.

| **Tabla: ****compras** |
| --- |
| **Columna** | **Tipo SQL** | **Restricciones** | **Descripción** |
| **id** | **BIGINT** | PK, NN, AUTO_INCREMENT | Identificador único de la compra |
| **usuario_id** | **BIGINT** | FK → usuarios.id, NN | Usuario que registró la compra |
| **proveedor_id** | **BIGINT** | FK → proveedores.id, NULL | Proveedor de la compra (puede omitirse) |
| total | **DECIMAL(12,2)** | NN | Suma total de todos los ítems de la compra |
| observaciones | **TEXT** | NULL | Notas adicionales sobre la compra |
| fecha_compra | **DATETIME** | NN, DEFAULT CURRENT_TIMESTAMP | Fecha y hora del registro de la compra |
| sincronizado | **BOOLEAN** | NN, DEFAULT true | false = registrado offline, pendiente de sincronizar |

***Notas: ****Índices: INDEX(usuario_id), INDEX(fecha_compra), INDEX(proveedor_id).*

**5.3  ****Tabla: items_compra**

Almacena el detalle de productos incluidos en cada compra. El precio de compra capturado sirve para actualizar el precio_compra del producto y calcular márgenes de ganancia.

| **Tabla: ****items_compra** |
| --- |
| **Columna** | **Tipo SQL** | **Restricciones** | **Descripción** |
| **id** | **BIGINT** | PK, NN, AUTO_INCREMENT | Identificador único del ítem |
| **compra_id** | **BIGINT** | FK → compras.id, NN | Compra a la que pertenece este ítem |
| **producto_id** | **BIGINT** | FK → productos.id, NN | Producto comprado |
| cantidad | **INT** | NN | Cantidad de unidades compradas |
| precio_unitario | **DECIMAL(12,2)** | NN | Precio de compra por unidad (costo de adquisición) |
| subtotal | **DECIMAL(12,2)** | NN | cantidad × precio_unitario |

***Notas: ****ON DELETE CASCADE desde compras: si se elimina una compra, sus ítems se eliminan. El stock aumenta al crear el ítem.*

**6.  Módulo de Créditos**

**6.1  ****Tabla: clientes**

Almacena los datos básicos de los clientes a quienes se les otorga crédito. El objetivo es el mínimo dato necesario para identificar al cliente y contactarlo por cobro.

| **Tabla: ****clientes** |
| --- |
| **Columna** | **Tipo SQL** | **Restricciones** | **Descripción** |
| **id** | **BIGINT** | PK, NN, AUTO_INCREMENT | Identificador único del cliente |
| **usuario_id** | **BIGINT** | FK → usuarios.id, NN | Usuario (negocio) al que pertenece este cliente |
| nombre | **VARCHAR(150)** | NN | Nombre completo del cliente |
| telefono | **VARCHAR(20)** | NULL | Teléfono del cliente para cobro o contacto |
| activo | **BOOLEAN** | NN, DEFAULT true | false = cliente dado de baja |
| fecha_creacion | **DATETIME** | NN, DEFAULT CURRENT_TIMESTAMP | Fecha de registro del cliente |

***Notas: ****Índice: INDEX(usuario_id). Restricción: no se puede eliminar un cliente con créditos activos (validado en servicio).*

**6.2  ****Tabla: creditos**

Almacena cada crédito (fiado) otorgado a un cliente. El estado se actualiza automáticamente según los pagos registrados. Cuando una venta se registra como CREDITO, el servicio de ventas crea automáticamente un registro aquí.

| **Tabla: ****creditos** |
| --- |
| **Columna** | **Tipo SQL** | **Restricciones** | **Descripción** |
| **id** | **BIGINT** | PK, NN, AUTO_INCREMENT | Identificador único del crédito |
| **usuario_id** | **BIGINT** | FK → usuarios.id, NN | Usuario (negocio) que otorgó el crédito |
| **cliente_id** | **BIGINT** | FK → clientes.id, NN | Cliente deudor |
| **venta_id** | **BIGINT** | FK → ventas.id, NULL | Venta que originó el crédito (NULL si fue manual) |
| monto_total | **DECIMAL(12,2)** | NN | Monto total del crédito otorgado |
| monto_pagado | **DECIMAL(12,2)** | NN, DEFAULT 0.00 | Suma de todos los pagos realizados hasta la fecha |
| saldo_pendiente | **DECIMAL(12,2)** | NN | monto_total - monto_pagado (calculado y almacenado para consulta rápida) |
| estado | **ENUM** | NN, DEFAULT 'PENDIENTE' | PENDIENTE, PAGADO_PARCIAL, PAGADO_TOTAL, VENCIDO |
| fecha_credito | **DATETIME** | NN, DEFAULT CURRENT_TIMESTAMP | Fecha en que se otorgó el crédito |
| fecha_limite | **DATE** | NULL | Fecha límite de pago acordada con el cliente |
| observaciones | **TEXT** | NULL | Notas adicionales del negocio sobre el crédito |

***Notas: ****Índices: INDEX(usuario_id), INDEX(cliente_id), INDEX(estado), INDEX(fecha_limite). El campo saldo_pendiente se recalcula en cada pago para evitar agregaciones costosas en consultas.*

**6.3  ****Tabla: pagos_credito**

Registra cada pago (parcial o total) realizado sobre un crédito. Al insertar un pago, el servicio actualiza automáticamente monto_pagado, saldo_pendiente y estado en la tabla creditos.

| **Tabla: ****pagos_credito** |
| --- |
| **Columna** | **Tipo SQL** | **Restricciones** | **Descripción** |
| **id** | **BIGINT** | PK, NN, AUTO_INCREMENT | Identificador único del pago |
| **credito_id** | **BIGINT** | FK → creditos.id, NN | Crédito al que corresponde este pago |
| monto | **DECIMAL(12,2)** | NN | Monto abonado en este pago |
| fecha_pago | **DATETIME** | NN, DEFAULT CURRENT_TIMESTAMP | Fecha y hora en que se registró el pago |
| observaciones | **TEXT** | NULL | Notas del pago (ej. 'Abonó en efectivo', 'Pago por WhatsApp') |

***Notas: ****ON DELETE RESTRICT desde creditos: no se puede eliminar un crédito con pagos registrados. El estado del crédito se recalcula automáticamente en la capa de servicio tras cada pago.*

**7.  Relaciones e Integridad Referencial**

**7.1  ****Mapa de relaciones**

La siguiente tabla resume todas las relaciones entre tablas, el tipo de relación y las reglas de integridad referencial aplicadas:

| **Tabla origen** | **FK** | **Tabla destino** | **Tipo de relación y regla** |
| --- | --- | --- | --- |
| **productos** | **usuario_id** | **usuarios** | Muchos-a-uno. ON DELETE RESTRICT — no se puede eliminar un usuario con productos. |
| **categorias** | **usuario_id** | **usuarios** | Muchos-a-uno. ON DELETE RESTRICT — no se puede eliminar un usuario con categorías. |
| **productos** | **categoria_id** | **categorias** | Muchos-a-uno. ON DELETE SET NULL — si se elimina la categoría, el producto queda sin categoría. |
| **ventas** | **usuario_id** | **usuarios** | Muchos-a-uno. ON DELETE RESTRICT — no se puede eliminar un usuario con ventas. |
| **ventas** | **cliente_id** | **clientes** | Muchos-a-uno. ON DELETE RESTRICT — cliente con ventas no puede eliminarse. |
| **items_venta** | **venta_id** | **ventas** | Muchos-a-uno. ON DELETE CASCADE — al eliminar una venta se eliminan sus ítems. |
| **items_venta** | **producto_id** | **productos** | Muchos-a-uno. ON DELETE RESTRICT — producto con ventas no puede eliminarse. |
| **compras** | **usuario_id** | **usuarios** | Muchos-a-uno. ON DELETE RESTRICT — no se puede eliminar un usuario con compras. |
| **compras** | **proveedor_id** | **proveedores** | Muchos-a-uno. ON DELETE SET NULL — si se elimina el proveedor, la compra queda sin proveedor. |
| **items_compra** | **compra_id** | **compras** | Muchos-a-uno. ON DELETE CASCADE — al eliminar una compra se eliminan sus ítems. |
| **items_compra** | **producto_id** | **productos** | Muchos-a-uno. ON DELETE RESTRICT — producto con compras no puede eliminarse. |
| **proveedores** | **usuario_id** | **usuarios** | Muchos-a-uno. ON DELETE RESTRICT — no se puede eliminar un usuario con proveedores. |
| **clientes** | **usuario_id** | **usuarios** | Muchos-a-uno. ON DELETE RESTRICT — no se puede eliminar un usuario con clientes. |
| **creditos** | **usuario_id** | **usuarios** | Muchos-a-uno. ON DELETE RESTRICT — no se puede eliminar un usuario con créditos. |
| **creditos** | **cliente_id** | **clientes** | Muchos-a-uno. ON DELETE RESTRICT — cliente con créditos no puede eliminarse. |
| **creditos** | **venta_id** | **ventas** | Muchos-a-uno. ON DELETE SET NULL — si se anula la venta, el crédito queda sin venta origen. |
| **pagos_credito** | **credito_id** | **creditos** | Muchos-a-uno. ON DELETE RESTRICT — crédito con pagos no puede eliminarse. |

**8.  Reglas de Negocio en la Capa de Datos**

Las siguientes reglas de negocio se aplican en la capa de servicio del backend (no como constraints en MySQL, para mantener la lógica centralizada y testeable):

| **ID** | **Regla de negocio** | **Implementación** |
| --- | --- | --- |
| **RN-01** | **Stock suficiente para venta** | Antes de insertar un ítem de venta, verificar que producto.stock_actual >= cantidad solicitada. Si no, lanzar NegocioException. |
| **RN-02** | **Descuento de stock en venta** | Al confirmar venta: UPDATE productos SET stock_actual = stock_actual - cantidad WHERE id = producto_id por cada ítem. |
| **RN-03** | **Aumento de stock en compra** | Al confirmar compra: UPDATE productos SET stock_actual = stock_actual + cantidad WHERE id = producto_id por cada ítem. |
| **RN-04** | **Revertir stock al anular venta** | Al anular venta: recorrer items_venta y hacer UPDATE productos SET stock_actual = stock_actual + cantidad por cada ítem. |
| **RN-05** | **Crear crédito automático en venta** | Si venta.tipo_pago = CREDITO y cliente_id no es null: insertar automáticamente en creditos con monto_total = venta.total. |
| **RN-06** | **Actualizar estado de crédito en pago** | Tras cada pago: recalcular saldo = monto_total - SUM(monto pagos). Si saldo=0 → PAGADO_TOTAL; si saldo>0 → PAGADO_PARCIAL. |
| **RN-07** | **Marcar crédito como VENCIDO** | Job programado (Spring @Scheduled, diario): actualizar a VENCIDO los créditos donde fecha_limite < NOW() y estado != PAGADO_TOTAL. |
| **RN-08** | **Alerta de stock mínimo** | Tras cada venta: si producto.stock_actual <= producto.stock_minimo, registrar alerta y (en plan Pro) enviar notificación push. |
| **RN-09** | **Precio histórico en ítem de venta** | Al crear ítem: copiar producto.precio_venta → item.precio_unitario_venta y producto.precio_compra → item.precio_unitario_costo. |
| **RN-10** | **Aislamiento multi-tenant** | Todos los queries del backend deben incluir WHERE usuario_id = :usuarioAutenticado. Ningún dato de un usuario es visible para otro. |

Próximo documento:

**Historias de Usuario  —  AgroSIG v1.0**

*AgroSIG  ·  Ingeniería de Sistemas  ·  Universidad de Córdoba  ·  2026*

