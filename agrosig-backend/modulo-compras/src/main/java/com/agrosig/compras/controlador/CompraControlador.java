package com.agrosig.compras.controlador;

import com.agrosig.compartido.dto.ApiRespuesta;
import com.agrosig.compras.modelo.dto.CompraRequestDto;
import com.agrosig.compras.modelo.dto.CompraRespuestaDto;
import com.agrosig.compras.servicio.CompraServicio;
import com.agrosig.seguridad.usuario.UsuarioAutenticado;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping("/api/compras")
@RequiredArgsConstructor
public class CompraControlador {

    private final CompraServicio compraServicio;
    private final UsuarioAutenticado usuarioAutenticado;

    @PostMapping
    public ResponseEntity<ApiRespuesta<CompraRespuestaDto>> registrar(@Valid @RequestBody CompraRequestDto dto) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiRespuesta.exitoso("Compra registrada exitosamente",
                        compraServicio.registrar(dto, usuarioAutenticado.obtenerId())));
    }

    @GetMapping
    public ResponseEntity<ApiRespuesta<List<CompraRespuestaDto>>> listar(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate desde,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate hasta,
            @RequestParam(required = false) Long proveedorId) {
        return ResponseEntity.ok(ApiRespuesta.exitoso("Compras obtenidas",
                compraServicio.listar(usuarioAutenticado.obtenerId(), desde, hasta, proveedorId)));
    }

    @GetMapping("/{id}")
    public ResponseEntity<ApiRespuesta<CompraRespuestaDto>> obtener(@PathVariable Long id) {
        return ResponseEntity.ok(ApiRespuesta.exitoso("Compra encontrada",
                compraServicio.obtenerPorId(id, usuarioAutenticado.obtenerId())));
    }
}
