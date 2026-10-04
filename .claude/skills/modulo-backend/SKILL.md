---
name: modulo-backend
description: Procedimiento para agregar una funcionalidad backend nueva en AgroSIG (entidad + repositorio + servicio + DTOs + mapper + controlador + migración + pruebas), siguiendo exactamente los patrones ya usados en los bloques 1-4. Úsala antes de escribir código backend nuevo.
---

Este proyecto ya tiene el patrón establecido en código real. No inventes una estructura nueva: copia la forma de `Categoria` (`modulo-inventario`), `Cliente` (`modulo-creditos`) o `Venta` (`modulo-ventas`). Las reglas de negocio, HTTP y convenciones están en `CLAUDE.md` — esta skill no las repite, solo dice el orden y los archivos a tocar.

## Orden de construcción (siempre en este orden)

1. **Migración Flyway** — nueva `Vn__descripcion.sql` en `agrosig-backend/modulo-app/src/main/resources/db/migration/`. Nunca edites una `Vn` existente. Si la entidad tiene `usuario_id`, agrega `CREATE INDEX idx_<tabla>_usuario_id ON <tabla> (usuario_id)` — las consultas multi-tenant siempre filtran por esa columna (ver `.claude/skills/rendimiento/SKILL.md` sobre por qué `ventas`/`creditos` no tienen ese índice hoy y `productos`/`clientes` sí).
2. **Verificar la migración en base temporal antes de tocar Java**, exactamente como en los bloques 1-4: crear `agrosig_verificacion` vacía, sobrescribir la URL con la variable de entorno `SPRING_DATASOURCE_URL` (nunca editando `application.properties`, archivo versionado), correr el backend con `cd agrosig-backend/modulo-app && mvn spring-boot:run` (⚠️ ver "Trampa de Maven" abajo — nunca uses `mvn -pl modulo-app -am spring-boot:run` desde la raíz), confirmar en el log `Successfully applied N migrations` y `Started AgroSigApplication`, matar el proceso, borrar la base temporal. Ningún archivo del repo se toca ni se revierte. Solo entonces aplicar contra `agrosig_db` real arrancando normalmente.
3. **Entidad** (`modelo/entidad/Nombre.java`) — Lombok `@Data @Builder @NoArgsConstructor @AllArgsConstructor`, `@Column(name = "usuario_id", nullable = false) private Long usuarioId;` si aplica multi-tenant. Fechas con `LocalDateTime`/`LocalDate`, nunca cálculo de "ahora" dentro de la entidad.
4. **Repositorio** — interfaz que extiende `JpaRepository`. Métodos multi-tenant: `Optional<X> findByIdAndUsuarioId(Long id, Long usuarioId)` para todo acceso por id; `List<X> findByUsuarioId...` para listados. Si hay búsqueda/filtro combinado opcional, usa el patrón `@Query` con `:param IS NULL OR ...` (ver `ProductoRepositorio.buscar`), no varios métodos derivados a mano.
5. **DTOs** — `NombreRequestDto` (Bean Validation: `@NotBlank`, `@Size`, `@NotNull`, `@DecimalMin`, mensajes en español) y `NombreRespuestaDto` (`@Data @Builder`, nunca expone la entidad JPA).
6. **Mapper** (`mapper/NombreMapper.java`) — clase con métodos **estáticos** (`toEntidad`, `toDto`), sin `@Component`, sin estado. Si necesita "ahora", recíbelo como parámetro (`LocalDateTime ahora`) — nunca llames `LocalDateTime.now()` dentro de un mapper estático (ver `CreditoMapper.toEntidad`).
7. **Servicio** — interfaz `NombreServicio` + `NombreServicioImpl` (`@Service @RequiredArgsConstructor`). Todo método que reciba un id de recurso recibe también `Long usuarioId` como último parámetro y lo usa para filtrar/validar propiedad (404 vía `RecursoNoEncontradoException` si no es del usuario — nunca 403, no reveles que existe). Si el método toca más de una tabla, `@Transactional`. Si calcula fechas de negocio (no solo timestamps de auditoría), inyecta `java.time.Clock` (bean ya definido en `RelojConfig`, `modulo-compartido`) y usa `LocalDateTime.now(clock)` / `LocalDate.now(clock)` — nunca `.now()` a secas (ver `VentaServicioImpl`).
8. **Controlador** — inyecta `UsuarioAutenticado` (`com.agrosig.seguridad.usuario`, ya existe) y llama `usuarioAutenticado.obtenerId()` en cada endpoint. El `usuarioId` **nunca** llega por `@RequestParam`, `@PathVariable` ni body. Respuestas siempre `ApiRespuesta.exitoso(...)`/`.error(...)`.
9. **Códigos HTTP** — no los decidas ad hoc: usa `RecursoNoEncontradoException` (404) y `NegocioException` (409, ya usado para duplicados/stock insuficiente/conflictos de estado — ver `GlobalExceptionHandler`). Bean Validation cubre 400 sola. No captures excepciones para devolver otro código sin que esté en `CLAUDE.md` regla 2.
10. **Pruebas unitarias JUnit 5 + Mockito** — copia el patrón de `modulo-ventas/src/test/java/.../VentaServicioImplTest.java`: `@ExtendWith(MockitoExtension.class)`, `@Mock` por cada repositorio, construcción manual del servicio (`new XServicioImpl(mock1, mock2, clock)`) para poder pasar un `Clock.fixed(...)` cuando aplique. Cubre al menos: caso feliz, recurso ajeno (404), y la regla de negocio propia del servicio (409). `spring-boot-starter-test` ya está en el `pom.xml` raíz, no lo agregues por módulo.
11. **Smoke test** — agrega casos a `scripts/smoke-test.ps1` siguiendo la numeración y los helpers existentes (`Invoke-Api`, `Assert-Status`, `Assert-Verdadero`). Cubre como mínimo: caso feliz, 409 de la regla de negocio, y aislamiento entre usuario A y B (404). Corre el script dos veces seguidas para confirmar que es repetible (usa el sufijo `$sufijo` con fecha/hora para correos/nombres únicos).

