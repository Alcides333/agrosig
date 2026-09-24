**AgroSIG**  |  Roadmap de Desarrollo  |  v1.0

**AgroSIG**

Sistema de Gestión e Inventario Agropecuario

**ROADMAP DE DESARROLLO**

Plan de Desarrollo Sprint por Sprint  —  Versión 1.0

*Sprint 0 → Sprint 6  ·  Julio — Septiembre 2026*

| **Proyecto** | AgroSIG — Sistema de Gestión Agropecuaria |
| --- | --- |
| **Tipo de doc.** | Roadmap de Desarrollo — Plan de Sprints |
| **Total sprints** | 7 sprints (Sprint 0 al Sprint 6) |
| **Duración total** | ~13 semanas  (Julio — Septiembre 2026) |
| **Metodología** | Desarrollo iterativo incremental — sprints de 1-2 semanas |
| **Versión** | 1.0 |
| **Fecha** | Junio 2026 |
| **Estado** | Borrador — sujeto a ajuste según avance real |
| **Autor** | Alcides Damián Mejía Muñóz |
| **Institución** | Universidad de Córdoba  —  Semillero Innovarium |

**  ****Historial de Revisiones**

| **Versión** | **Fecha** | **Descripción** | **Autor** |
| --- | --- | --- | --- |
| 1.0 | Junio 2026 | Versión inicial — Roadmap de Desarrollo AgroSIG | A. Mejía |

**1.  Introducción**

**1.1  ****Propósito**

Este documento define el plan de desarrollo de AgroSIG organizado en sprints iterativos. Cada sprint tiene un objetivo claro, tareas específicas por área (backend y frontend) y criterios de éxito verificables. El roadmap está diseñado para un desarrollador que aprende las tecnologías en el camino — con suficiente detalle para saber exactamente qué construir en cada momento sin abrumarse.

**1.2  ****Principios del plan**

- Backend primero: cada sprint construye los endpoints del backend y los prueba en Postman antes de conectar el frontend.

- Iterativo: cada sprint agrega valor visible al producto. Al final del Sprint 3 ya tienes una app usable.

- Verificable: cada tarea tiene un criterio de éxito concreto — no avanzas al siguiente sprint si el anterior no pasa.

- Flexible: las fechas son orientativas. Si un sprint toma más tiempo, ajusta sin problema — lo importante es la calidad, no la velocidad.

- Aprendizaje integrado: el orden de los sprints está diseñado para que aprendas las tecnologías de forma progresiva.

**1.3  ****Curva de aprendizaje sugerida**

Paralelamente al desarrollo, estudia estas tecnologías en el orden que las vas a necesitar:

| **Sprint** | **Tecnología a estudiar** | **Recurso sugerido** |
| --- | --- | --- |
| **Sprint 0** | **Java 17 básico + Maven** | Curso Java en YouTube: Amigoscode o mitocode (en español) |
| **Sprint 0** | **Spring Boot introducción** | Spring Boot 3 — Documentación oficial + Amigoscode YouTube |
| **Sprint 1** | **Spring Security + JWT** | Baeldung.com — Spring Security JWT Tutorial (gratuito) |
| **Sprint 1** | **React Native + Expo** | Documentación oficial expo.dev + freeCodeCamp YouTube |
| **Sprint 2** | **Spring Data JPA + Hibernate** | Vlad Mihalcea blog + documentación Spring Data |
| **Sprint 2** | **MapStruct** | mapstruct.org — guía de 30 minutos |
| **Sprint 3** | **Transacciones @Transactional** | Baeldung — Spring @Transactional tutorial |
| **Sprint 4** | **Spring Security roles** | Baeldung — Method Security con @PreAuthorize |
| **Sprint 5** | **Generación de PDF con iText** | iText 7 Community — Getting Started |
| **Sprint 5** | **Firebase FCM** | Documentación oficial Firebase para Java |
| **Sprint 6** | **JUnit 5 + Mockito** | Baeldung — JUnit 5 + Mockito tutorial |
| **Sprint 6** | **Railway / Render deploy** | Documentación Railway.app — Deploy Spring Boot |

**2.  Línea de Tiempo**

El desarrollo de AgroSIG v1.0 se distribuye en 7 sprints con una duración total aproximada de 13 semanas:

