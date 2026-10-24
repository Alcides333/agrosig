package com.agrosig.compras.servicio;

import com.agrosig.compras.modelo.dto.ProveedorRequestDto;
import com.agrosig.compras.modelo.dto.ProveedorRespuestaDto;

import java.util.List;

public interface ProveedorServicio {
    ProveedorRespuestaDto crear(ProveedorRequestDto dto, Long usuarioId);

    List<ProveedorRespuestaDto> listar(Long usuarioId);

    ProveedorRespuestaDto actualizar(Long id, ProveedorRequestDto dto, Long usuarioId);

    void eliminar(Long id, Long usuarioId);
}
