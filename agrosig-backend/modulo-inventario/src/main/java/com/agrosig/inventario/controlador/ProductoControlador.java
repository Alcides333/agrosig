package com.agrosig.inventario.controlador;

import com.agrosig.compartido.dto.ApiRespuesta;
import com.agrosig.inventario.modelo.dto.ProductoRequestDto;
import com.agrosig.inventario.modelo.dto.ProductoRespuestaDto;
import com.agrosig.inventario.servicio.ProductoServicio;
import com.agrosig.seguridad.usuario.UsuarioAutenticado;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import java.util.List;

/**
 * Controlador REST para la gestión del inventario de productos.
 * Expone los endpoints necesarios para crear, consultar, actualizar
 * y desactivar productos del negocio del usuario autenticado.
 * Base URL: {@code /api/inventario/productos}
 *
 * @author Alcides Damián Mejía Muñóz
 * @version 1.0
 */
@RestController
@RequestMapping("/api/inventario/productos")
@RequiredArgsConstructor
public class ProductoControlador {

    // ── Dependencias ──────────────────────────────────────────────────────────
    /** Servicio que contiene la lógica de negocio del inventario. */
    private final ProductoServicio productoServicio;
    /** Mecanismo centralizado para obtener el id del usuario autenticado desde el JWT. */
    private final UsuarioAutenticado usuarioAutenticado;

    // ── Endpoints ─────────────────────────────────────────────────────────────
    /**
     * Registra un nuevo producto en el inventario del usuario autenticado.
     * Valida los campos del DTO antes de procesarlos. Si el nombre
     * ya existe para el mismo usuario, el servicio lanza una excepción.
     *
     * @param dto datos del producto a registrar (validados con Bean Validation)
     * @return {@code 201 Created} con el producto creado
     */
    @PostMapping
    public ResponseEntity<ApiRespuesta<ProductoRespuestaDto>> crear(
            @Valid @RequestBody ProductoRequestDto dto) {
        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(ApiRespuesta.exitoso("Producto creado exitosamente",
                        productoServicio.crear(dto, usuarioAutenticado.obtenerId())));
    }

    /**
     * Retorna el listado completo de productos activos del usuario autenticado.
     * Solo se retornan productos con {@code activo = true}.
     * Los productos desactivados (soft delete) no aparecen en este listado.
     *
     * @return {@code 200 OK} con la lista de productos
     */
    @GetMapping
    public ResponseEntity<ApiRespuesta<List<ProductoRespuestaDto>>> listar(
            @RequestParam(required = false) String search,
            @RequestParam(required = false) Long categoriaId) {
        return ResponseEntity.ok(ApiRespuesta.exitoso("Productos obtenidos",
                productoServicio.listarTodos(usuarioAutenticado.obtenerId(), search, categoriaId)));
    }

    /**
     * Retorna los productos cuyo stock actual es igual o menor al stock mínimo.
     * Este endpoint es consumido por el dashboard para mostrar
     * el contador de alertas de stock bajo.
     *
     * @return {@code 200 OK} con la lista de productos en estado crítico
     */
    @GetMapping("/stock-bajo")
    public ResponseEntity<ApiRespuesta<List<ProductoRespuestaDto>>> stockBajo() {
        return ResponseEntity.ok(ApiRespuesta.exitoso("Productos con stock bajo",
                productoServicio.listarConStockBajo(usuarioAutenticado.obtenerId())));
    }

    /**
     * Retorna el detalle de un producto específico por su ID.
     *
     * @param id identificador único del producto
     * @return {@code 200 OK} con el producto encontrado,
     *         o {@code 404 Not Found} si no existe o no pertenece al usuario
     */
    @GetMapping("/{id}")
    public ResponseEntity<ApiRespuesta<ProductoRespuestaDto>> obtener(
            @PathVariable Long id) {
        return ResponseEntity.ok(ApiRespuesta.exitoso("Producto encontrado",
                productoServicio.obtenerPorId(id, usuarioAutenticado.obtenerId())));
    }

    /**
     * Actualiza los datos de un producto existente.
     * No modifica el {@code stockActual} — este campo solo cambia
     * mediante el registro de ventas y compras, nunca directamente.
     *
     * @param id  identificador del producto a actualizar
     * @param dto nuevos datos del producto (validados con Bean Validation)
     * @return {@code 200 OK} con el producto actualizado
     */
    @PutMapping("/{id}")
    public ResponseEntity<ApiRespuesta<ProductoRespuestaDto>> actualizar(
            @PathVariable Long id,
            @Valid @RequestBody ProductoRequestDto dto) {
        return ResponseEntity.ok(ApiRespuesta.exitoso("Producto actualizado",
                productoServicio.actualizar(id, dto, usuarioAutenticado.obtenerId())));
    }

    /**
     * Desactiva un producto del inventario (soft delete).
     * El producto no se elimina físicamente de la base de datos —
     * solo se marca como {@code activo = false}. Esto preserva el historial
     * de ventas y compras asociadas al producto.
     *
     * @param id identificador del producto a desactivar
     * @return {@code 200 OK} con confirmación de desactivación
     */
    @DeleteMapping("/{id}")
    public ResponseEntity<ApiRespuesta<Void>> eliminar(
            @PathVariable Long id) {
        productoServicio.eliminar(id, usuarioAutenticado.obtenerId());
        return ResponseEntity.ok(ApiRespuesta.exitoso("Producto desactivado", null));
    }
}
