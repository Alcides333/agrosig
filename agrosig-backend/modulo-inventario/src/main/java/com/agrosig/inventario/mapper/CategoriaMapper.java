package com.agrosig.inventario.mapper;

import com.agrosig.inventario.modelo.dto.CategoriaRequestDto;
import com.agrosig.inventario.modelo.dto.CategoriaRespuestaDto;
import com.agrosig.inventario.modelo.entidad.Categoria;

public class CategoriaMapper {

    public static Categoria toEntidad(CategoriaRequestDto dto, Long usuarioId) {
        return Categoria.builder()
                .nombre(dto.getNombre())
                .descripcion(dto.getDescripcion())
                .usuarioId(usuarioId)
                .build();
    }

    public static CategoriaRespuestaDto toDto(Categoria c) {
        return CategoriaRespuestaDto.builder()
                .id(c.getId())
                .nombre(c.getNombre())
                .descripcion(c.getDescripcion())
                .activa(c.isActiva())
                .build();
    }
}
