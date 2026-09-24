**AgroSIG**  |  Requisitos No Funcionales (RNF)  |  IEEE 830 / ISO 25010

**AgroSIG**

Sistema de Gestión e Inventario Agropecuario

**REQUISITOS NO FUNCIONALES**

Atributos de Calidad del Sistema  —  Versión 1.0

Basado en IEEE 830-1998  y  ISO/IEC 25010:2011 (SQuaRE)

| **Proyecto** | AgroSIG — Sistema de Gestión Agropecuaria |
| --- | --- |
| **Tipo de doc.** | Especificación de Requisitos No Funcionales |
| **Versión** | 1.0 |
| **Fecha** | Junio 2026 |
| **Estado** | Borrador en revisión |
| **Autor** | Alcides Damián Mejía Muñóz |
| **Programa** | Ingeniería de Sistemas |
| **Institución** | Universidad de Córdoba |
| **Semillero** | Innovarium — Facultad de Ingenierías |
| **Estándar** | IEEE 830-1998 / ISO/IEC 25010:2011 (SQuaRE) |

**  ****Historial de Revisiones**

| **Versión** | **Fecha** | **Descripción** | **Autor** |
| --- | --- | --- | --- |
| 1.0 | Junio 2026 | Versión inicial del documento — RNF AgroSIG | A. Mejía |

**1.  Introducción**

**1.1  ****Propósito**

Este documento especifica los Requisitos No Funcionales (RNF) del sistema AgroSIG. Complementa la Especificación de Requisitos Funcionales (SRS v1.0) y define los atributos de calidad que el sistema debe cumplir: rendimiento, seguridad, usabilidad, disponibilidad, escalabilidad, mantenibilidad, portabilidad y compatibilidad.

Los RNF establecen restricciones sobre cómo el sistema debe operar, no qué debe hacer. Cada requisito incluye un criterio de verificación concreto y medible, alineado con las prácticas del estándar ISO/IEC 25010:2011 (modelo de calidad SQuaRE).

**1.2  ****Estándares aplicados**

- IEEE 830-1998: Recommended Practice for Software Requirements Specifications — estructura y formato del documento.

- ISO/IEC 25010:2011 (SQuaRE): Modelo de calidad del producto de software — categorías de atributos de calidad.

- OWASP Top 10: Referencia para los requisitos de seguridad de aplicaciones web y móviles.

**1.3  ****Relación con otros documentos**

Este documento debe leerse en conjunto con:

- AgroSIG_SRS_Requisitos_Funcionales_v1.docx — define qué hace el sistema.

- AgroSIG_Arquitectura_General.docx — define cómo está estructurado el sistema (próximo documento).

- AgroSIG_Modelo_Datos.docx — define el esquema de base de datos (próximo documento).

**1.4  ****Convenciones**

Los identificadores siguen el formato RNF-CAT-NN, donde CAT es el código de la categoría de calidad y NN el número secuencial. Cada requisito incluye un criterio de verificación que define cómo se comprobará su cumplimiento durante las pruebas del sistema.

**2.  Categorías de Calidad**

Los requisitos no funcionales de AgroSIG se organizan en 8 categorías, derivadas del modelo de calidad ISO/IEC 25010:2011:

| **Código** | **Categoría** | **Descripción** |
| --- | --- | --- |
| **RNF-REN** | **Rendimiento** | Tiempos de respuesta, throughput y uso de recursos. |
| **RNF-SEG** | **Seguridad** | Protección de datos, autenticación y comunicaciones cifradas. |
| **RNF-USA** | **Usabilidad** | Facilidad de uso para usuarios sin experiencia técnica. |
| **RNF-DIS** | **Disponibilidad** | Uptime del servicio y operación offline confiable. |
| **RNF-ESC** | **Escalabilidad** | Capacidad de crecer en usuarios y datos sin rediseño. |
| **RNF-MAN** | **Mantenibilidad** | Facilidad de modificar, probar y documentar el código. |
| **RNF-POR** | **Portabilidad** | Capacidad de ejecutarse en diferentes entornos y dispositivos. |
| **RNF-COM** | **Compatibilidad** | Interoperabilidad con estándares y plataformas externas. |

	

**3.  Especificación de Requisitos No Funcionales**

