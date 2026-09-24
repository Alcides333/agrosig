**AgroSIG**  |  Especificación de Requisitos del Software (SRS)  |  IEEE 830

**AgroSIG**

Sistema de Gestión e Inventario Agropecuario

**ESPECIFICACIÓN DE REQUISITOS DEL SOFTWARE**

Software Requirements Specification  —  SRS

Basado en IEEE 830-1998 / ISO/IEC/IEEE 29148:2011

| **Proyecto** | AgroSIG — Sistema de Gestión Agropecuaria |
| --- | --- |
| **Tipo de doc.** | Especificación de Requisitos Funcionales |
| **Versión** | 1.0 |
| **Fecha** | Junio 2026 |
| **Estado** | Borrador en revisión |
| **Autor** | Alcides Damián Mejía Muñóz |
| **Programa** | Ingeniería de Sistemas |
| **Institución** | Universidad de Córdoba |
| **Semillero** | Innovarium — Facultad de Ingenierías |

## **  ****Historial de Revisiones**

| **Versión** | **Fecha** | **Descripción** | **Autor** |
| --- | --- | --- | --- |
| 1.0 | Junio 2026 | Versión inicial del documento — Ingeniería de Requisitos AgroSIG | A. Mejía |

# **1.  Introducción**

## **1.1  ****Propósito del documento**

Este documento constituye la Especificación de Requisitos del Software (SRS) del sistema AgroSIG, elaborada siguiendo las directrices del estándar IEEE 830-1998 y su sucesor ISO/IEC/IEEE 29148:2011. Define de manera completa, verificable y no ambigua los requisitos funcionales que el sistema debe satisfacer, sirviendo como acuerdo formal entre el equipo de desarrollo, los usuarios objetivo y los evaluadores académicos del proyecto.

Los destinatarios de este documento son: el desarrollador principal, los asesores del semillero Innovarium, los evaluadores de CONASIE y cualquier colaborador futuro del proyecto.

## **1.2  ****Alcance del sistema**

AgroSIG es una aplicación móvil orientada a micronegocios agropecuarios rurales de Colombia, que digitaliza los procesos de gestión que actualmente se llevan en cuadernos o de memoria. El sistema abarca los siguientes módulos funcionales:

- Autenticación segura con JWT

- Gestión de inventario de productos agropecuarios

- Registro de ventas a contado y a crédito

- Registro de compras a proveedores

- Cartera de créditos a clientes (fiados)

- Dashboard financiero con métricas clave

- Generación de reportes en formato PDF

- Sistema de alertas automáticas por stock y vencimientos

- Operación offline con sincronización automática al recuperar señal

## **1.3  ****Definiciones, acrónimos y abreviaturas**

| **Término / Acrónimo** | **Definición** |
| --- | --- |
| **SRS** | Software Requirements Specification — Especificación de Requisitos del Software |
| **RF** | Requisito Funcional — describe un comportamiento específico del sistema |
| **JWT** | JSON Web Token — estándar para autenticación stateless |
| **SQLite** | Motor de base de datos local embebido, usado para el modo offline |
| **Fiado** | Crédito informal otorgado a un cliente, registrado manualmente o desde una venta |
| **Starter** | Plan gratuito de AgroSIG con funcionalidades básicas |
| **Pro** | Plan de pago de AgroSIG ($20.000 COP/mes) con funcionalidades avanzadas |
| **Stock** | Cantidad disponible de un producto en el inventario |
| **Push** | Notificación enviada al dispositivo del usuario sin que abra la aplicación |
| **Offline** | Modo de operación sin conexión a internet, con datos almacenados localmente |

## **1.4  ****Perfil del usuario objetivo**

El sistema está diseñado para un perfil de usuario específico, identificado mediante entrevistas directas con propietarios reales de micronegocios agropecuarios en zonas rurales de Córdoba, Colombia:

| **Atributo** | **Descripción** |
| --- | --- |
| **Nombre (ficticio)** | Don Carlos |
| **Tipo de negocio** | Venta de alimentos para pollos y cerdos |
| **Ubicación** | Zona rural — Ciénaga de Oro, Córdoba, Colombia |
| **Dispositivo** | Smartphone básico Android |
| **Conectividad** | Internet intermitente o sin señal |
| **Nivel técnico** | Usuario de WhatsApp, sin conocimientos de software |
| **Ingreso promedio** | $677.688 COP/mes (SAC 2025) |
| **Gestión actual** | Cuadernos, hojas sueltas o memoria |
| **Principal dolor** | No sabe cuánto gana realmente ni cuánto le deben |

