package com.agrosig.compras.servicio;

import com.agrosig.compartido.excepcion.RecursoNoEncontradoException;
import com.agrosig.compras.mapper.ProveedorMapper;
import com.agrosig.compras.modelo.dto.ProveedorRequestDto;
import com.agrosig.compras.modelo.dto.ProveedorRespuestaDto;
import com.agrosig.compras.modelo.entidad.Proveedor;
import com.agrosig.compras.repositorio.ProveedorRepositorio;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.Clock;
import java.time.LocalDateTime;
import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class ProveedorServicioImpl implements ProveedorServicio {

    private final ProveedorRepositorio proveedorRepositorio;
    private final Clock clock;

    @Override
    public ProveedorRespuestaDto crear(ProveedorRequestDto dto, Long usuarioId) {
        Proveedor nuevo = ProveedorMapper.toEntidad(dto, usuarioId, LocalDateTime.now(clock));
        return ProveedorMapper.toDto(proveedorRepositorio.save(nuevo));
    }

    @Override
    public List<ProveedorRespuestaDto> listar(Long usuarioId) {
        return proveedorRepositorio.findByUsuarioIdAndActivoTrueOrderByNombre(usuarioId).stream()
                .map(ProveedorMapper::toDto).collect(Collectors.toList());
    }

    @Override
    public ProveedorRespuestaDto actualizar(Long id, ProveedorRequestDto dto, Long usuarioId) {
        Proveedor proveedor = buscarDelUsuario(id, usuarioId);
        proveedor.setNombre(dto.getNombre().trim());
        proveedor.setTelefono(dto.getTelefono());
        proveedor.setProductosQueSuministra(dto.getProductosQueSuministra());
        return ProveedorMapper.toDto(proveedorRepositorio.save(proveedor));
    }

    @Override
    public void eliminar(Long id, Long usuarioId) {
        Proveedor proveedor = buscarDelUsuario(id, usuarioId);
        proveedor.setActivo(false);
        proveedorRepositorio.save(proveedor);
    }

    private Proveedor buscarDelUsuario(Long id, Long usuarioId) {
        return proveedorRepositorio.findByIdAndUsuarioId(id, usuarioId)
                .orElseThrow(() -> new RecursoNoEncontradoException("Proveedor", id));
    }
}
