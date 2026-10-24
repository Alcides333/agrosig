package com.agrosig.creditos.servicio;

import com.agrosig.compartido.excepcion.RecursoNoEncontradoException;
import com.agrosig.creditos.mapper.ClienteMapper;
import com.agrosig.creditos.modelo.dto.ClienteRequestDto;
import com.agrosig.creditos.modelo.dto.ClienteRespuestaDto;
import com.agrosig.creditos.modelo.entidad.Cliente;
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

    @Override
    public ClienteRespuestaDto actualizar(Long id, ClienteRequestDto dto, Long usuarioId) {
        Cliente cliente = clienteRepositorio.findByIdAndUsuarioId(id, usuarioId)
                .filter(Cliente::isActivo)
                .orElseThrow(() -> new RecursoNoEncontradoException("Cliente", id));
        // Solo cambia el cliente: los créditos guardan su propia copia del nombre (histórico).
        cliente.setNombre(dto.getNombre().trim());
        cliente.setTelefono(dto.getTelefono());
        return ClienteMapper.toDto(clienteRepositorio.save(cliente));
    }
}