A continuación se presentan todos los requisitos no funcionales del sistema, organizados por categoría de calidad. La columna Criterio de Verificación indica cómo se comprobará el cumplimiento de cada requisito durante las fases de prueba e integración.

**3.1  ****Rendimiento**

Define los tiempos de respuesta, la capacidad de carga y el comportamiento del sistema bajo condiciones de uso esperadas.

| **ID** | **Descripción** | **Categoría** | **Criterio de Verificación** |
| --- | --- | --- | --- |
| **RNF-REN-01** | El sistema debe responder a cualquier operación del usuario (consulta, registro, navegación) en un tiempo máximo de 2 segundos bajo condiciones normales de red. | **Rendimiento** | Prueba de carga: 95% de peticiones < 2 s con 50 usuarios concurrentes. |
| **RNF-REN-02** | El backend debe soportar al menos 100 peticiones por segundo sin degradación perceptible del servicio. | **Rendimiento** | JMeter / k6: throughput >= 100 req/s con tiempo de respuesta < 2 s. |
| **RNF-REN-03** | La sincronización offline no debe bloquear la interfaz de usuario; debe ejecutarse en segundo plano sin interrumpir la operación normal de la app. | **Rendimiento** | Inspección manual y prueba: UI responde durante sincronización activa. |
| **RNF-REN-04** | El tiempo de inicio (cold start) de la aplicación móvil no debe superar 3 segundos en un dispositivo de gama media (2 GB RAM, Android 8.0+). | **Rendimiento** | Medición con Expo DevTools en dispositivo de referencia: inicio < 3 s. |
| **RNF-REN-05** | La generación de un reporte PDF no debe tardar más de 5 segundos para conjuntos de datos de hasta 500 registros. | **Rendimiento** | Prueba con dataset de 500 registros: generación < 5 s. |

**3.2  ****Seguridad**

Define los mecanismos de protección de datos, autenticación, autorización y comunicaciones cifradas del sistema.

| **ID** | **Descripción** | **Categoría** | **Criterio de Verificación** |
| --- | --- | --- | --- |
| **RNF-SEG-01** | Todas las comunicaciones entre la app móvil y el backend deben estar cifradas mediante HTTPS / TLS 1.2 o superior. | **Seguridad** | Inspección de certificado y configuración del servidor; no debe aceptar HTTP plano. |
| **RNF-SEG-02** | Las contraseñas de usuarios deben almacenarse en la base de datos usando hashing con BCrypt (factor de coste mínimo 10); nunca en texto plano. | **Seguridad** | Revisión de código: uso de BCryptPasswordEncoder con strength >= 10. |
| **RNF-SEG-03** | Los tokens JWT deben tener una expiración máxima de 24 horas y el sistema debe rechazar tokens expirados o con firma inválida. | **Seguridad** | Prueba: token expirado o alterado devuelve HTTP 401. |
| **RNF-SEG-04** | El sistema debe proteger los endpoints del backend con validación de token en cada petición; no debe existir ningún endpoint funcional sin autenticación excepto /auth/registro y /auth/login. | **Seguridad** | Revisión de SecurityConfig; prueba de acceso sin token a endpoints protegidos devuelve HTTP 401/403. |
| **RNF-SEG-05** | Los datos sensibles almacenados localmente en el dispositivo (token de sesión) deben guardarse en expo-secure-store, no en AsyncStorage ni localStorage. | **Seguridad** | Revisión de código: uso exclusivo de SecureStore para tokens. |
| **RNF-SEG-06** | El sistema debe validar y sanitizar todos los datos de entrada en el backend para prevenir inyección SQL y ataques XSS. | **Seguridad** | Revisión de código con Spring Validation; pruebas de inyección en endpoints. |

**3.3  ****Usabilidad**

Define los criterios de facilidad de uso, adaptados al perfil del tendero rural colombiano sin conocimientos técnicos.

