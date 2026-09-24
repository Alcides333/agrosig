package com.agrosig.inventario.servicio;

import com.agrosig.compartido.excepcion.NegocioException;
import com.agrosig.compartido.excepcion.RecursoNoEncontradoException;
import com.agrosig.inventario.mapper.CategoriaMapper;
import com.agrosig.inventario.modelo.dto.CategoriaRequestDto;
import com.agrosig.inventario.modelo.dto.CategoriaRespuestaDto;
import com.agrosig.inventario.modelo.entidad.Categoria;
import com.agrosig.inventario.repositorio.CategoriaRepositorio;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class CategoriaServicioImpl implements CategoriaServicio {

    private final CategoriaRepositorio categoriaRepositorio;

    @Override
    public CategoriaRespuestaDto crear(CategoriaRequestDto dto, Long usuarioId) {
        var existente = categoriaRepositorio.findByUsuarioIdAndNombreIgnoreCase(usuarioId, dto.getNombre());
        if (existente.isPresent()) {
            Categoria categoria = existente.get();
            if (categoria.isActiva()) {
                throw new NegocioException("Ya tienes una categoría con ese nombre");
            }
            // Reactivar la categoría desactivada en vez de violar la restricción UNIQUE(usuario_id, nombre)
            categoria.setActiva(true);
            categoria.setDescripcion(dto.getDescripcion());
            return CategoriaMapper.toDto(categoriaRepositorio.save(categoria));
        }
        Categoria nueva = CategoriaMapper.toEntidad(dto, usuarioId);
        return CategoriaMapper.toDto(categoriaRepositorio.save(nueva));
    }

    @Override
    public List<CategoriaRespuestaDto> listar(Long usuarioId) {
        return categoriaRepositorio.findByUsuarioIdAndActivaTrueOrderByNombre(usuarioId).stream()
                .map(CategoriaMapper::toDto).collect(Collectors.toList());
    }

    @Override
    public CategoriaRespuestaDto actualizar(Long id, CategoriaRequestDto dto, Long usuarioId) {
        Categoria categoria = categoriaRepositorio.findByIdAndUsuarioId(id, usuarioId)
                .orElseThrow(() -> new RecursoNoEncontradoException("Categoria", id));

        categoriaRepositorio.findByUsuarioIdAndNombreIgnoreCaseAndIdNot(usuarioId, dto.getNombre(), id)
                .ifPresent(otra -> {
                    throw new NegocioException("Ya tienes una categoría con ese nombre");
                });

        categoria.setNombre(dto.getNombre());
        categoria.setDescripcion(dto.getDescripcion());
        return CategoriaMapper.toDto(categoriaRepositorio.save(categoria));
    }

    @Override
    public void eliminar(Long id, Long usuarioId) {
        Categoria categoria = categoriaRepositorio.findByIdAndUsuarioId(id, usuarioId)
                .orElseThrow(() -> new RecursoNoEncontradoException("Categoria", id));
        categoria.setActiva(false);
        categoriaRepositorio.save(categoria);
    }
}
