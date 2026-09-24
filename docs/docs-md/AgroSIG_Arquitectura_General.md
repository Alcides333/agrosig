**AgroSIG**  |  Arquitectura General del Sistema  |  v1.0

**AgroSIG**

Sistema de Gestión e Inventario Agropecuario

**ARQUITECTURA GENERAL DEL SISTEMA**

Documento de Diseño Arquitectónico  —  Versión 1.0

Monolito Modular  ·  REST API  ·  React Native  ·  Spring Boot

| **Proyecto** | AgroSIG — Sistema de Gestión Agropecuaria |
| --- | --- |
| **Tipo de doc.** | Documento de Arquitectura General |
| **Patrón arq.** | Monolito Modular + Cliente Móvil |
| **Versión** | 1.0 |
| **Fecha** | Junio 2026 |
| **Estado** | Borrador en revisión |
| **Autor** | Alcides Damián Mejía Muñóz |
| **Programa** | Ingeniería de Sistemas |
| **Institución** | Universidad de Córdoba  —  Semillero Innovarium |

**  ****Historial de Revisiones**

| **Versión** | **Fecha** | **Descripción** | **Autor** |
| --- | --- | --- | --- |
| 1.0 | Junio 2026 | Versión inicial — Arquitectura General AgroSIG | A. Mejía |

**1.  Introducción**

**1.1  ****Propósito**

Este documento describe la arquitectura general del sistema AgroSIG: las decisiones de diseño de alto nivel, los componentes que forman el sistema, sus responsabilidades, las tecnologías elegidas y la forma en que se comunican entre sí. Sirve como referencia técnica para el desarrollo, las pruebas y el despliegue del sistema.

**1.2  ****Alcance**

La arquitectura descrita cubre la totalidad del sistema AgroSIG v1.0, compuesto por:

- Una aplicación móvil (cliente) desarrollada en React Native / Expo.

- Un backend REST desarrollado en Spring Boot con arquitectura de monolito modular Maven.

- Una base de datos relacional MySQL gestionada por el backend.

- Un almacenamiento local SQLite en el dispositivo móvil para operación offline.

- Un sistema de autenticación stateless basado en JWT.

**1.3  ****Relación con otros documentos**

- AgroSIG_SRS_Requisitos_Funcionales_v1.docx — define qué hace el sistema.

- AgroSIG_RNF_Requisitos_No_Funcionales_v1.docx — define los atributos de calidad.

- AgroSIG_Modelo_Datos_v1.docx — define el esquema de base de datos (próximo documento).

- AgroSIG_Historias_Usuario_v1.docx — define las historias de usuario (próximo documento).

**2.  Visión General de la Arquitectura**

**2.1  ****Patrón arquitectónico**

AgroSIG adopta un patrón de Monolito Modular para el backend, combinado con un cliente móvil desacoplado. Este patrón fue seleccionado deliberadamente frente a alternativas como microservicios, por las siguientes razones:

| **Criterio** | **Monolito Modular ✅** | **Microservicios ❌** |
| --- | --- | --- |
| Complejidad operacional | Baja — un solo proceso para desplegar | Alta — orquestación, redes, service discovery |
| Adecuación al equipo | Ideal para equipo de 1 desarrollador | Requiere equipo y DevOps maduros |
| Tiempo de desarrollo | Rápido — sin overhead de comunicación inter-servicio | Lento — contratos entre servicios, latencia de red |
| Organización del código | Módulos Maven independientes con capas propias | Repositorios separados por servicio |
| Escalabilidad futura | Migración incremental posible por módulo | Escalabilidad desde el inicio |
| Adecuación al MVP | Alta — ideal para validar el producto | Baja — sobre-ingeniería para esta etapa |

La modularización interna garantiza que, si en el futuro se requiere migrar a microservicios, cada módulo Maven tiene sus propias capas y puede extraerse con cambios mínimos.

**2.2  ****Vista de alto nivel**

El sistema se divide en tres grandes capas:

| **Capa** | **Componente** | **Tecnología** | **Responsabilidad** |
| --- | --- | --- | --- |
| **Presentación** | App Móvil | React Native / Expo / TypeScript | UI, navegación, estado local, modo offline |
| **Lógica de negocio** | Backend REST | Spring Boot 3.3 / Java 17 / Maven | Procesamiento, reglas de negocio, API REST |
| **Persistencia** | Base de datos | MySQL 8.0 | Almacenamiento persistente en la nube |
| **Persistencia local** | SQLite | expo-sqlite | Almacenamiento offline en el dispositivo |
| **Autenticación** | JWT | Spring Security + jwt | Seguridad stateless sin sesiones en servidor |

