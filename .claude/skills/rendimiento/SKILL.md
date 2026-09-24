---
name: rendimiento
description: Cómo medir un endpoint de AgroSIG contra las metas de rendimiento de la especificación (k6), revisar consultas con EXPLAIN, detectar N+1 y decidir cuándo paginar o indexar. Úsala en el bloque (k0) de docs/PLAN_DESARROLLO.md o cuando un endpoint se sienta lento.
---

## Metas contra las que se mide (RNF, no inventadas)

- **RNF-REN-01:** 95% de las peticiones responden en <2s con 50 usuarios concurrentes.
- **RNF-REN-02:** throughput ≥100 req/s manteniendo <2s de respuesta.
- **RNF-REN-05:** un PDF (bloque de reportes) se genera en <5s con hasta 500 registros.

## Medir con k6

Endpoints prioritarios (los que más carga real reciben): `POST /api/auth/login`, `POST /api/ventas`, `GET /api/inventario/productos`, `GET /api/ventas`, `GET /api/creditos`. Script mínimo por endpoint:

```js
import http from 'k6/http';
import { check, sleep } from 'k6';

export const options = {
  vus: 50,
  duration: '30s',
  thresholds: {
    http_req_duration: ['p(95)<2000'], // RNF-REN-01
    http_reqs: ['rate>=100'],          // RNF-REN-02
  },
};

export default function () {
  const res = http.get(`${__ENV.BASE_URL}/api/inventario/productos`, {
    headers: { Authorization: `Bearer ${__ENV.TOKEN}` },
  });
  check(res, { 'status 200': (r) => r.status === 200 });
  sleep(1);
}
```

Corre contra el backend levantado con `scripts/start-demo.ps1` (o contra la nube una vez exista el bloque (k)), nunca contra una instancia con `logging.level=DEBUG` activo (agrega ruido y distorsiona la medición — confirma que `application.properties` tenga `logging.level.org.springframework.security=INFO`, ya está así desde el bloque 1).

## Revisar consultas con EXPLAIN

Para cualquier `@Query` nueva o sospechosa, contra `agrosig_db` real (nunca contra la base temporal de verificación, que está vacía y no refleja volumen real):
```sql
EXPLAIN SELECT ... -- pega la consulta generada (activa spring.jpa.show-sql=true, ya está activo)
```
Busca `type: ALL` (full table scan) o `key: NULL` (no usa ningún índice) en columnas que deberían estar indexadas.

**Hallazgo real ya conocido en este proyecto (ejemplo concreto, no hipotético):** `productos.usuario_id`, `categorias.usuario_id` y `clientes.usuario_id` tienen índice (`idx_productos_usuario_id`, la `UNIQUE KEY` de categorías, `idx_clientes_usuario_id`), pero **`ventas.usuario_id` y `creditos.usuario_id` no tienen ningún índice** (revisado en las migraciones `V1`-`V4`). Como el aislamiento multi-tenant filtra por `usuario_id` en *toda* consulta de esas dos tablas, cualquier `GET /api/ventas` o `GET /api/creditos` hoy hace un full scan a medida que la tabla crece. Si tocas esos módulos en el bloque (k0), agrega una migración nueva (`CREATE INDEX idx_ventas_usuario_id ON ventas (usuario_id);` / lo mismo para `creditos`) — nunca edites las migraciones existentes.

## Detectar N+1

El patrón correcto ya está resuelto una vez en este proyecto — cópialo en vez de reinventar: `ProductoServicioImpl.mapaNombresCategorias(usuarioId)` carga **todas** las categorías del usuario en un `Map<Long, String>` con una sola consulta antes de mapear la lista de productos, en vez de una consulta de categoría por producto (pedido explícito del usuario en el bloque 2). Cualquier listado nuevo que necesite "el nombre de X para cada fila de Y" sigue este mismo patrón: una consulta de agregación antes del `.stream().map(...)`, no dentro de él.

Candidatos a revisar cuando se implementen: `ultimosMovimientos` del dashboard (bloque d, combina ventas y compras — no traigas cada producto/cliente de cada movimiento por separado) y los reportes PDF (bloque f).

## Cuándo paginar

`GET /api/inventario/productos` hoy es una lista plana sin paginar — decisión explícita documentada en `docs/PROGRESO.md` (bloque 2) porque el catálogo de prueba era pequeño. Revísalo cuando el catálogo real supere unos cientos de productos por usuario (criterio ya anotado para el bloque (g) de `docs/PLAN_DESARROLLO.md`): si `EXPLAIN` muestra que la consulta ya no es trivial o el payload de respuesta crece de forma notoria, se agrega `Pageable` como ya lo documenta el spec de `AgroSIG_API_REST.md` (`page`/`size`/`content`/`totalElements`).

## Pool de conexiones y monitoreo

`spring.datasource.*` usa HikariCP por defecto (Spring Boot no requiere configurarlo aparte) — si k6 muestra timeouts de conexión a la base bajo carga concurrente, antes de tocar el código revisa `spring.datasource.hikari.maximum-pool-size` en `application.properties` (no existe todavía, así que hoy corre con el default de Hikari). Spring Boot Actuator (bloque k0 de `docs/PLAN_DESARROLLO.md`) expone `/actuator/metrics/hikaricp.connections.active` para verlo en vivo en vez de adivinar.
