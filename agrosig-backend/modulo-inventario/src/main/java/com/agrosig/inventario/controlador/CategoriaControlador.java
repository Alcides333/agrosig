package com.agrosig.inventario.controlador;

import com.agrosig.compartido.dto.ApiRespuesta;
import com.agrosig.inventario.modelo.dto.CategoriaRequestDto;
import com.agrosig.inventario.modelo.dto.CategoriaRespuestaDto;
import com.agrosig.inventario.servicio.CategoriaServicio;
import com.agrosig.seguridad.usuario.UsuarioAutenticado;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/inventario/categorias")
@RequiredArgsConstructor
public class CategoriaControlador {

    private final CategoriaServicio categoriaServicio;
    private final UsuarioAutenticado usuarioAutenticado;

    @PostMapping
    public ResponseEntity<ApiRespuesta<CategoriaRespuestaDto>> crear(@Valid @RequestBody CategoriaRequestDto dto) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiRespuesta.exitoso("Categoría creada exitosamente",
                        categoriaServicio.crear(dto, usuarioAutenticado.obtenerId())));
    }

    @GetMapping
    public ResponseEntity<ApiRespuesta<List<CategoriaRespuestaDto>>> listar() {
        return ResponseEntity.ok(ApiRespuesta.exitoso("Categorías obtenidas",
                categoriaServicio.listar(usuarioAutenticado.obtenerId())));
    }

    @PutMapping("/{id}")
    public ResponseEntity<ApiRespuesta<CategoriaRespuestaDto>> actualizar(
            @PathVariable Long id, @Valid @RequestBody CategoriaRequestDto dto) {
        return ResponseEntity.ok(ApiRespuesta.exitoso("Categoría actualizada",
                categoriaServicio.actualizar(id, dto, usuarioAutenticado.obtenerId())));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<ApiRespuesta<Void>> eliminar(@PathVariable Long id) {
        categoriaServicio.eliminar(id, usuarioAutenticado.obtenerId());
        return ResponseEntity.ok(ApiRespuesta.exitoso("Categoría desactivada", null));
    }
}
