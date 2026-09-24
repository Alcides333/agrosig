**AgroSIG**  |  Diagrama de Clases  |  v1.0

**AgroSIG**

Sistema de Gestión e Inventario Agropecuario

**DIAGRAMA DE CLASES**

Especificación de Clases UML  —  Versión 1.0

*Entidades · Servicios · Controladores · Enums · Relaciones*

| **Proyecto** | AgroSIG — Sistema de Gestión Agropecuaria |
| --- | --- |
| **Tipo de doc.** | Diagrama de Clases UML — Especificación textual |
| **Total clases** | 18 clases especificadas |
| **Módulos** | Usuarios, Seguridad, Inventario, Ventas, Compras, Créditos, Compartido |
| **Notación** | UML 2.5 — Unified Modeling Language |
| **Versión** | 1.0 |
| **Fecha** | Junio 2026 |
| **Estado** | Borrador en revisión |
| **Autor** | Alcides Damián Mejía Muñóz |
| **Institución** | Universidad de Córdoba  —  Semillero Innovarium |

**  ****Historial de Revisiones**

| **Versión** | **Fecha** | **Descripción** | **Autor** |
| --- | --- | --- | --- |
| 1.0 | Junio 2026 | Versión inicial — Diagrama de Clases AgroSIG | A. Mejía |

**1.  Introducción**

**1.1  ****Propósito**

Este documento especifica el Diagrama de Clases del sistema AgroSIG siguiendo la notación UML 2.5. Describe las clases del backend (Spring Boot / Java 17), sus atributos con tipos de datos, métodos con parámetros y retornos, y las relaciones entre ellas (composición, agregación, asociación y dependencia).

Es la referencia directa para implementar las entidades JPA, servicios, controladores y DTOs del backend. El diagrama visual generado en draw.io complementa este documento.

**1.2  ****Convenciones de visibilidad**

| **Símbolo** | **Visibilidad** | **Significado** |
| --- | --- | --- |
| **+** | **Public** | Accesible desde cualquier clase. Usado en métodos de servicio y controlador. |
| **-** | **Private** | Solo accesible dentro de la clase. Todos los atributos de entidades son privados. |
| **#** | **Protected** | Accesible en la clase y sus subclases. |
| **~** | **Package** | Accesible dentro del mismo paquete. |

**1.3  ****Estereotipos utilizados**

- «Entity»: clase JPA mapeada a tabla de base de datos con @Entity.

- «Service»: clase de lógica de negocio anotada con @Service.

- «RestController»: controlador REST anotado con @RestController.

- «Component»: componente Spring anotado con @Component.

- «DTO»: objeto de transferencia de datos sin anotaciones JPA.

**2.  Enumeraciones (Enums)**

Las siguientes enumeraciones definen los valores controlados utilizados en las entidades del sistema:

| **Enum** | **Valores** | **Uso** |
| --- | --- | --- |
| **PlanEnum** | STARTER, PRO | Plan de suscripción del usuario. Determina acceso a funcionalidades avanzadas. |
| **TipoPagoEnum** | CONTADO, CREDITO | Tipo de pago de una venta. CREDITO genera automáticamente un crédito. |
| **EstadoVentaEnum** | ACTIVA, ANULADA | Estado de la venta. ANULADA revierte el stock de todos los ítems. |
| **EstadoCreditoEnum** | PENDIENTE, PAGADO_PARCIAL, PAGADO_TOTAL, VENCIDO | Estado del crédito. Se actualiza automáticamente tras cada pago o por job diario. |

**3.  Clases por Módulo**

**3.1  ****Módulo de Usuarios y Autenticación**

| *«Entity»* **Usuario** *com.agrosig.usuarios.modelo.entidad* |
| --- |
| ***Atributos*** |
| **- **id : **Long** |
| **- **nombre : **String** |
| **- **nombreNegocio : **String** |
| **- **correo : **String** |
| **- **contrasenaHash : **String** |
| **- **telefono : **String** |
| **- **activo : **boolean*** = true* |
| **- **plan : **PlanEnum*** = STARTER* |
| **- **fechaRegistro : **LocalDateTime** |
| **- **ultimaSesion : **LocalDateTime** |
| ***Métodos*** |
| **+ ****getId**()** : Long** |
| **+ ****getCorreo**()** : String** |
| **+ ****getPlan**()** : PlanEnum** |
| **+ ****isActivo**()** : boolean** |

