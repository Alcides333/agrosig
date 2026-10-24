package com.agrosig.compras.mapper;

import com.agrosig.compras.modelo.dto.ProveedorRequestDto;
import com.agrosig.compras.modelo.dto.ProveedorRespuestaDto;
import com.agrosig.compras.modelo.entidad.Proveedor;

import java.time.LocalDateTime;

public class ProveedorMapper {

    public static Proveedor toEntidad(ProveedorRequestDto dto, Long usuarioId, LocalDateTime ahora) {
        return Proveedor.builder()
                .usuarioId(usuarioId)
                .nombre(dto.getNombre().trim())
                .telefono(dto.getTelefono())
                .productosQueSuministra(dto.getProductosQueSuministra())
                .activo(true)
                .fechaCreacion(ahora)
                .build();
    }

    public static ProveedorRespuestaDto toDto(Proveedor p) {
        return ProveedorRespuestaDto.builder()
                .id(p.getId())
                .nombre(p.getNombre())
                .telefono(p.getTelefono())
                .productosQueSuministra(p.getProductosQueSuministra())
                .activo(p.isActivo())
                .fechaCreacion(p.getFechaCreacion())
                .build();
    }
}