| **Sprint** | **Nombre** | **Duración** | **Módulos / Foco** |
| --- | --- | --- | --- |
| **Sprint 0** | **Preparación del Entorno** | 1 semana | Julio 2026 — Semana 1 — Tener el entorno listo para escribir la primera línea de código |
| **Sprint 1** | **Autenticación y Estructura Base** | 2 semanas | Julio 2026 — Semanas 2 y 3 — Usuario puede registrarse, iniciar sesión y acceder al dashboard básico |
| **Sprint 2** | **Inventario y Catálogo de Productos** | 2 semanas | Julio 2026 — Semanas 4 y 5 — Usuario puede gestionar su inventario completo desde la app |
| **Sprint 3** | **Ventas y Compras** | 2 semanas | Agosto 2026 — Semanas 1 y 2 — Usuario puede registrar ventas y compras con actualización automática de stock |
| **Sprint 4** | **Créditos y Cartera** | 2 semanas | Agosto 2026 — Semanas 3 y 4 — Usuario puede gestionar fiados y llevar la cartera de clientes (plan Pro) |
| **Sprint 5** | **Reportes, Alertas y Offline** | 2 semanas | Septiembre 2026 — Semanas 1 y 2 — Sistema genera reportes PDF, envía alertas push y funciona sin conexión (plan Pro) |
| **Sprint 6** | **Pulido, Pruebas y Despliegue** | 2 semanas | Septiembre 2026 — Semanas 3 y 4 — App estable, probada, desplegada en la nube y lista para usuarios piloto |

*Al finalizar el Sprint 3 (semana 5) tendrás un MVP funcional: autenticación, inventario, ventas y compras. Los sprints 4, 5 y 6 agregan las funcionalidades Pro, los reportes y el despliegue en producción.*

**3.  Especificación Detallada por Sprint**

| **Sprint 0  —  ****Preparación del Entorno** ⏱ Duración: 1 semana     📅 Julio 2026 — Semana 1     🎯 Objetivo: Tener el entorno listo para escribir la primera línea de código |
| --- |
| **Área** | **Tareas del Sprint** | **Entregable / Criterio de éxito** |
| **Entorno Backend** | **▸ **Instalar Java 17 JDK y configurar JAVA_HOME **▸ **Instalar Maven y verificar con mvn --version **▸ **Crear proyecto Spring Boot multi-módulo en IntelliJ IDEA **▸ **Configurar pom.xml padre con los 7 módulos Maven **▸ **Instalar MySQL 8.0 y crear base de datos agrosig_db **▸ **Configurar application.properties (datasource, puerto 8080) **▸ **Verificar que el servidor arranca sin errores: mvn spring-boot:run | **✓ **Servidor Spring Boot corre en localhost:8080 **✓ **Estructura de módulos Maven creada y compilando **✓ **Base de datos agrosig_db creada en MySQL |
| **Entorno Frontend** | **▸ **Instalar Node.js LTS y npm **▸ **Instalar Expo CLI globalmente: npm install -g expo-cli **▸ **Crear proyecto React Native con Expo Router **▸ **Instalar dependencias: axios, zustand, expo-secure-store **▸ **Verificar que la app corre en Expo Go desde el celular **▸ **Configurar src/lib/axios.ts con baseURL apuntando a localhost:8080 | **✓ **App React Native corre en Expo Go sin errores **✓ **Estructura de carpetas feature-based creada **✓ **Axios configurado con baseURL del backend |
| **Control de versiones** | **▸ **Crear repositorio en GitHub: agrosig-backend y agrosig-mobile **▸ **Configurar .gitignore para Java/Maven y Node.js **▸ **Crear archivo .env.example con las variables de entorno del backend **▸ **Hacer el primer commit en ambos repositorios | **✓ **Repositorios GitHub creados con primer commit **✓ **.gitignore correcto — sin node_modules ni target/ commiteados **✓ **.env.example documentado |
| **🛠 Tecnologías: **Java 17, Maven, Spring Boot 3.3, Node.js, Expo CLI, Git, IntelliJ IDEA / VS Code ***💡 Nota: ****Este sprint no produce código de negocio. Su éxito es que todo corre sin errores antes de empezar.* |