| *«RestController»* **AuthControlador** *com.agrosig.usuarios.controlador* |
| --- |
| ***Atributos*** |
| **- **authServicio : **AuthServicio** |
| ***Métodos*** |
| **+ ****registrar**(RegistroRequestDto dto)** : ResponseEntity****<****ApiRespuesta****<****AuthRespuestaDto****>****>** |
| **+ ****login**(LoginRequestDto dto)** : ResponseEntity****<****ApiRespuesta****<****AuthRespuestaDto****>****>** |

| *«Service»* **AuthServicioImpl** *com.agrosig.usuarios.servicio* |
| --- |
| ***Atributos*** |
| **- **usuarioRepositorio : **UsuarioRepositorio** |
| **- **jwtProveedor : **JwtProveedor** |
| **- **passwordEncoder : **BCryptPasswordEncoder** |
| ***Métodos*** |
| **+ ****registrar**(RegistroRequestDto dto)** : AuthRespuestaDto** |
| **+ ****login**(LoginRequestDto dto)** : AuthRespuestaDto** |
| **+ ****validarCorreoUnico**(String correo)** : void** |

| *«Component»* **JwtProveedor** *com.agrosig.seguridad.jwt* |
| --- |
| ***Atributos*** |
| **- **secreto : **String** |
| **- **expiracion : **long** |
| ***Métodos*** |
| **+ ****generarToken**(UserDetails user)** : String** |
| **+ ****validarToken**(String token)** : boolean** |
| **+ ****extraerCorreo**(String token)** : String** |
| **+ ****extraerExpiracion**(String token)** : Date** |

| *«Component»* **JwtFiltro** *com.agrosig.seguridad.jwt* |
| --- |
| ***Atributos*** |
| **- **jwtProveedor : **JwtProveedor** |
| **- **userDetailsService : **UserDetailsService** |
| ***Métodos*** |
| **+ ****doFilterInternal**(HttpServletRequest, HttpServletResponse, FilterChain)** : void** |

**3.2  ****Módulo de Inventario**

| *«Entity»* **Producto** *com.agrosig.inventario.modelo.entidad* |
| --- |
| ***Atributos*** |
| **- **id : **Long** |
| **- **usuario : **Usuario** |
| **- **categoria : **Categoria** |
| **- **nombre : **String** |
| **- **descripcion : **String** |
| **- **unidadMedida : **String** |
| **- **precioCompra : **BigDecimal** |
| **- **precioVenta : **BigDecimal** |
| **- **stockActual : **int** |
| **- **stockMinimo : **int** |
| **- **activo : **boolean*** = true* |
| ***Métodos*** |
| **+ ****descontarStock**(int cantidad)** : void** |
| **+ ****aumentarStock**(int cantidad)** : void** |
| **+ ****isStockBajo**()** : boolean** |
| **+ ****isSinStock**()** : boolean** |

| *«Entity»* **Categoria** *com.agrosig.inventario.modelo.entidad* |
| --- |
| ***Atributos*** |
| **- **id : **Long** |
| **- **usuario : **Usuario** |
| **- **nombre : **String** |
| **- **descripcion : **String** |
| **- **activa : **boolean*** = true* |
| ***Métodos*** |
| **+ ****getId**()** : Long** |
| **+ ****getNombre**()** : String** |

| *«Service»* **ProductoServicioImpl** *com.agrosig.inventario.servicio* |
| --- |
| ***Atributos*** |
| **- **productoRepositorio : **ProductoRepositorio** |
| **- **usuarioRepositorio : **UsuarioRepositorio** |
| ***Métodos*** |
| **+ ****crear**(ProductoRequestDto dto, Long usuarioId)** : ProductoRespuestaDto** |
| **+ ****listar**(Long usuarioId, Pageable pageable)** : Page****<****ProductoRespuestaDto****>** |
| **+ ****buscar**(String nombre, Long usuarioId)** : List****<****ProductoRespuestaDto****>** |
| **+ ****actualizar**(Long id, ProductoRequestDto dto)** : ProductoRespuestaDto** |
| **+ ****eliminar**(Long id, Long usuarioId)** : void** |
| **+ ****verificarAlerta**(Producto producto)** : void** |

**3.3  ****Módulo de Ventas**

| *«Entity»* **Venta** *com.agrosig.ventas.modelo.entidad* |
| --- |
| ***Atributos*** |
| **- **id : **Long** |
| **- **usuario : **Usuario** |
| **- **cliente : **Cliente** |
| **- **items : **List****<****ItemVenta****>** |
| **- **total : **BigDecimal** |
| **- **tipoPago : **TipoPagoEnum** |
| **- **estado : **EstadoVentaEnum*** = ACTIVA* |
| **- **fechaVenta : **LocalDateTime** |
| **- **sincronizado : **boolean*** = true* |
| ***Métodos*** |
| **+ ****calcularTotal**()** : BigDecimal** |
| **+ ****anular**()** : void** |
| **+ ****isCredito**()** : boolean** |