## **1.5  ****Convenciones del documento**

Los identificadores de requisitos siguen el formato RF-XXX-NN, donde XXX es el código del módulo y NN el número secuencial. La prioridad se clasifica en tres niveles:

- Alta — funcionalidad esencial para el MVP, debe implementarse en la primera versión.

- Media — funcionalidad importante, puede diferirse a una versión siguiente.

- Baja — funcionalidad deseable, sujeta a disponibilidad de tiempo y recursos.

El campo Plan indica si el requisito pertenece al plan Starter (gratuito) o Pro (pago, $20.000 COP/mes).

## **1.6  ****Referencias**

- IEEE Std 830-1998 — IEEE Recommended Practice for Software Requirements Specifications.

- ISO/IEC/IEEE 29148:2011 — Systems and Software Engineering: Requirements Engineering.

- DANE — Gran Encuesta Integrada de Hogares, Sector Agropecuario, Marzo 2025.

- Ministerio de Agricultura de Colombia — Informe de Digitalización Rural, 2025.

- UPRA — Unidad de Planificación Rural Agropecuaria, Informe de Caracterización 2024.

- Pitch AgroSIG — Presentación CONASIE 2026, Universidad de Córdoba.

# **2.  Descripción General del Sistema**

## **2.1  ****Perspectiva del producto**

AgroSIG es un sistema independiente compuesto por dos componentes principales: una aplicación móvil (React Native / Expo) que actúa como cliente, y un backend REST (Spring Boot / Java) que gestiona la lógica de negocio y la persistencia. Ambos se comunican mediante HTTP con autenticación JWT. La app móvil puede operar de forma autónoma en modo offline usando SQLite como almacenamiento local, sincronizando con el backend al recuperar la conexión.

## **2.2  ****Funciones principales del sistema**

De forma resumida, AgroSIG realiza las siguientes funciones principales:

- Autenticación segura de usuarios mediante JWT.

- Control de inventario con entradas, salidas y alertas de stock mínimo.

- Registro de ventas (contado y crédito) con actualización automática de stock.

- Registro de compras a proveedores con actualización automática de stock.

- Gestión de cartera de créditos (fiados) con seguimiento de pagos.

- Dashboard financiero con métricas diarias y mensuales.

- Generación de reportes en PDF compartibles por WhatsApp.

- Notificaciones push por stock bajo y créditos próximos a vencer.

- Operación offline con sincronización automática.

## **2.3  ****Restricciones generales**

- El sistema debe operar en dispositivos Android con API nivel 21 o superior.

- El backend debe ser desplegable en servicios en la nube de bajo costo (Railway, Render u equivalente).

- La aplicación debe funcionar con normalidad en dispositivos con 2 GB de RAM.

- La interfaz debe ser operable por usuarios sin conocimientos técnicos.

- El sistema debe estar disponible en idioma español.

# **3.  Requisitos Funcionales Específicos**

Esta sección describe de forma detallada cada uno de los requisitos funcionales del sistema, organizados por módulo. Cada requisito está identificado de forma única, tiene una prioridad asignada y está asociado al plan de suscripción correspondiente.

## **3.1  ****Módulo de Autenticación**

Objetivo: Gestionar el acceso seguro al sistema mediante registro, login y manejo de sesión con tokens JWT stateless.

| **ID** | **Descripción del Requisito** | **Prioridad** | **Plan** |
| --- | --- | --- | --- |
| **RF-AUTH-01** | El sistema debe permitir registrar un usuario con nombre, correo electrónico y contraseña. | **Alta** | **Starter** |
| **RF-AUTH-02** | El sistema debe validar que el correo no esté previamente registrado antes de crear la cuenta. | **Alta** | **Starter** |
| **RF-AUTH-03** | El sistema debe permitir iniciar sesión con correo y contraseña. | **Alta** | **Starter** |
| **RF-AUTH-04** | El sistema debe emitir un token JWT al login exitoso, con tiempo de expiración configurable. | **Alta** | **Starter** |
| **RF-AUTH-05** | El sistema debe almacenar el token de forma segura en el dispositivo mediante expo-secure-store. | **Alta** | **Starter** |
| **RF-AUTH-06** | El sistema debe cerrar la sesión del usuario al solicitarlo, eliminando el token del dispositivo. | **Alta** | **Starter** |
| **RF-AUTH-07** | El sistema debe redirigir al login si el token ha expirado o es inválido. | **Alta** | **Starter** |
| **RF-AUTH-08** | El sistema debe permitir recuperar la contraseña mediante correo electrónico. | **Media** | **Starter** |

