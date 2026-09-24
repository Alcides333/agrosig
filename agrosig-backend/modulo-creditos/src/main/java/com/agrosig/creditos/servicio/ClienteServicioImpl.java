package com.agrosig.creditos.servicio;

import com.agrosig.creditos.mapper.ClienteMapper;
import com.agrosig.creditos.modelo.dto.ClienteRequestDto;
import com.agrosig.creditos.modelo.dto.ClienteRespuestaDto;
import com.agrosig.creditos.repositorio.ClienteRepositorio;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class ClienteServicioImpl implements ClienteServicio {

    private final ClienteRepositorio clienteRepositorio;

    @Override
    public ClienteRespuestaDto crear(ClienteRequestDto dto, Long usuarioId) {
        return ClienteMapper.toDto(clienteRepositorio.save(ClienteMapper.toEntidad(dto, usuarioId)));
    }

    @Override
    public List<ClienteRespuestaDto> listar(Long usuarioId) {
        return clienteRepositorio.findByUsuarioIdAndActivoTrueOrderByNombre(usuarioId).stream()
                .map(ClienteMapper::toDto).collect(Collectors.toList());
    }
}