| **ID** | **Descripción** | **Categoría** | **Criterio de Verificación** |
| --- | --- | --- | --- |
| **RNF-USA-01** | Un usuario sin experiencia previa con la app debe ser capaz de registrar una venta por primera vez en menos de 60 segundos, sin asistencia externa. | **Usabilidad** | Test de usabilidad con 3 usuarios del perfil objetivo; todos completan la tarea en < 60 s. |
| **RNF-USA-02** | La interfaz debe usar lenguaje simple y cotidiano (sin jerga técnica), adaptado al vocabulario del tendero rural colombiano. | **Usabilidad** | Revisión de UX con usuarios objetivo; ningún término técnico sin explicación. |
| **RNF-USA-03** | Todos los elementos interactivos (botones, campos) deben tener un tamaño mínimo de 44x44 dp para facilitar el uso en pantallas táctiles pequeñas. | **Usabilidad** | Inspección de estilos: ningún componente interactivo menor a 44x44 dp. |
| **RNF-USA-04** | El sistema debe mostrar mensajes de error claros y accionables cuando una operación falla; nunca debe mostrar trazas técnicas (stack traces) al usuario. | **Usabilidad** | Prueba de errores forzados: mensajes en español, sin código técnico visible. |
| **RNF-USA-05** | La app debe funcionar correctamente en modo oscuro y en modo claro, respetando la preferencia del sistema operativo del usuario. | **Usabilidad** | Inspección visual en ambos modos en dispositivo Android de referencia. |
| **RNF-USA-06** | El flujo principal (login → dashboard → registrar venta) debe completarse en máximo 4 pantallas y sin menús anidados de más de 2 niveles. | **Usabilidad** | Revisión de navegación con Expo Router: conteo de pantallas y niveles. |

**3.4  ****Disponibilidad**

Define el nivel de uptime requerido, el comportamiento offline y la capacidad de recuperación ante fallos del servicio.

| **ID** | **Descripción** | **Categoría** | **Criterio de Verificación** |
| --- | --- | --- | --- |
| **RNF-DIS-01** | El backend debe tener una disponibilidad mínima del 99% mensual, equivalente a menos de 7.2 horas de caída al mes. | **Disponibilidad** | Monitoreo con UptimeRobot u equivalente; reporte mensual de uptime >= 99%. |
| **RNF-DIS-02** | La aplicación móvil debe funcionar completamente en modo offline para las operaciones de registro de ventas, compras e inventario, sin requerir conexión al backend. | **Disponibilidad** | Prueba con modo avión activo: ventas, compras e inventario operan con normalidad. |
| **RNF-DIS-03** | El sistema debe recuperarse automáticamente de una caída del backend sin pérdida de datos generados en modo offline. | **Disponibilidad** | Prueba: registros offline creados durante caída se sincronizan al restablecer conexión. |

**3.5  ****Escalabilidad**

Define los requisitos para que el sistema pueda crecer en usuarios, negocios y volumen de datos sin necesidad de rediseño arquitectónico.

| **ID** | **Descripción** | **Categoría** | **Criterio de Verificación** |
| --- | --- | --- | --- |
| **RNF-ESC-01** | La arquitectura del backend debe permitir escalar horizontalmente (múltiples instancias) sin cambios en el código de negocio. | **Escalabilidad** | Revisión de arquitectura: backend stateless, sesión en JWT (no en memoria del servidor). |
| **RNF-ESC-02** | La base de datos debe soportar el crecimiento del volumen de datos durante al menos 2 años sin necesidad de refactorización del esquema. | **Escalabilidad** | Análisis del modelo de datos: índices correctos en tablas de ventas, inventario y créditos. |
| **RNF-ESC-03** | El sistema debe soportar múltiples negocios (multi-tenant) mediante aislamiento de datos por usuario autenticado, sin que un usuario acceda a datos de otro. | **Escalabilidad** | Prueba de aislamiento: peticiones con token de usuario A no retornan datos del usuario B. |

**3.6  ****Mantenibilidad**

Define los criterios de calidad del código fuente, cobertura de pruebas y documentación técnica que faciliten el mantenimiento y evolución del sistema.

| **ID** | **Descripción** | **Categoría** | **Criterio de Verificación** |
| --- | --- | --- | --- |
| **RNF-MAN-01** | El código fuente debe seguir las convenciones de nomenclatura en español para entidades de dominio y en inglés para infraestructura técnica, documentado en el README del repositorio. | **Mantenibilidad** | Revisión de código y README: convenciones definidas y aplicadas consistentemente. |
| **RNF-MAN-02** | Cada módulo del backend debe tener una cobertura mínima de pruebas unitarias del 70% sobre la capa de servicio. | **Mantenibilidad** | JaCoCo: reporte de cobertura >= 70% en paquetes de servicio de cada módulo. |
| **RNF-MAN-03** | El proyecto debe contar con un README.md actualizado que incluya instrucciones de instalación, configuración de variables de entorno y ejecución local. | **Mantenibilidad** | Revisión manual: un desarrollador nuevo puede levantar el proyecto siguiendo el README. |
| **RNF-MAN-04** | Los cambios en un módulo del backend no deben requerir modificaciones en otros módulos, garantizando el bajo acoplamiento de la arquitectura monolítica modular. | **Mantenibilidad** | Revisión de dependencias entre módulos Maven: módulos de negocio no se importan entre sí. |