| *«Entity»* **ItemVenta** *com.agrosig.ventas.modelo.entidad* |
| --- |
| ***Atributos*** |
| **- **id : **Long** |
| **- **venta : **Venta** |
| **- **producto : **Producto** |
| **- **cantidad : **int** |
| **- **precioUnitarioVenta : **BigDecimal** |
| **- **precioUnitarioCosto : **BigDecimal** |
| **- **subtotal : **BigDecimal** |
| ***Métodos*** |
| **+ ****calcularSubtotal**()** : BigDecimal** |
| **+ ****getGanancia**()** : BigDecimal** |

| *«Service»* **VentaServicioImpl** *com.agrosig.ventas.servicio* |
| --- |
| ***Atributos*** |
| **- **ventaRepositorio : **VentaRepositorio** |
| **- **productoServicio : **ProductoServicio** |
| **- **creditoServicio : **CreditoServicio** |
| **- **clienteRepositorio : **ClienteRepositorio** |
| ***Métodos*** |
| **+ ****registrarVenta**(VentaRequestDto dto, Long usuarioId)** : VentaRespuestaDto** |
| **+ ****anularVenta**(Long id, Long usuarioId)** : void** |
| **+ ****listarVentas**(Long usuarioId, Pageable p)** : Page****<****VentaRespuestaDto****>** |
| **+ ****descontarStock**(List<ItemVenta> items)** : void** |
| **+ ****revertirStock**(List<ItemVenta> items)** : void** |

**3.4  ****Módulo de Compras**

| *«Entity»* **Compra** *com.agrosig.compras.modelo.entidad* |
| --- |
| ***Atributos*** |
| **- **id : **Long** |
| **- **usuario : **Usuario** |
| **- **proveedor : **Proveedor** |
| **- **items : **List****<****ItemCompra****>** |
| **- **total : **BigDecimal** |
| **- **fechaCompra : **LocalDateTime** |
| **- **sincronizado : **boolean*** = true* |
| ***Métodos*** |
| **+ ****calcularTotal**()** : BigDecimal** |

| *«Entity»* **Proveedor** *com.agrosig.compras.modelo.entidad* |
| --- |
| ***Atributos*** |
| **- **id : **Long** |
| **- **usuario : **Usuario** |
| **- **nombre : **String** |
| **- **telefono : **String** |
| **- **productosQueSuministra : **String** |
| **- **activo : **boolean*** = true* |
| ***Métodos*** |
| **+ ****getId**()** : Long** |
| **+ ****getNombre**()** : String** |

**3.5  ****Módulo de Créditos**

| *«Entity»* **Credito** *com.agrosig.creditos.modelo.entidad* |
| --- |
| ***Atributos*** |
| **- **id : **Long** |
| **- **usuario : **Usuario** |
| **- **cliente : **Cliente** |
| **- **venta : **Venta** |
| **- **pagos : **List****<****PagoCredito****>** |
| **- **montoTotal : **BigDecimal** |
| **- **montoPagado : **BigDecimal*** = 0.00* |
| **- **saldoPendiente : **BigDecimal** |
| **- **estado : **EstadoCreditoEnum*** = PENDIENTE* |
| **- **fechaCredito : **LocalDateTime** |
| **- **fechaLimite : **LocalDate** |
| ***Métodos*** |
| **+ ****recalcularSaldo**()** : void** |
| **+ ****actualizarEstado**()** : void** |
| **+ ****isVencido**()** : boolean** |
| **+ ****isSaldado**()** : boolean** |

| *«Entity»* **Cliente** *com.agrosig.creditos.modelo.entidad* |
| --- |
| ***Atributos*** |
| **- **id : **Long** |
| **- **usuario : **Usuario** |
| **- **nombre : **String** |
| **- **telefono : **String** |
| **- **activo : **boolean*** = true* |
| **- **creditos : **List****<****Credito****>** |
| ***Métodos*** |
| **+ ****getId**()** : Long** |
| **+ ****getNombre**()** : String** |
| **+ ****tieneDeudaActiva**()** : boolean** |

| *«Entity»* **PagoCredito** *com.agrosig.creditos.modelo.entidad* |
| --- |
| ***Atributos*** |
| **- **id : **Long** |
| **- **credito : **Credito** |
| **- **monto : **BigDecimal** |
| **- **fechaPago : **LocalDateTime** |
| **- **observaciones : **String** |
| ***Métodos*** |
| **+ ****getId**()** : Long** |
| **+ ****getMonto**()** : BigDecimal** |