**3.  Backend — Monolito Modular Spring Boot**

**3.1  ****Estructura de módulos Maven**

El backend está organizado como un proyecto Maven multi-módulo. Cada dominio de negocio tiene su propio módulo con capas independientes. Los módulos no se importan entre sí directamente — se comunican a través del módulo compartido o mediante llamadas internas dentro del mismo proceso JVM.

| **Módulo Maven** | **Paquete base** | **Responsabilidad principal** |
| --- | --- | --- |
| modulo-app | com.agrosig | Entry point — AgroSigApplication.java, configuración global |
| modulo-compartido | com.agrosig.compartido | DTOs comunes, excepciones globales, ApiRespuesta, CorsConfig |
| modulo-seguridad | com.agrosig.seguridad | Spring Security, JWT (proveedor + filtro), configuración de autenticación |
| modulo-usuarios | com.agrosig.usuarios | Registro, login, entidad Usuario, AuthControlador |
| modulo-inventario | com.agrosig.inventario | CRUD productos, control de stock, alertas de nivel mínimo |
| modulo-ventas | com.agrosig.ventas | Registro de ventas, ítems, tipo de pago, descuento de stock |
| modulo-compras | com.agrosig.compras | Registro de compras, proveedores, aumento de stock |
| modulo-creditos | com.agrosig.creditos | Cartera de fiados, pagos parciales, estados automáticos |
| modulo-reportes | com.agrosig.reportes | Generación de reportes PDF con JasperReports o iText |

**3.2  ****Capas internas de cada módulo**

Cada módulo de negocio sigue la misma estructura en capas, aplicando el patrón Controlador → Servicio → Repositorio → Entidad:

| **Capa** | **Paquete** | **Responsabilidad** |
| --- | --- | --- |
| Controlador | controlador/ | Recibe peticiones HTTP, valida entrada, delega al servicio, retorna ApiRespuesta |
| Servicio (interfaz) | servicio/XxxServicio.java | Define el contrato de negocio — desacopla controlador de implementación |
| Servicio (impl) | servicio/XxxServicioImpl.java | Implementa la lógica de negocio, orquesta repositorios, lanza excepciones |
| Repositorio | repositorio/ | Interfaz JPA que extiende JpaRepository — acceso a MySQL |
| Entidad | modelo/entidad/ | Clase JPA mapeada a tabla de base de datos (@Entity, @Table) |
| DTO Request | modelo/dto/XxxRequestDto | Datos que llegan desde el cliente — validados con Bean Validation |
| DTO Response | modelo/dto/XxxRespuestaDto | Datos que se retornan al cliente — nunca la entidad directa |
| Mapper | mapper/XxxMapper.java | Convierte entre Entidad ↔ DTO usando MapStruct |

**3.3  ****Módulo compartido**

El módulo modulo-compartido contiene todos los elementos transversales que usan los demás módulos:

- ApiRespuesta<T>: envoltura genérica estándar para todas las respuestas REST del sistema.

- GlobalExceptionHandler: captura excepciones de negocio y las convierte en respuestas HTTP estructuradas.

- NegocioException: excepción de runtime para reglas de negocio violadas (ej. stock insuficiente).

- RecursoNoEncontradoException: lanzada cuando una entidad solicitada no existe (HTTP 404).

- CorsConfig: configuración de CORS para permitir peticiones desde la app móvil.

**3.4  ****Seguridad y autenticación**

El módulo modulo-seguridad implementa autenticación JWT stateless mediante Spring Security:

| **Flujo de autenticación JWT** |
| --- |
| **1. Registro** | POST /api/auth/registro → valida datos, hashea contraseña con BCrypt (strength 10), guarda Usuario en BD. |
| **2. Login** | POST /api/auth/login → valida credenciales, emite token JWT firmado con clave secreta, expiración 24h. |
| **3. Petición auth.** | Cliente envía Authorization: Bearer <token> en cada request. |
| **4. Filtro JWT** | JwtFiltro intercepta cada petición, valida el token, extrae el usuario y lo inyecta en el SecurityContext. |
| **5. Protección** | SecurityConfig protege todos los endpoints excepto /api/auth/registro y /api/auth/login. |
| **6. Expiración** | Token expirado → HTTP 401. El cliente redirige al login. No hay refresh token en v1.0. |

