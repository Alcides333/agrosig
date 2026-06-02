package com.agrosig.inventario.controlador;

import com.agrosig.compartido.dto.ApiRespuesta;
import com.agrosig.inventario.modelo.dto.ProductoRequestDto;
import com.agrosig.inventario.modelo.dto.ProductoRespuestaDto;
import com.agrosig.inventario.servicio.ProductoServicio;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/productos")
@RequiredArgsConstructor
public class ProductoControlador {

    private final ProductoServicio productoServicio;

    @PostMapping
    public ResponseEntity<ApiRespuesta<ProductoRespuestaDto>> crear(@Valid @RequestBody ProductoRequestDto dto) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiRespuesta.exitoso("Producto creado exitosamente", productoServicio.crear(dto)));
    }

    @GetMapping
    public ResponseEntity<ApiRespuesta<List<ProductoRespuestaDto>>> listar() {
        return ResponseEntity.ok(ApiRespuesta.exitoso("Productos obtenidos", productoServicio.listarTodos()));
    }

    @GetMapping("/stock-bajo")
    public ResponseEntity<ApiRespuesta<List<ProductoRespuestaDto>>> stockBajo() {
        return ResponseEntity.ok(ApiRespuesta.exitoso("Productos con stock bajo", productoServicio.listarConStockBajo()));
    }

    @GetMapping("/{id}")
    public ResponseEntity<ApiRespuesta<ProductoRespuestaDto>> obtener(@PathVariable Long id) {
        return ResponseEntity.ok(ApiRespuesta.exitoso("Producto encontrado", productoServicio.obtenerPorId(id)));
    }

    @PutMapping("/{id}")
    public ResponseEntity<ApiRespuesta<ProductoRespuestaDto>> actualizar(
            @PathVariable Long id, @Valid @RequestBody ProductoRequestDto dto) {
        return ResponseEntity.ok(ApiRespuesta.exitoso("Producto actualizado", productoServicio.actualizar(id, dto)));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<ApiRespuesta<Void>> eliminar(@PathVariable Long id) {
        productoServicio.eliminar(id);
        return ResponseEntity.ok(ApiRespuesta.exitoso("Producto desactivado", null));
    }
}