**3.7  ****Portabilidad**

Define los requisitos de compatibilidad con dispositivos, sistemas operativos y entornos de despliegue.

| **ID** | **Descripción** | **Categoría** | **Criterio de Verificación** |
| --- | --- | --- | --- |
| **RNF-POR-01** | La aplicación móvil debe funcionar correctamente en dispositivos Android con API nivel 21 (Android 5.0) o superior. | **Portabilidad** | Prueba en emulador con API 21 y en dispositivo físico con Android 8+. |
| **RNF-POR-02** | El backend debe poder desplegarse en cualquier proveedor de nube compatible con Docker o Java 17, sin dependencias de plataforma específica. | **Portabilidad** | Despliegue exitoso en Railway o Render sin modificaciones de código. |
| **RNF-POR-03** | La aplicación debe estar preparada para ser publicada en Google Play Store, cumpliendo los requisitos mínimos de la tienda (tamaño de APK, permisos declarados, política de privacidad). | **Portabilidad** | Revisión del checklist de Google Play: app.json configurado, permisos justificados, política de privacidad redactada. |

**3.8  ****Compatibilidad**

Define los requisitos de interoperabilidad con estándares HTTP/REST y con la versión web de la aplicación.

| **ID** | **Descripción** | **Categoría** | **Criterio de Verificación** |
| --- | --- | --- | --- |
| **RNF-COM-01** | El backend debe exponer una API REST que siga las convenciones HTTP estándar (códigos de estado correctos, JSON como formato de respuesta, versionado de endpoints). | **Compatibilidad** | Revisión con Postman: todos los endpoints retornan JSON, usan códigos HTTP correctos y respetan la estructura ApiRespuesta. |
| **RNF-COM-02** | La app móvil debe comportarse de manera idéntica en los navegadores web modernos cuando se ejecute la versión web de Expo (web build), sin errores de compatibilidad. | **Compatibilidad** | Prueba en Chrome y Firefox con expo build:web: funcionalidades principales operan sin errores de consola. |

**4.  Resumen de Requisitos No Funcionales**

**4.1  ****Consolidado por categoría**

| **Categoría** | **Total RNF** | **Enfoque principal** |
| --- | --- | --- |
| Rendimiento | 5 | Tiempo de respuesta, carga y startup |
| Seguridad | 6 | HTTPS, BCrypt, JWT, sanitización |
| Usabilidad | 6 | Simplicidad, accesibilidad táctil, errores claros |
| Disponibilidad | 3 | Uptime, modo offline, recuperación |
| Escalabilidad | 3 | Stateless, multi-tenant, modelo de datos |
| Mantenibilidad | 4 | Cobertura, README, bajo acoplamiento |
| Portabilidad | 3 | Android, Docker/Java 17, Play Store |
| Compatibilidad | 2 | REST estándar, web build Expo |
| **TOTAL** | **32** |  |

**4.2  ****Prioridades de implementación**

Para el MVP de AgroSIG, los requisitos no funcionales de mayor impacto son:

- Seguridad (RNF-SEG): HTTPS, BCrypt y JWT son no negociables desde la primera versión para proteger datos de usuarios reales.

- Usabilidad (RNF-USA): el flujo de registro de ventas debe ser simple y rápido; es el corazón de la propuesta de valor para el usuario.

- Disponibilidad offline (RNF-DIS-02 y 03): crítico para el contexto rural donde la conectividad es intermitente.

- Rendimiento (RNF-REN-01): respuesta < 2 s es fundamental para la percepción de calidad del producto.

Próximo documento:

**Arquitectura general del Sistema****  —  AgroSIG v1.0**

*AgroSIG  ·  Ingeniería de Sistemas  ·  Universidad de Córdoba  ·  2026*