| *«Service»* **CreditoServicioImpl** *com.agrosig.creditos.servicio* |
| --- |
| ***Atributos*** |
| **- **creditoRepositorio : **CreditoRepositorio** |
| **- **clienteRepositorio : **ClienteRepositorio** |
| **- **pagoRepositorio : **PagoCreditoRepositorio** |
| ***Métodos*** |
| **+ ****crearDesdeVenta**(Venta venta)** : Credito** |
| **+ ****registrarPago**(Long creditoId, BigDecimal monto)** : CreditoRespuestaDto** |
| **+ ****listarActivos**(Long usuarioId)** : List****<****CreditoRespuestaDto****>** |
| **+ ****marcarVencidos**()** : void** |
| **+ ****calcularCarteraTotal**(Long usuarioId)** : BigDecimal** |

**3.6  ****Módulo Compartido**

| *«DTO»* **ApiRespuesta****<****T****>** *com.agrosig.compartido.dto* |
| --- |
| ***Atributos*** |
| **- **success : **boolean** |
| **- **mensaje : **String** |
| **- **data : **T** |
| **- **timestamp : **String** |
| ***Métodos*** |
| **+ ****ok**(T data, String msg)** : ApiRespuesta****<****T****>** |
| **+ ****error**(String msg)** : ApiRespuesta****<****T****>** |

**4.  Relaciones entre Clases**

La siguiente tabla resume todas las relaciones entre las clases del sistema, indicando el tipo de relación UML y su descripción semántica:

| **Clase origen** | **Clase destino** | **Tipo** | **Descripción** |
| --- | --- | --- | --- |
| **Usuario** | **Producto** | 1..* Composición | Un usuario posee N productos. Los productos no existen sin usuario. |
| **Usuario** | **Categoria** | 1..* Composición | Un usuario define N categorías propias. |
| **Usuario** | **Venta** | 1..* Composición | Un usuario registra N ventas. |
| **Usuario** | **Compra** | 1..* Composición | Un usuario realiza N compras. |
| **Usuario** | **Cliente** | 1..* Composición | Un usuario gestiona N clientes. |
| **Usuario** | **Credito** | 1..* Composición | Un usuario otorga N créditos. |
| **Categoria** | **Producto** | 1..* Agregación | Una categoría clasifica N productos (opcional). |
| **Venta** | **ItemVenta** | 1..* Composición | Una venta contiene N ítems. Ítems no existen sin venta. |
| **Producto** | **ItemVenta** | 1..* Asociación | Un producto aparece en N ítems de venta. |
| **Compra** | **ItemCompra** | 1..* Composición | Una compra contiene N ítems. |
| **Producto** | **ItemCompra** | 1..* Asociación | Un producto aparece en N ítems de compra. |
| **Proveedor** | **Compra** | 0..* Asociación | Un proveedor suministra N compras (opcional). |
| **Cliente** | **Venta** | 0..* Asociación | Un cliente realiza N ventas a crédito. |
| **Cliente** | **Credito** | 1..* Agregación | Un cliente tiene N créditos. |
| **Venta** | **Credito** | 0..1 Asociación | Una venta puede generar un crédito (solo si tipo=CREDITO). |
| **Credito** | **PagoCredito** | 1..* Composición | Un crédito recibe N pagos. |
| **VentaServicioImpl** | **ProductoServicioImpl** | Dependencia | VentaServicioImpl llama a ProductoServicioImpl para descontar stock. |
| **VentaServicioImpl** | **CreditoServicioImpl** | Dependencia | VentaServicioImpl llama a CreditoServicioImpl al registrar venta a crédito. |
| **AuthServicioImpl** | **JwtProveedor** | Dependencia | AuthServicioImpl usa JwtProveedor para generar el token JWT. |
| **JwtFiltro** | **JwtProveedor** | Dependencia | JwtFiltro usa JwtProveedor para validar el token en cada petición. |

**5.  Diagrama Visual**

El diagrama de clases visual fue generado en draw.io utilizando la notación UML 2.5. Incluye todas las clases especificadas en la Sección 3 con sus atributos, métodos y relaciones (líneas de composición con rombo relleno, agregación con rombo vacío, asociación con flecha simple y dependencia con línea punteada).

Próximo documento:

**Especificación de API REST  —  AgroSIG v1.0**

*AgroSIG  ·  Ingeniería de Sistemas  ·  Universidad de Córdoba  ·  2026*

