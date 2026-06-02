package com.agrosig.ventas.controlador;

import com.agrosig.compartido.dto.ApiRespuesta;
import com.agrosig.ventas.modelo.dto.VentaRequestDto;
import com.agrosig.ventas.modelo.dto.VentaRespuestaDto;
import com.agrosig.ventas.servicio.VentaServicio;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/ventas")
@RequiredArgsConstructor
public class VentaControlador {

    private final VentaServicio ventaServicio;

    @PostMapping
    public ResponseEntity<ApiRespuesta<VentaRespuestaDto>> registrar(
            @Valid @RequestBody VentaRequestDto dto,
            @RequestParam Long usuarioId) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiRespuesta.exitoso("Venta registrada exitosamente", ventaServicio.registrar(dto, usuarioId)));
    }

    @GetMapping
    public ResponseEntity<ApiRespuesta<List<VentaRespuestaDto>>> listar(@RequestParam Long usuarioId) {
        return ResponseEntity.ok(ApiRespuesta.exitoso("Ventas obtenidas", ventaServicio.listarPorUsuario(usuarioId)));
    }

    @GetMapping("/{id}")
    public ResponseEntity<ApiRespuesta<VentaRespuestaDto>> obtener(@PathVariable Long id) {
        return ResponseEntity.ok(ApiRespuesta.exitoso("Venta encontrada", ventaServicio.obtenerPorId(id)));
    }
}