## **3.2  ****Módulo de Inventario**

Objetivo: Gestionar los productos del negocio con control de stock en tiempo real, categorías personalizadas y alertas automáticas de nivel mínimo.

| **ID** | **Descripción del Requisito** | **Prioridad** | **Plan** |
| --- | --- | --- | --- |
| **RF-INV-01** | El sistema debe permitir registrar un producto con: nombre, categoría, precio de compra, precio de venta, stock actual y stock mínimo. | **Alta** | **Starter** |
| **RF-INV-02** | El sistema debe permitir listar todos los productos del negocio. | **Alta** | **Starter** |
| **RF-INV-03** | El sistema debe permitir buscar productos por nombre o categoría. | **Alta** | **Starter** |
| **RF-INV-04** | El sistema debe permitir editar los datos de un producto existente. | **Alta** | **Starter** |
| **RF-INV-05** | El sistema debe permitir eliminar un producto del inventario. | **Alta** | **Starter** |
| **RF-INV-06** | El sistema debe actualizar automáticamente el stock al registrar una venta (disminución). | **Alta** | **Starter** |
| **RF-INV-07** | El sistema debe actualizar automáticamente el stock al registrar una compra (aumento). | **Alta** | **Starter** |
| **RF-INV-08** | El sistema debe emitir una alerta cuando el stock de un producto sea igual o menor al mínimo definido. | **Alta** | **Pro** |
| **RF-INV-09** | El sistema debe permitir registrar categorías de productos personalizadas. | **Media** | **Starter** |
| **RF-INV-10** | El sistema debe mostrar el estado de stock por producto: Normal, Stock bajo o Sin stock. | **Media** | **Starter** |
| **RF-INV-11** | El sistema debe permitir registrar la unidad de medida del producto (kg, litros, bultos, unidades, etc.). | **Media** | **Starter** |

## **3.3  ****Módulo de Ventas**

Objetivo: Registrar ventas de uno o más productos, con soporte para pago a contado o a crédito, actualización automática del inventario y operación offline.

| **ID** | **Descripción del Requisito** | **Prioridad** | **Plan** |
| --- | --- | --- | --- |
| **RF-VEN-01** | El sistema debe permitir registrar una venta con uno o más productos, indicando cantidad y precio unitario. | **Alta** | **Starter** |
| **RF-VEN-02** | El sistema debe calcular automáticamente el total de la venta. | **Alta** | **Starter** |
| **RF-VEN-03** | El sistema debe permitir seleccionar el tipo de pago: contado o crédito. | **Alta** | **Starter** |
| **RF-VEN-04** | Si el pago es a crédito, el sistema debe asociar la venta a un cliente y crear automáticamente un registro en el módulo de créditos. | **Alta** | **Pro** |
| **RF-VEN-05** | El sistema debe registrar la fecha y hora de cada venta automáticamente. | **Alta** | **Starter** |
| **RF-VEN-06** | El sistema debe permitir listar el historial de ventas con filtros por fecha y tipo de pago. | **Alta** | **Starter** |
| **RF-VEN-07** | El sistema debe permitir consultar el detalle de una venta: productos, cantidades, total y tipo de pago. | **Media** | **Starter** |
| **RF-VEN-08** | El sistema debe permitir anular una venta, revirtiendo el impacto en el stock. | **Media** | **Starter** |
| **RF-VEN-09** | El sistema debe permitir registrar ventas sin conexión a internet. | **Alta** | **Pro** |

## **3.4  ****Módulo de Compras**

Objetivo: Registrar entradas de productos al inventario mediante compras a proveedores, con historial de movimientos y gestión de contactos de proveedores.

| **ID** | **Descripción del Requisito** | **Prioridad** | **Plan** |
| --- | --- | --- | --- |
| **RF-COM-01** | El sistema debe permitir registrar una compra indicando: proveedor, productos, cantidades y precio de compra. | **Alta** | **Starter** |
| **RF-COM-02** | El sistema debe actualizar el stock de los productos al confirmar una compra. | **Alta** | **Starter** |
| **RF-COM-03** | El sistema debe registrar la fecha de la compra automáticamente. | **Alta** | **Starter** |
| **RF-COM-04** | El sistema debe permitir listar el historial de compras con filtros por fecha o proveedor. | **Media** | **Starter** |
| **RF-COM-05** | El sistema debe permitir registrar y gestionar proveedores: nombre, teléfono y productos que suministra. | **Media** | **Starter** |
| **RF-COM-06** | El sistema debe permitir consultar el detalle de una compra registrada. | **Media** | **Starter** |
| **RF-COM-07** | El sistema debe permitir registrar compras sin conexión a internet. | **Alta** | **Pro** |

