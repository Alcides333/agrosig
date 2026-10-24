package com.agrosig.compras.controlador;

import com.agrosig.compartido.dto.ApiRespuesta;
import com.agrosig.compras.modelo.dto.ProveedorRequestDto;
import com.agrosig.compras.modelo.dto.ProveedorRespuestaDto;
import com.agrosig.compras.servicio.ProveedorServicio;
import com.agrosig.seguridad.usuario.UsuarioAutenticado;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/compras/proveedores")
@RequiredArgsConstructor
public class ProveedorControlador {

    private final ProveedorServicio proveedorServicio;
    private final UsuarioAutenticado usuarioAutenticado;

    @PostMapping
    public ResponseEntity<ApiRespuesta<ProveedorRespuestaDto>> crear(@Valid @RequestBody ProveedorRequestDto dto) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiRespuesta.exitoso("Proveedor creado exitosamente",
                        proveedorServicio.crear(dto, usuarioAutenticado.obtenerId())));
    }

    @GetMapping
    public ResponseEntity<ApiRespuesta<List<ProveedorRespuestaDto>>> listar() {
        return ResponseEntity.ok(ApiRespuesta.exitoso("Proveedores obtenidos",
                proveedorServicio.listar(usuarioAutenticado.obtenerId())));
    }

    @PutMapping("/{id}")
    public ResponseEntity<ApiRespuesta<ProveedorRespuestaDto>> actualizar(
            @PathVariable Long id, @Valid @RequestBody ProveedorRequestDto dto) {
        return ResponseEntity.ok(ApiRespuesta.exitoso("Proveedor actualizado",
                proveedorServicio.actualizar(id, dto, usuarioAutenticado.obtenerId())));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<ApiRespuesta<Void>> eliminar(@PathVariable Long id) {
        proveedorServicio.eliminar(id, usuarioAutenticado.obtenerId());
        return ResponseEntity.ok(ApiRespuesta.exitoso("Proveedor desactivado", null));
    }
}
