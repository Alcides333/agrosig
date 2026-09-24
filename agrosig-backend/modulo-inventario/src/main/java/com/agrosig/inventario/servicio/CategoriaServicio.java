package com.agrosig.inventario.servicio;

import com.agrosig.inventario.modelo.dto.CategoriaRequestDto;
import com.agrosig.inventario.modelo.dto.CategoriaRespuestaDto;
import java.util.List;

public interface CategoriaServicio {
    CategoriaRespuestaDto crear(CategoriaRequestDto dto, Long usuarioId);
    List<CategoriaRespuestaDto> listar(Long usuarioId);
    CategoriaRespuestaDto actualizar(Long id, CategoriaRequestDto dto, Long usuarioId);
    void eliminar(Long id, Long usuarioId);
}
