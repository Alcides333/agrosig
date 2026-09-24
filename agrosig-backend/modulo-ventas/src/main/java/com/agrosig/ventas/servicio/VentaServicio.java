package com.agrosig.ventas.servicio;

import com.agrosig.ventas.modelo.dto.VentaRequestDto;
import com.agrosig.ventas.modelo.dto.VentaRespuestaDto;
import java.util.List;

public interface VentaServicio {
    VentaRespuestaDto registrar(VentaRequestDto dto, Long usuarioId);
    List<VentaRespuestaDto> listarPorUsuario(Long usuarioId, String periodo);
    VentaRespuestaDto obtenerPorId(Long id, Long usuarioId);
    VentaRespuestaDto anular(Long id, Long usuarioId);
}