## **3.5  ****Módulo de Créditos**

Objetivo: Gestionar la cartera de créditos otorgados a clientes (fiados), con seguimiento de pagos parciales, estados automáticos y alertas de vencimiento.

| **ID** | **Descripción del Requisito** | **Prioridad** | **Plan** |
| --- | --- | --- | --- |
| **RF-CRE-01** | El sistema debe permitir registrar un crédito a un cliente indicando: monto, fecha y origen (venta o manual). | **Alta** | **Pro** |
| **RF-CRE-02** | El sistema debe permitir registrar clientes con nombre y número de teléfono. | **Alta** | **Pro** |
| **RF-CRE-03** | El sistema debe listar los créditos activos mostrando: cliente, monto total, pagado y saldo pendiente. | **Alta** | **Pro** |
| **RF-CRE-04** | El sistema debe permitir registrar pagos parciales o totales sobre un crédito. | **Alta** | **Pro** |
| **RF-CRE-05** | El sistema debe actualizar automáticamente el estado del crédito: PENDIENTE, PAGADO_PARCIAL, PAGADO_TOTAL o VENCIDO. | **Alta** | **Pro** |
| **RF-CRE-06** | El sistema debe permitir definir una fecha límite de pago al crear un crédito. | **Media** | **Pro** |
| **RF-CRE-07** | El sistema debe emitir una alerta cuando un crédito esté próximo a vencer o haya vencido. | **Alta** | **Pro** |
| **RF-CRE-08** | El sistema debe permitir consultar el historial de pagos de un crédito. | **Media** | **Pro** |
| **RF-CRE-09** | El sistema debe mostrar el total de cartera pendiente consolidado del negocio. | **Alta** | **Pro** |

## **3.6  ****Módulo de Dashboard**

Objetivo: Presentar en una sola pantalla un resumen visual del estado del negocio con métricas clave, accesos directos y notificación de alertas activas.

| **ID** | **Descripción del Requisito** | **Prioridad** | **Plan** |
| --- | --- | --- | --- |
| **RF-DASH-01** | El sistema debe mostrar el total de ventas del día y del mes en curso. | **Alta** | **Starter** |
| **RF-DASH-02** | El sistema debe mostrar la cantidad de productos con stock bajo o sin stock. | **Alta** | **Starter** |
| **RF-DASH-03** | El sistema debe mostrar la ganancia estimada del mes: ingresos por ventas menos costo de productos vendidos. | **Alta** | **Starter** |
| **RF-DASH-04** | El sistema debe mostrar el total de cartera pendiente (suma de créditos activos). | **Alta** | **Pro** |
| **RF-DASH-05** | El sistema debe mostrar accesos directos a las acciones más frecuentes: registrar venta, registrar compra y ver inventario. | **Alta** | **Starter** |
| **RF-DASH-06** | El sistema debe mostrar los últimos movimientos registrados (ventas o compras). | **Media** | **Starter** |
| **RF-DASH-07** | El sistema debe mostrar un indicador visual cuando existan alertas activas (stock bajo, créditos vencidos). | **Alta** | **Pro** |

## **3.7  ****Módulo de Reportes**

Objetivo: Generar informes del negocio en formato PDF para análisis y toma de decisiones, con opción de compartir directamente desde el dispositivo.

| **ID** | **Descripción del Requisito** | **Prioridad** | **Plan** |
| --- | --- | --- | --- |
| **RF-REP-01** | El sistema debe generar un reporte de ventas por período (día, semana, mes) en formato PDF. | **Alta** | **Pro** |
| **RF-REP-02** | El sistema debe generar un reporte de inventario actual con stock disponible y valorización. | **Alta** | **Pro** |
| **RF-REP-03** | El sistema debe generar un reporte de cartera de créditos activos. | **Alta** | **Pro** |
| **RF-REP-04** | El sistema debe generar un reporte de ganancias estimadas del período seleccionado. | **Alta** | **Pro** |
| **RF-REP-05** | El sistema debe permitir compartir el PDF generado mediante WhatsApp u otras aplicaciones del dispositivo. | **Media** | **Pro** |
| **RF-REP-06** | El sistema debe guardar un historial de reportes generados. | **Baja** | **Pro** |

