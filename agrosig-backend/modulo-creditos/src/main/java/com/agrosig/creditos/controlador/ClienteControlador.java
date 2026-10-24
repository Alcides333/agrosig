package com.agrosig.creditos.controlador;

import com.agrosig.compartido.dto.ApiRespuesta;
import com.agrosig.creditos.modelo.dto.ClienteRequestDto;
import com.agrosig.creditos.modelo.dto.ClienteRespuestaDto;
import com.agrosig.creditos.servicio.ClienteServicio;
import com.agrosig.seguridad.usuario.UsuarioAutenticado;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/creditos/clientes")
@RequiredArgsConstructor
public class ClienteControlador {

    private final ClienteServicio clienteServicio;
    private final UsuarioAutenticado usuarioAutenticado;

    @PostMapping
    public ResponseEntity<ApiRespuesta<ClienteRespuestaDto>> crear(@Valid @RequestBody ClienteRequestDto dto) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiRespuesta.exitoso("Cliente registrado exitosamente",
                        clienteServicio.crear(dto, usuarioAutenticado.obtenerId())));
    }

    @GetMapping
    public ResponseEntity<ApiRespuesta<List<ClienteRespuestaDto>>> listar() {
        return ResponseEntity.ok(ApiRespuesta.exitoso("Clientes obtenidos",
                clienteServicio.listar(usuarioAutenticado.obtenerId())));
    }

    @PutMapping("/{id}")
    public ResponseEntity<ApiRespuesta<ClienteRespuestaDto>> actualizar(
            @PathVariable Long id, @Valid @RequestBody ClienteRequestDto dto) {
        return ResponseEntity.ok(ApiRespuesta.exitoso("Cliente actualizado",
                clienteServicio.actualizar(id, dto, usuarioAutenticado.obtenerId())));
    }
}