**3.5  ****Formato de respuesta estándar**

Todas las respuestas del backend siguen la misma estructura mediante ApiRespuesta<T>:

| **Campo** | **Tipo** | **Descripción** |
| --- | --- | --- |
| **success** | boolean | true si la operación fue exitosa, false si ocurrió un error |
| **mensaje** | String | Mensaje descriptivo para el cliente (en español) |
| **data** | T (genérico) | Payload de la respuesta — null en caso de error |
| **timestamp** | String | Fecha y hora ISO 8601 de la respuesta |

**4.  Frontend — Aplicación Móvil React Native**

**4.1  ****Tecnologías y versiones**

| **Tecnología** | **Versión** | **Rol en el sistema** |
| --- | --- | --- |
| React Native | 0.74.5 | Framework base para la app móvil multiplataforma |
| Expo | ~51 | Plataforma de desarrollo y build — simplifica configuración nativa |
| TypeScript | 5.x | Tipado estático — reduce errores en tiempo de desarrollo |
| Expo Router | 3.x | Navegación basada en sistema de archivos (similar a Next.js) |
| Zustand | 4.x | Gestión de estado global — autenticación y datos de sesión |
| Axios | 1.x | Cliente HTTP — interceptor Bearer token automático |
| expo-secure-store | — | Almacenamiento seguro del JWT en el keychain del dispositivo |
| expo-sqlite | — | Base de datos SQLite local para operación offline |

**4.2  ****Estructura de carpetas**

La app sigue una arquitectura feature-based: cada módulo de negocio tiene su propia carpeta con servicios, tipos y stores, evitando dependencias cruzadas entre features.

| **Carpeta** | **Contenido** | **Propósito** |
| --- | --- | --- |
| app/ | Rutas Expo Router (_layout.tsx, index.tsx, (auth)/, (app)/) | Define la estructura de navegación de la app |
| src/features/auth/ | authService.ts, authStore.ts, auth.types.ts | Lógica de autenticación — login, token, sesión |
| src/features/productos/ | productosService.ts, producto.types.ts | Comunicación con API de inventario |
| src/features/ventas/ | ventasService.ts, venta.types.ts | Comunicación con API de ventas |
| src/features/compras/ | comprasService.ts, compra.types.ts | Comunicación con API de compras |
| src/features/creditos/ | creditosService.ts, credito.types.ts | Comunicación con API de créditos |
| src/features/reportes/ | reportesService.ts, reporte.types.ts | Solicitud y descarga de PDFs |
| src/components/ui/ | AppButton, AppCard, AppInput, CurrencyText, LoadingOverlay | Componentes reutilizables del sistema de diseño |
| src/constants/theme.ts | Colores, tipografía, spacing | Sistema de diseño centralizado — verde #1B4332 |
| src/lib/axios.ts | Instancia Axios con interceptor JWT | Adjunta el Bearer token en cada petición automáticamente |
| src/lib/storage.ts | Wrapper de expo-secure-store | Abstrae el acceso al token de forma segura |

**4.3  ****Flujo de navegación**

La navegación usa Expo Router con grupos de rutas protegidas. El flujo general es:

| **Flujo de navegación principal** |
| --- |
| **Inicio (index.tsx)** | Verifica si existe token válido en expo-secure-store. |
| **Sin token** | Redirige a (auth)/login.tsx — pantalla de login o registro. |
| **Login exitoso** | Guarda token, actualiza authStore (isAuthenticated=true), redirige a (app)/dashboard.tsx. |
| **Dashboard** | Pantalla principal con métricas, accesos directos y alertas activas. |
| **Inventario** | (app)/inventario.tsx — listado y búsqueda de productos. |
| **Registrar venta** | (app)/venta/registrar.tsx — formulario multi-producto con tipo de pago. |
| **Registrar compra** | (app)/compra/registrar.tsx — formulario con proveedor y productos. |
| **Reportes** | (app)/reportes/index.tsx — generación y compartición de PDFs. |
| **Token expirado** | Interceptor Axios detecta HTTP 401 y redirige automáticamente al login. |

**5.  Comunicación entre Componentes**

**5.1  ****Protocolo de comunicación**