## Checklist antes de dar el bloque por terminado

- [ ] `usuarioId` sale siempre de `UsuarioAutenticado`, nunca de la URL/query/body.
- [ ] Todo acceso por id usa `findByIdAndUsuarioId` (o equivalente) → 404 si no es del usuario.
- [ ] `@Transactional` en todo método que escribe más de una tabla.
- [ ] Ningún `LocalDateTime.now()`/`LocalDate.now()` sin `clock` en código de producción (los mappers estáticos reciben `ahora` por parámetro).
- [ ] Códigos HTTP conforme a la regla 2 de `CLAUDE.md` (400/401/404/409/500).
- [ ] Migración nueva verificada en base temporal antes de tocar `agrosig_db`.
- [ ] Pruebas JUnit 5 + Mockito de la(s) regla(s) de negocio nueva(s).
- [ ] `scripts/smoke-test.ps1` ampliado y corrido dos veces seguidas.
- [ ] Si la tabla nueva tiene `usuario_id`, actualiza `scripts/limpiar-smoke.ps1` con esa tabla en el orden de borrado correcto (respetando sus llaves foráneas).
- [ ] `docs/PROGRESO.md` actualizado con qué se hizo y qué se probó de verdad.

## Trampa de Maven (ya la pisamos dos veces)

`mvn -pl <modulo> -am spring-boot:run` desde la raíz del reactor **no funciona** — Maven intenta correr el goal también sobre el POM agregador (`packaging=pom`) y falla con "Unable to find a suitable main class" antes de llegar al módulo real. Para arrancar el backend manualmente: `cd agrosig-backend/modulo-app && mvn spring-boot:run` (sin `-pl`, ya que las dependencias de otros módulos deben estar instaladas en el repo local — corre `mvn -q -DskipTests clean install` desde la raíz primero si acabas de cambiar otro módulo). `scripts/start-demo.ps1` ya maneja esto correctamente.
