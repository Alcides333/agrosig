package com.agrosig.creditos.controlador;

import com.agrosig.compartido.dto.ApiRespuesta;
import com.agrosig.creditos.modelo.dto.CarteraRespuestaDto;
import com.agrosig.creditos.modelo.dto.CreditoRequestDto;
import com.agrosig.creditos.modelo.dto.CreditoRespuestaDto;
import com.agrosig.creditos.modelo.dto.FiltroEstadoCredito;
import com.agrosig.creditos.modelo.dto.PagoRequestDto;
import com.agrosig.creditos.modelo.dto.PagoRespuestaDto;
import com.agrosig.creditos.servicio.CreditoServicio;
import com.agrosig.seguridad.usuario.UsuarioAutenticado;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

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
                .body(ApiRespuesta.exitoso("Crédito registrado exitosamente",
                        creditoServicio.crear(dto, usuarioAutenticado.obtenerId())));
    }

    @GetMapping
    public ResponseEntity<ApiRespuesta<CarteraRespuestaDto>> listar(
            @RequestParam(required = false) FiltroEstadoCredito estado,
            @RequestParam(required = false) Long clienteId) {
        return ResponseEntity.ok(ApiRespuesta.exitoso("Créditos obtenidos",
                creditoServicio.listarCartera(estado, clienteId, usuarioAutenticado.obtenerId())));
    }

    @GetMapping("/{id}")
    public ResponseEntity<ApiRespuesta<CreditoRespuestaDto>> obtener(@PathVariable Long id) {
        return ResponseEntity.ok(ApiRespuesta.exitoso("Crédito obtenido",
                creditoServicio.obtener(id, usuarioAutenticado.obtenerId())));
    }

    @PostMapping("/{id}/pagos")
    public ResponseEntity<ApiRespuesta<CreditoRespuestaDto>> registrarPago(
            @PathVariable Long id,
            @Valid @RequestBody PagoRequestDto dto) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiRespuesta.exitoso("Abono registrado",
                        creditoServicio.registrarPago(id, dto, usuarioAutenticado.obtenerId())));
    }

    @GetMapping("/{id}/pagos")
    public ResponseEntity<ApiRespuesta<List<PagoRespuestaDto>>> listarPagos(@PathVariable Long id) {
        return ResponseEntity.ok(ApiRespuesta.exitoso("Abonos obtenidos",
                creditoServicio.listarPagos(id, usuarioAutenticado.obtenerId())));
    }
}