La app móvil y el backend se comunican exclusivamente mediante HTTP/HTTPS con REST. No existe comunicación directa entre la app y la base de datos — toda petición pasa por el backend.

| **Aspecto** | **Decisión** | **Justificación** |
| --- | --- | --- |
| Protocolo | HTTPS / TLS 1.2+ | Cifrado obligatorio — datos financieros sensibles |
| Formato | JSON (application/json) | Estándar REST — compatible con Axios y Spring |
| Autenticación | JWT en header Authorization: Bearer | Stateless — no requiere sesión en servidor |
| Versión de API | Prefijo /api/ (sin versión en v1.0) | Se añadirá /api/v1/ si hay ruptura de contrato |
| Manejo de errores | ApiRespuesta con success:false y mensaje | Errores consistentes y legibles para el cliente |
| Tiempo de espera | Timeout de 10 s en Axios | Evita bloqueo en conexiones lentas rurales |
| Reconexión | Interceptor detecta error de red y activa modo offline | Transición transparente sin perder datos |

**5.2  ****Modo offline y sincronización**

Cuando no hay conexión, la app opera sobre SQLite local. Al detectar reconexión, un proceso en segundo plano sincroniza los registros pendientes con el backend:

| **Flujo de sincronización offline** |
| --- |
| **1. Detección offline** | NetInfo detecta pérdida de conexión → app activa modo offline (indicador visual). |
| **2. Operación local** | Ventas, compras e inventario se escriben en SQLite con estado='pendiente'. |
| **3. Detección reconexión** | NetInfo detecta conexión restablecida → dispara proceso de sincronización. |
| **4. Cola de sincronización** | Se recuperan todos los registros con estado='pendiente' ordenados por timestamp. |
| **5. Envío al backend** | Cada registro se envía al endpoint correspondiente; en éxito se marca como estado='sincronizado'. |
| **6. Resolución de conflictos** | Si el backend retorna conflicto (registro ya existe), se prioriza el timestamp más reciente. |
| **7. Confirmación** | Al terminar la sincronización, el indicador offline desaparece y la UI se actualiza. |

**6.  Persistencia y Base de Datos**

**6.1  ****Base de datos principal — MySQL**

El backend utiliza MySQL 8.0 como motor de base de datos relacional. Spring Data JPA con Hibernate gestiona el mapeo objeto-relacional. Las entidades JPA definen el esquema y se mapean a las tablas correspondientes.

| **Parámetro** | **Valor** |
| --- | --- |
| Motor | MySQL 8.0 |
| ORM | Hibernate 6.x (vía Spring Data JPA) |
| Puerto | 3306 (configurable por variable de entorno) |
| Nomenclatura | snake_case para tablas y columnas (ej. precio_compra, fecha_venta) |
| Estrategia de ID | GenerationType.IDENTITY — autoincremento en MySQL |
| Charset | utf8mb4 — soporte completo de caracteres Unicode y emojis |
| Zona horaria | America/Bogota (UTC-5) configurada en application.properties |

**6.2  ****Tablas principales (preview)**

El esquema completo se detalla en el documento Modelo de Datos. Las tablas principales son:

| **Tabla** | **Módulo** | **Descripción** |
| --- | --- | --- |
| usuarios | modulo-usuarios | Cuentas de usuario — credenciales y datos del negocio |
| productos | modulo-inventario | Catálogo de productos con precios y control de stock |
| ventas | modulo-ventas | Cabecera de cada venta — fecha, total, tipo de pago |
| items_venta | modulo-ventas | Líneas de detalle de cada venta (producto, cantidad, precio) |
| compras | modulo-compras | Cabecera de cada compra — fecha, proveedor, total |
| items_compra | modulo-compras | Líneas de detalle de cada compra |
| proveedores | modulo-compras | Datos de contacto de proveedores |
| clientes | modulo-creditos | Datos de clientes con crédito activo |
| creditos | modulo-creditos | Registro de fiados — monto, estado, fecha vencimiento |
| pagos_credito | modulo-creditos | Historial de pagos parciales o totales de cada crédito |

**6.3  ****Almacenamiento local — SQLite**

La app móvil mantiene una copia local de los datos necesarios para operación offline usando expo-sqlite. Solo se persisten localmente los datos operativos (ventas, compras, inventario), no configuraciones de seguridad ni tokens.