## **3.8  ****Módulo de Alertas**

Objetivo: Notificar al usuario sobre eventos críticos del negocio mediante notificaciones push y resúmenes automáticos, sin que el usuario tenga que buscarlos.

| **ID** | **Descripción del Requisito** | **Prioridad** | **Plan** |
| --- | --- | --- | --- |
| **RF-ALE-01** | El sistema debe enviar una notificación push cuando el stock de un producto llegue a su nivel mínimo. | **Alta** | **Pro** |
| **RF-ALE-02** | El sistema debe enviar una notificación push cuando un crédito esté a 3 días o menos de vencer. | **Alta** | **Pro** |
| **RF-ALE-03** | El sistema debe enviar un resumen semanal automático de ventas y ganancias. | **Media** | **Pro** |
| **RF-ALE-04** | El sistema debe mostrar en el dashboard las alertas activas con opción de gestionarlas. | **Alta** | **Pro** |
| **RF-ALE-05** | El sistema debe permitir al usuario configurar qué tipos de alertas desea recibir. | **Baja** | **Pro** |

## **3.9  ****Módulo Offline / Sincronización**

Objetivo: Garantizar que el sistema funcione sin conexión a internet, almacenando datos en SQLite local y sincronizando automáticamente con el backend al recuperar señal.

| **ID** | **Descripción del Requisito** | **Prioridad** | **Plan** |
| --- | --- | --- | --- |
| **RF-OFF-01** | El sistema debe almacenar datos localmente en SQLite cuando no haya conexión a internet. | **Alta** | **Pro** |
| **RF-OFF-02** | El sistema debe detectar automáticamente el restablecimiento de la conexión e iniciar la sincronización. | **Alta** | **Pro** |
| **RF-OFF-03** | El sistema debe sincronizar los registros pendientes con el backend en orden cronológico. | **Alta** | **Pro** |
| **RF-OFF-04** | El sistema debe indicar visualmente al usuario cuando está operando en modo offline. | **Media** | **Pro** |
| **RF-OFF-05** | El sistema debe resolver conflictos de sincronización priorizando los datos más recientes. | **Alta** | **Pro** |
| **RF-OFF-06** | El sistema debe garantizar que ningún registro local se pierda durante el proceso de sincronización. | **Alta** | **Pro** |

# **4.  Resumen y Trazabilidad**

## **4.1  ****Consolidado de requisitos por módulo**

La siguiente tabla resume el total de requisitos funcionales identificados, distribuidos por módulo y clasificados según su nivel de prioridad.

| **Módulo** | **Total RF** | **Alta** | **Media** | **Baja** |
| --- | --- | --- | --- | --- |
| Autenticación | 8 | 7 | 1 | 0 |
| Inventario | 11 | 6 | 5 | 0 |
| Ventas | 9 | 6 | 3 | 0 |
| Compras | 7 | 4 | 3 | 0 |
| Créditos | 9 | 6 | 3 | 0 |
| Dashboard | 7 | 6 | 1 | 0 |
| Reportes | 6 | 4 | 1 | 1 |
| Alertas | 5 | 3 | 1 | 1 |
| Offline / Sync | 6 | 5 | 1 | 0 |
| **TOTAL** | **68** | **47** | **19** | **2** |

## **4.2  ****Distribución por prioridad**

Del total de 68 requisitos funcionales identificados:

- 47 requisitos son de prioridad Alta — corresponden al núcleo funcional del sistema y al MVP de la primera versión.

- 19 requisitos son de prioridad Media — funcionalidades importantes que pueden diferirse a iteraciones siguientes.

- 2 requisitos son de prioridad Baja — funcionalidades deseables sujetas a disponibilidad.

## **4.3  ****Distribución por plan**

En cuanto al modelo de negocio freemium:

- Los módulos de Autenticación, Inventario básico, Ventas a contado, Compras y Dashboard forman el plan Starter (gratuito), garantizando valor inmediato sin costo.

- Los módulos de Créditos, Reportes PDF, Alertas push y Sincronización offline corresponden al plan Pro ($20.000 COP/mes), que representa la propuesta de monetización del sistema.

Próximo documento:

**RNF — Especificación de Requisitos No Funcionales**

*AgroSIG  ·  Ingeniería de Sistemas  ·  Universidad de Córdoba  ·  2026*

