package com.agrosig.compras.servicio;

import com.agrosig.compras.modelo.dto.CompraRequestDto;
import com.agrosig.compras.modelo.dto.CompraRespuestaDto;

import java.time.LocalDate;
import java.util.List;

public interface CompraServicio {
    CompraRespuestaDto registrar(CompraRequestDto dto, Long usuarioId);

    List<CompraRespuestaDto> listar(Long usuarioId, LocalDate desde, LocalDate hasta, Long proveedorId);

    CompraRespuestaDto obtenerPorId(Long id, Long usuarioId);
}
