package com.agrosig.creditos.servicio;

import com.agrosig.creditos.modelo.dto.ClienteRequestDto;
import com.agrosig.creditos.modelo.dto.ClienteRespuestaDto;
import java.util.List;

public interface ClienteServicio {
    ClienteRespuestaDto crear(ClienteRequestDto dto, Long usuarioId);
    List<ClienteRespuestaDto> listar(Long usuarioId);
    ClienteRespuestaDto actualizar(Long id, ClienteRequestDto dto, Long usuarioId);
}
