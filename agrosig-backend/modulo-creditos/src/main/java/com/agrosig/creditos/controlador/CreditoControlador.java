package com.agrosig.creditos.controlador;

import com.agrosig.compartido.dto.ApiRespuesta;
import com.agrosig.creditos.modelo.dto.CreditoRequestDto;
import com.agrosig.creditos.modelo.dto.CreditoRespuestaDto;
import com.agrosig.creditos.servicio.CreditoServicio;
import com.agrosig.seguridad.usuario.UsuarioAutenticado;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.util.List;

@RestController
@RequestMapping("/api/creditos")
@RequiredArgsConstructor
public class CreditoControlador {

    private final CreditoServicio creditoServicio;
    private final UsuarioAutenticado usuarioAutenticado;

    @PostMapping
    public ResponseEntity<ApiRespuesta<CreditoRespuestaDto>> crear(
            @Valid @RequestBody CreditoRequestDto dto) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiRespuesta.exitoso("Credito registrado exitosamente",
                        creditoServicio.crear(dto, usuarioAutenticado.obtenerId())));
    }

    @GetMapping
    public ResponseEntity<ApiRespuesta<List<CreditoRespuestaDto>>> listar() {
        return ResponseEntity
                .ok(ApiRespuesta.exitoso("Creditos obtenidos",
                        creditoServicio.listarPorUsuario(usuarioAutenticado.obtenerId())));
    }

    @GetMapping("/pendientes")
    public ResponseEntity<ApiRespuesta<List<CreditoRespuestaDto>>> pendientes() {
        return ResponseEntity
                .ok(ApiRespuesta.exitoso("Creditos pendientes",
                        creditoServicio.listarPendientes(usuarioAutenticado.obtenerId())));
    }

    @PatchMapping("/{id}/pago")
    public ResponseEntity<ApiRespuesta<CreditoRespuestaDto>> registrarPago(
            @PathVariable Long id,
            @RequestParam BigDecimal monto) {
        return ResponseEntity
                .ok(ApiRespuesta.exitoso("Pago registrado exitosamente",
                        creditoServicio.registrarPago(id, monto, usuarioAutenticado.obtenerId())));
    }
}