| **Tabla local** | **Estado sincronización** | **Descripción** |
| --- | --- | --- |
| productos_local | Solo lectura (sincronizada desde BD) | Caché del inventario para consulta offline |
| ventas_pendientes | pendiente / sincronizado | Ventas registradas sin conexión |
| compras_pendientes | pendiente / sincronizado | Compras registradas sin conexión |
| cola_sync | pendiente / enviado / error | Registro de operaciones pendientes de sincronizar |

**7.  Despliegue e Infraestructura**

**7.1  ****Entornos**

| **Entorno** | **Backend** | **Base de datos** | **App móvil** | **Propósito** |
| --- | --- | --- | --- | --- |
| **Desarrollo** | localhost:8080 | MySQL local / Docker | Expo Go (escaneo QR) | Desarrollo y pruebas locales |
| **Staging** | Railway / Render (free tier) | MySQL en la nube (Railway) | Expo Go con IP del servidor | Validación con usuarios piloto |
| **Producción** | Railway / Render (paid) | MySQL en la nube (managed) | APK / Google Play Store | Lanzamiento oficial |

**7.2  ****Variables de entorno del backend**

El backend se configura exclusivamente mediante variables de entorno, sin valores hardcodeados en el código fuente:

| **Variable** | **Descripción** | **Ejemplo** |
| --- | --- | --- |
| DB_URL | URL de conexión JDBC a MySQL | jdbc:mysql://host:3306/agrosig_db |
| DB_USERNAME | Usuario de la base de datos | agrosig_user |
| DB_PASSWORD | Contraseña de la base de datos | [secreto] |
| JWT_SECRET | Clave secreta para firmar los tokens JWT | [min. 256 bits, base64] |
| JWT_EXPIRATION | Tiempo de expiración del JWT en ms | 86400000 (24h) |
| SERVER_PORT | Puerto del servidor HTTP | 8080 |
| CORS_ALLOWED_ORIGINS | Orígenes permitidos para CORS | http://localhost:8081,exp://... |

**7.3  ****Consideraciones de despliegue**

- El backend es stateless (no guarda estado en memoria), lo que permite escalado horizontal sin configuración adicional.

- Las migraciones de esquema de base de datos se gestionan con Flyway para garantizar reproducibilidad entre entornos.

- El APK de producción debe estar firmado con un keystore guardado de forma segura fuera del repositorio.

- Las variables de entorno nunca deben commitearse al repositorio — usar .env.example como referencia.

**8.  Decisiones Arquitectónicas Clave**

Esta sección documenta las decisiones de diseño más importantes, con su justificación. Sirve como referencia para entender por qué el sistema está construido de esta manera.

| **ID** | **Decisión** | **Alternativa descartada** | **Justificación** |
| --- | --- | --- | --- |
| **DA-01** | Monolito modular en lugar de microservicios | Microservicios | Un solo desarrollador, MVP en 3-6 meses. Los microservicios añaden complejidad operacional innecesaria en esta etapa. |
| **DA-02** | React Native + Expo en lugar de app nativa | Swift/Kotlin nativo | Curva de aprendizaje más corta, código compartido iOS/Android, Expo simplifica builds y OTA updates. |
| **DA-03** | JWT stateless en lugar de sesiones en servidor | Spring Session + Redis | No requiere infraestructura adicional (Redis). Compatible con escalado horizontal sin configuración extra. |
| **DA-04** | MySQL en lugar de PostgreSQL | PostgreSQL | Familiaridad del equipo, amplio soporte en proveedores de hosting gratuitos (Railway), documentación abundante en español. |
| **DA-05** | Zustand en lugar de Redux | Redux Toolkit | API más simple, menos boilerplate, suficiente para el estado que maneja AgroSIG en v1.0. |
| **DA-06** | MapStruct para mapeo Entidad↔DTO | Conversión manual | Elimina código repetitivo, reduce errores de copiar/pegar campos, genera código en tiempo de compilación (sin reflexión en runtime). |
| **DA-07** | Módulos Maven sin dependencia cruzada entre módulos de negocio | Módulos que se importan entre sí | Garantiza bajo acoplamiento y facilita la extracción futura de un módulo como microservicio independiente. |

Próximo documento:

**Modelo de Datos  —  Diagrama E-R y Esquema de Base de Datos**

*AgroSIG  ·  Ingeniería de Sistemas  ·  Universidad de Córdoba  ·  2026*