| **Sprint 1  —  ****Autenticación y Estructura Base** ⏱ Duración: 2 semanas     📅 Julio 2026 — Semanas 2 y 3     🎯 Objetivo: Usuario puede registrarse, iniciar sesión y acceder al dashboard básico |
| --- |
| **Área** | **Tareas del Sprint** | **Entregable / Criterio de éxito** |
| **Backend — Auth** | **▸ **Crear entidad Usuario con todos sus campos y anotaciones JPA **▸ **Crear UsuarioRepositorio extendiendo JpaRepository **▸ **Implementar JwtProveedor: generarToken(), validarToken(), extraerCorreo() **▸ **Implementar JwtFiltro extendiendo OncePerRequestFilter **▸ **Configurar SecurityConfig: rutas públicas (/auth/**) y protegidas **▸ **Implementar AuthServicioImpl: registrar() con BCrypt y login() **▸ **Implementar AuthControlador: POST /api/auth/registro y /api/auth/login **▸ **Crear ApiRespuesta<T> en modulo-compartido **▸ **Crear GlobalExceptionHandler con @RestControllerAdvice **▸ **Probar con Postman: registro, login, petición protegida con token | **✓ **POST /api/auth/registro retorna token JWT (HTTP 201) **✓ **POST /api/auth/login retorna token JWT (HTTP 200) **✓ **Petición sin token a endpoint protegido retorna HTTP 401 **✓ **Contraseña almacenada como hash BCrypt en BD |
| **Backend — Dashboard básico** | **▸ **Crear endpoint GET /api/dashboard/resumen (valores en 0 inicialmente) **▸ **Verificar que el endpoint requiere autenticación JWT | **✓ **GET /api/dashboard/resumen retorna estructura con ceros (HTTP 200) |
| **Frontend — Auth** | **▸ **Crear pantalla LoginScreen con campos correo y contraseña **▸ **Crear pantalla RegisterScreen con nombre, correo y contraseña **▸ **Implementar authService.ts: llamadas a /api/auth/registro y /api/auth/login **▸ **Implementar authStore.ts con Zustand: user, token, isAuthenticated **▸ **Guardar token en expo-secure-store al login exitoso **▸ **Implementar verificación de token al abrir la app (index.tsx) **▸ **Redirigir al dashboard si hay token válido, al login si no **▸ **Implementar cerrar sesión: borrar token y limpiar store | **✓ **Usuario puede registrarse desde la app y queda autenticado **✓ **Usuario puede iniciar sesión y llegar al dashboard **✓ **Al abrir la app con sesión activa, va directo al dashboard **✓ **Al cerrar sesión, regresa al login |
| **Frontend — Dashboard** | **▸ **Crear DashboardScreen con métricas en cero **▸ **Mostrar nombre del usuario autenticado **▸ **Agregar botones de acceso rápido (Venta, Compra, Inventario) **▸ **Conectar con GET /api/dashboard/resumen | **✓ **Dashboard visible con métricas en cero **✓ **Navegación básica funcionando entre pantallas |
| **🛠 Tecnologías: **Spring Security, JWT (jjwt), BCrypt, @RestController, React Native, Expo Router, Zustand, expo-secure-store ***💡 Nota: ****Este sprint es el más importante. Sin autenticación funcionando, nada más puede probarse. Tómate el tiempo que necesites aquí.* |

| **Sprint 2  —  ****Inventario y Catálogo de Productos** ⏱ Duración: 2 semanas     📅 Julio 2026 — Semanas 4 y 5     🎯 Objetivo: Usuario puede gestionar su inventario completo desde la app |
| --- |
| **Área** | **Tareas del Sprint** | **Entregable / Criterio de éxito** |
| **Backend — Inventario** | **▸ **Crear entidades Categoria y Producto con anotaciones JPA y relaciones @ManyToOne **▸ **Crear repositorios CategoriaRepositorio y ProductoRepositorio **▸ **Crear DTOs: ProductoRequestDto, ProductoRespuestaDto, CategoriaDto **▸ **Implementar ProductoMapper con MapStruct (Entidad ↔ DTO) **▸ **Implementar ProductoServicioImpl: crear, listar, buscar, actualizar, eliminar (soft delete) **▸ **Implementar método verificarAlerta() para stock mínimo **▸ **Crear ProductoControlador con los 5 endpoints (CRUD + stock-bajo) **▸ **Agregar validaciones con @NotBlank, @DecimalMin, @Min en DTOs **▸ **Probar todos los endpoints en Postman con token JWT | **✓ **CRUD completo de productos funcionando vía Postman **✓ **GET /api/inventario/productos/stock-bajo retorna productos correctos **✓ **Soft delete: producto desaparece del listado pero persiste en BD **✓ **Aislamiento: usuario A no ve productos de usuario B |
| **Frontend — Inventario** | **▸ **Crear pantalla InventarioScreen con FlatList de productos **▸ **Mostrar estado de stock con color: verde=normal, amarillo=bajo, rojo=sin stock **▸ **Crear pantalla AgregarProductoScreen con formulario completo **▸ **Crear pantalla EditarProductoScreen con datos precargados **▸ **Implementar búsqueda en tiempo real por nombre (mínimo 2 caracteres) **▸ **Implementar filtro por categoría **▸ **Implementar productosService.ts con todas las llamadas a la API **▸ **Conectar dashboard con el contador de productos en stock bajo | **✓ **Listado de productos visible y funcional en la app **✓ **Se puede agregar, editar y eliminar productos **✓ **Búsqueda y filtro funcionando **✓ **Dashboard muestra productos en stock bajo correctamente |
| **🛠 Tecnologías: **Spring Data JPA, @Transactional, MapStruct, Bean Validation, React Native FlatList, Expo Router ***💡 Nota: ****Domina bien el patrón Controlador → Servicio → Repositorio → Entidad en este sprint. Todos los módulos siguientes siguen exactamente el mismo patrón.* |

| **Sprint 3  —  ****Ventas y Compras** ⏱ Duración: 2 semanas     📅 Agosto 2026 — Semanas 1 y 2     🎯 Objetivo: Usuario puede registrar ventas y compras con actualización automática de stock |
| --- |
| **Área** | **Tareas del Sprint** | **Entregable / Criterio de éxito** |
| **Backend — Ventas** | **▸ **Crear entidades Venta e ItemVenta con relaciones JPA **▸ **Crear TipoPagoEnum (CONTADO, CREDITO) y EstadoVentaEnum (ACTIVA, ANULADA) **▸ **Implementar VentaServicioImpl con registrarVenta() en @Transactional **▸ **Implementar lógica de descuento de stock por ítem con validación de suficiencia **▸ **Implementar copia de precios históricos en items_venta **▸ **Implementar anularVenta() con reversión de stock en @Transactional **▸ **Implementar listarVentas() con filtros por fecha y tipo de pago **▸ **Crear VentaControlador con POST /api/ventas, GET /api/ventas, GET /api/ventas/{id}, PATCH /api/ventas/{id}/anular **▸ **Probar en Postman: venta exitosa, venta con stock insuficiente (debe fallar), anulación | **✓ **POST /api/ventas crea venta y descuenta stock en una transacción **✓ **Si stock insuficiente, retorna HTTP 409 y NO modifica nada **✓ **Historial de ventas con filtros funcionando **✓ **Anulación revierte el stock correctamente |
| **Backend — Compras** | **▸ **Crear entidades Proveedor, Compra e ItemCompra **▸ **Implementar CompraServicioImpl con registrarCompra() en @Transactional **▸ **Incrementar stock y actualizar precio_compra de cada producto **▸ **Crear CRUD de proveedores **▸ **Crear CompraControlador con los endpoints necesarios | **✓ **POST /api/compras aumenta stock correctamente **✓ **CRUD de proveedores funcionando **✓ **Historial de compras filtrable |
| **Frontend — Ventas y Compras** | **▸ **Crear pantalla RegistrarVentaScreen: buscador de productos, lista de ítems, total calculado **▸ **Implementar selector de tipo de pago (contado/crédito) **▸ **Mostrar advertencia si stock insuficiente antes de confirmar **▸ **Crear pantalla HistorialVentasScreen con filtros **▸ **Crear pantalla RegistrarCompraScreen con selector de proveedor **▸ **Crear pantalla HistorialComprasScreen **▸ **Actualizar dashboard con ventas del día y del mes | **✓ **Flujo completo de registro de venta en la app (< 60 segundos) **✓ **Flujo completo de registro de compra **✓ **Dashboard actualizado con métricas reales |
| **🛠 Tecnologías: **@Transactional, transacciones Spring, FlatList, formularios multi-ítem React Native ***💡 Nota: ****La clave de este sprint es la transacción @Transactional. Si falla un ítem, debe hacer rollback de toda la venta. Practica esto bien antes de avanzar.* |

| **Sprint 4  —  ****Créditos y Cartera** ⏱ Duración: 2 semanas     📅 Agosto 2026 — Semanas 3 y 4     🎯 Objetivo: Usuario puede gestionar fiados y llevar la cartera de clientes (plan Pro) |
| --- |
| **Área** | **Tareas del Sprint** | **Entregable / Criterio de éxito** |
| **Backend — Créditos** | **▸ **Crear entidades Cliente, Credito y PagoCredito **▸ **Crear EstadoCreditoEnum (PENDIENTE, PAGADO_PARCIAL, PAGADO_TOTAL, VENCIDO) **▸ **Implementar CreditoServicioImpl con crearDesdeVenta() llamado por VentaServicioImpl **▸ **Implementar registrarPago() con recalculo de saldo y estado en @Transactional **▸ **Implementar job @Scheduled diario para marcar créditos vencidos **▸ **Proteger endpoints con @PreAuthorize verificando plan del usuario **▸ **Crear CreditoControlador con todos los endpoints del módulo **▸ **Crear CRUD de clientes | **✓ **Venta a crédito crea crédito automáticamente **✓ **Pago parcial actualiza saldo y estado correctamente **✓ **Job diario marca créditos vencidos **✓ **Endpoint rechaza plan Starter con HTTP 403 |
| **Frontend — Créditos** | **▸ **Crear pantalla CarteraScreen con listado de créditos activos **▸ **Mostrar total de cartera pendiente consolidado **▸ **Destacar créditos vencidos en rojo **▸ **Crear pantalla DetalleCreditoScreen con historial de pagos **▸ **Crear pantalla RegistrarPagoScreen con validación de monto **▸ **Integrar crédito automático en el flujo de venta a crédito **▸ **Actualizar dashboard con cartera pendiente (plan Pro) | **✓ **Cartera de créditos visible y funcional **✓ **Se puede registrar pagos parciales y totales **✓ **Dashboard muestra cartera pendiente en plan Pro |
| **🛠 Tecnologías: **@Scheduled Spring, Spring Security @PreAuthorize, React Native ***💡 Nota: ****Este módulo es solo para plan Pro. Aprende a usar @PreAuthorize('hasRole') para proteger endpoints por plan de suscripción.* |

| **Sprint 5  —  ****Reportes, Alertas y Offline** ⏱ Duración: 2 semanas     📅 Septiembre 2026 — Semanas 1 y 2     🎯 Objetivo: Sistema genera reportes PDF, envía alertas push y funciona sin conexión (plan Pro) |
| --- |
| **Área** | **Tareas del Sprint** | **Entregable / Criterio de éxito** |
| **Backend — Reportes PDF** | **▸ **Agregar dependencia iText 7 o JasperReports en pom.xml **▸ **Implementar ReporteServicioImpl: generarReporteVentas() y generarReporteInventario() **▸ **El endpoint retorna bytes del PDF con Content-Type: application/pdf **▸ **Agregar parámetros de fecha y validación de plan Pro | **✓ **GET /api/reportes/ventas descarga un PDF real **✓ **GET /api/reportes/inventario descarga PDF con stock y valorización |
| **Backend — Alertas Push** | **▸ **Configurar Firebase Admin SDK en el backend **▸ **Implementar servicio de notificaciones push con FCM **▸ **Llamar al servicio de push desde verificarAlerta() en ProductoServicioImpl **▸ **Llamar al servicio de push desde el job de créditos vencidos | **✓ **Notificación push llega al celular cuando hay stock mínimo (plan Pro) **✓ **Notificación push llega cuando un crédito vence (plan Pro) |
| **Frontend — Reportes** | **▸ **Crear pantalla ReportesScreen con selector de tipo y período **▸ **Descargar el PDF y abrirlo con expo-file-system y expo-sharing **▸ **Implementar compartir por WhatsApp con Share API de React Native | **✓ **Usuario genera PDF y puede compartirlo por WhatsApp |
| **Frontend — Offline** | **▸ **Configurar expo-sqlite para almacenamiento local **▸ **Implementar detección de conectividad con NetInfo **▸ **Crear tabla local ventas_pendientes y cola_sync en SQLite **▸ **Guardar ventas localmente cuando no hay conexión **▸ **Implementar sincronización automática al recuperar conexión **▸ **Mostrar indicador visual de modo offline | **✓ **Venta registrada en modo avión se sincroniza al recuperar señal **✓ **Indicador de offline visible en la UI **✓ **No se pierden datos durante la sincronización |
| **🛠 Tecnologías: **iText / JasperReports (PDF), Firebase FCM (push notifications), expo-sqlite, NetInfo ***💡 Nota: ****El modo offline es el más complejo de todo el proyecto. Empieza por el PDF y las notificaciones, y deja el offline para el final del sprint.* |

| **Sprint 6  —  ****Pulido, Pruebas y Despliegue** ⏱ Duración: 2 semanas     📅 Septiembre 2026 — Semanas 3 y 4     🎯 Objetivo: App estable, probada, desplegada en la nube y lista para usuarios piloto |
| --- |
| **Área** | **Tareas del Sprint** | **Entregable / Criterio de éxito** |
| **Pruebas Backend** | **▸ **Escribir pruebas unitarias con JUnit 5 + Mockito para servicios principales **▸ **Cubrir casos: venta exitosa, venta con stock insuficiente, pago de crédito **▸ **Verificar cobertura con JaCoCo: objetivo >= 70% en capa de servicio **▸ **Hacer pruebas de integración con los endpoints principales en Postman | **✓ **Cobertura de pruebas >= 70% en servicios principales **✓ **Todos los tests pasan sin errores |
| **Despliegue Backend** | **▸ **Crear cuenta en Railway o Render **▸ **Configurar variables de entorno en la plataforma (DB_URL, JWT_SECRET, etc.) **▸ **Desplegar el JAR del backend en Railway **▸ **Configurar base de datos MySQL en la nube (Railway MySQL plugin) **▸ **Verificar que todos los endpoints funcionan en la URL de producción con Postman | **✓ **Backend desplegado y accesible en URL pública **✓ **Base de datos en la nube con datos de prueba **✓ **Postman collection probada contra producción |
| **Despliegue Frontend** | **▸ **Actualizar baseURL en axios.ts con la URL de producción **▸ **Configurar Expo EAS Build para generar el APK de Android **▸ **Generar APK de prueba y distribuirlo a usuarios piloto por enlace directo **▸ **Opcional: publicar en Google Play Store (Internal Testing) | **✓ **APK instalable en Android generado **✓ **Al menos 2-3 usuarios piloto prueban la app en condiciones reales |
| **Pulido final** | **▸ **Corregir bugs reportados por usuarios piloto **▸ **Mejorar mensajes de error para que sean claros en español **▸ **Revisar UX: flujo de registro de venta en < 60 segundos **▸ **Actualizar README.md con instrucciones completas **▸ **Documentar en el repositorio la estructura del proyecto | **✓ **README.md completo con instrucciones de instalación **✓ **App estable sin crashes reportados por piloto **✓ **Flujo de venta verificado en < 60 segundos |
| **🛠 Tecnologías: **JUnit 5, Mockito, JaCoCo, Railway / Render, Expo EAS Build, Google Play Console ***💡 Nota: ****No saltes este sprint. Un producto que no está desplegado y probado no existe. Aunque sea con 2-3 usuarios piloto reales, ponlo a prueba antes de presentarlo.* |

**4.  Guía de Desarrollo — Cómo construir cada módulo**

Cada módulo del backend sigue exactamente el mismo patrón de capas. Una vez que domines este patrón en el módulo de Inventario (Sprint 2), los módulos de Ventas, Compras y Créditos son prácticamente la misma estructura con diferente lógica de negocio.

**4.1  ****Orden de construcción por módulo (backend)**

Para cada módulo nuevo, sigue siempre este orden:

| **Paso** | **Qué construir** | **Ejemplo (módulo Inventario)** |
| --- | --- | --- |
| **1** | **Entidad JPA** | Clase Producto con @Entity, @Table, @Id, @ManyToOne |
| **2** | **Repositorio** | Interface ProductoRepositorio extends JpaRepository<Producto, Long> |
| **3** | **DTOs** | ProductoRequestDto (entrada) y ProductoRespuestaDto (salida) |
| **4** | **Mapper** | ProductoMapper con @Mapper(componentModel='spring') de MapStruct |
| **5** | **Interfaz de servicio** | Interface ProductoServicio con los métodos del contrato |
| **6** | **Implementación de servicio** | ProductoServicioImpl con @Service y la lógica de negocio |
| **7** | **Controlador** | ProductoControlador con @RestController, @RequestMapping y los endpoints |
| **8** | **Prueba en Postman** | Probar cada endpoint con token JWT antes de continuar |

**4.2  ****Orden de construcción por módulo (frontend)**

Para cada módulo nuevo en el frontend, sigue este orden:

| **Paso** | **Qué construir** | **Ejemplo (módulo Inventario)** |
| --- | --- | --- |
| **1** | **Tipos TypeScript** | producto.types.ts con interfaces Producto, ProductoRequest, etc. |
| **2** | **Servicio de API** | productosService.ts con las funciones que llaman a la API REST |
| **3** | **Store Zustand (si aplica)** | productosStore.ts para estado global (lista, loading, error) |
| **4** | **Pantalla de listado** | InventarioScreen con FlatList consumiendo el servicio |
| **5** | **Pantalla de formulario** | AgregarProductoScreen con validaciones y llamada al servicio |
| **6** | **Navegación** | Agregar las rutas en Expo Router y los accesos desde dashboard |
| **7** | **Prueba en dispositivo** | Verificar flujo completo en Expo Go en Android real |

**5.  Roadmap Futuro — v2.0 y más allá**

Estas funcionalidades NO forman parte de AgroSIG v1.0 pero están identificadas para versiones futuras. La arquitectura actual fue diseñada para soportarlas sin cambios mayores:

| **Versión** | **Funcionalidad** | **Impacto arquitectónico** |
| --- | --- | --- |
| **v1.1** | **Módulo de Facturación electrónica (DIAN)** | Nuevo módulo Maven: modulo-facturacion. Sin cambios en módulos existentes. |
| **v1.1** | **Rol CLIENTE en el sistema** | Agregar campo rol en tabla usuarios. Nuevos endpoints /api/catalogo/**. Sin romper endpoints existentes. |
| **v1.2** | **App para iOS (iPhone)** | Expo ya genera builds para iOS. Solo requiere cuenta Apple Developer ($99/año). |
| **v1.2** | **Notificaciones por WhatsApp (Twilio/Meta API)** | Nuevo servicio NotificacionWhatsAppService. Complementa (no reemplaza) FCM. |
| **v2.0** | **Catálogo público por negocio (marketplace)** | Nueva tabla negocio con slug público. Nuevas rutas /catalogo/{slug}. Clientes pueden ver productos de múltiples negocios. |
| **v2.0** | **Migración a microservicios** | Cada módulo Maven ya tiene sus capas independientes. Extracción gradual posible módulo por módulo. |
| **v2.0** | **Panel web de administración** | Nueva app Next.js que consume la misma API REST. El backend no cambia. |
| **v2.1** | **Inteligencia artificial: predicción de demanda** | Nuevo servicio Python (FastAPI) conectado vía API. Analiza historial de ventas para sugerir recompras. |

Suite de documentación AgroSIG — Completada

**10 documentos de Ingeniería de Software**

| **#** | **Documento** | **Archivo** |
| --- | --- | --- |
| **1** | **Especificación de Requisitos Funcionales (SRS)** | AgroSIG_SRS_Requisitos_Funcionales_v1.docx |
| **2** | **Especificación de Requisitos No Funcionales (RNF)** | AgroSIG_RNF_Requisitos_No_Funcionales_v1.docx |
| **3** | **Arquitectura General del Sistema** | AgroSIG_Arquitectura_General_v1.docx |
| **4** | **Modelo de Datos — Esquema de Base de Datos** | AgroSIG_Modelo_Datos_v1.docx |
| **5** | **Historias de Usuario** | AgroSIG_Historias_Usuario_v1.docx |
| **6** | **Especificación de Casos de Uso** | AgroSIG_Casos_de_Uso_v1.docx |
| **7** | **Diagramas de Flujo** | AgroSIG_Diagramas_Flujo_v1.docx |
| **8** | **Diagrama de Clases UML** | AgroSIG_Diagrama_Clases_v1.docx |
| **9** | **Especificación de API REST** | AgroSIG_API_REST_v1.docx |
| **10** | **Roadmap de Desarrollo** | AgroSIG_Roadmap_v1.docx |

*AgroSIG  ·  Ingeniería de Sistemas  ·  Universidad de Córdoba  ·  2026*

