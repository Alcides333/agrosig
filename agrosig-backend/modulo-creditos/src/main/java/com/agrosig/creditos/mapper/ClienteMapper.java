package com.agrosig.creditos.mapper;

import com.agrosig.creditos.modelo.dto.ClienteRequestDto;
import com.agrosig.creditos.modelo.dto.ClienteRespuestaDto;
import com.agrosig.creditos.modelo.entidad.Cliente;

public class ClienteMapper {

    public static Cliente toEntidad(ClienteRequestDto dto, Long usuarioId) {
        return Cliente.builder()
                .nombre(dto.getNombre())
                .telefono(dto.getTelefono())
                .usuarioId(usuarioId)
                .build();
    }

    public static ClienteRespuestaDto toDto(Cliente c) {
        return ClienteRespuestaDto.builder()
                .id(c.getId())
                .nombre(c.getNombre())
                .telefono(c.getTelefono())
                .activo(c.isActivo())
                .build();
    }
}
