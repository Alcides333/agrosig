package com.agrosig.inventario.servicio;

import com.agrosig.compartido.excepcion.NegocioException;
import com.agrosig.compartido.excepcion.RecursoNoEncontradoException;
import com.agrosig.inventario.mapper.ProductoMapper;
import com.agrosig.inventario.modelo.dto.ProductoRequestDto;
import com.agrosig.inventario.modelo.dto.ProductoRespuestaDto;
import com.agrosig.inventario.modelo.entidad.Categoria;
import com.agrosig.inventario.modelo.entidad.Producto;
import com.agrosig.inventario.repositorio.CategoriaRepositorio;
import com.agrosig.inventario.repositorio.ProductoRepositorio;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class ProductoServicioImpl implements ProductoServicio {

    private final ProductoRepositorio productoRepositorio;
    private final CategoriaRepositorio categoriaRepositorio;

    @Override
    public ProductoRespuestaDto crear(ProductoRequestDto dto, Long usuarioId) {
        if (productoRepositorio.existsByUsuarioIdAndNombreIgnoreCaseAndActivoTrue(usuarioId, dto.getNombre())) {
            throw new NegocioException("Ya tienes un producto con ese nombre");
        }
        validarCategoria(dto.getCategoriaId(), usuarioId);

        Producto producto = ProductoMapper.toEntidad(dto);
        producto.setUsuarioId(usuarioId);
        Producto guardado = productoRepositorio.save(producto);
        return ProductoMapper.toDto(guardado, nombreCategoriaUnica(guardado.getCategoriaId(), usuarioId));
    }

    @Override
    public List<ProductoRespuestaDto> listarTodos(Long usuarioId, String search, Long categoriaId) {
        String textoBusqueda = (search != null && !search.isBlank()) ? search.trim() : null;
        List<Producto> productos = productoRepositorio.buscar(usuarioId, textoBusqueda, categoriaId);
        Map<Long, String> nombresCategorias = mapaNombresCategorias(usuarioId);
        return productos.stream().map(p -> ProductoMapper.toDto(p, nombresCategorias)).collect(Collectors.toList());
    }

    @Override
    public List<ProductoRespuestaDto> listarConStockBajo(Long usuarioId) {
        Map<Long, String> nombresCategorias = mapaNombresCategorias(usuarioId);
        return productoRepositorio.findProductosConStockBajo(usuarioId).stream()
                .map(p -> ProductoMapper.toDto(p, nombresCategorias)).collect(Collectors.toList());
    }

    @Override
    public ProductoRespuestaDto obtenerPorId(Long id, Long usuarioId) {
        Producto producto = buscarOlanzar(id, usuarioId);
        return ProductoMapper.toDto(producto, nombreCategoriaUnica(producto.getCategoriaId(), usuarioId));
    }

    @Override
    public ProductoRespuestaDto actualizar(Long id, ProductoRequestDto dto, Long usuarioId) {
        Producto existente = buscarOlanzar(id, usuarioId);
        if (productoRepositorio.existsByUsuarioIdAndNombreIgnoreCaseAndActivoTrueAndIdNot(usuarioId, dto.getNombre(), id)) {
            throw new NegocioException("Ya tienes un producto con ese nombre");
        }
        validarCategoria(dto.getCategoriaId(), usuarioId);

        existente.setNombre(dto.getNombre());
        existente.setDescripcion(dto.getDescripcion());
        existente.setPrecioCompra(dto.getPrecioCompra());
        existente.setPrecioVenta(dto.getPrecioVenta());
        existente.setStockActual(dto.getStockActual());
        existente.setStockMinimo(dto.getStockMinimo() != null ? dto.getStockMinimo() : existente.getStockMinimo());
        existente.setUnidadMedida(dto.getUnidadMedida());
        existente.setCategoriaId(dto.getCategoriaId());
        Producto guardado = productoRepositorio.save(existente);
        return ProductoMapper.toDto(guardado, nombreCategoriaUnica(guardado.getCategoriaId(), usuarioId));
    }

    @Override
    public void eliminar(Long id, Long usuarioId) {
        Producto existente = buscarOlanzar(id, usuarioId);
        existente.setActivo(false);
        productoRepositorio.save(existente);
    }

    private Producto buscarOlanzar(Long id, Long usuarioId) {
        return productoRepositorio.findByIdAndUsuarioId(id, usuarioId)
                .orElseThrow(() -> new RecursoNoEncontradoException("Producto", id));
    }

    private void validarCategoria(Long categoriaId, Long usuarioId) {
        if (categoriaId != null && categoriaRepositorio.findByIdAndUsuarioId(categoriaId, usuarioId).isEmpty()) {
            throw new RecursoNoEncontradoException("Categoria", categoriaId);
        }
    }

    private Map<Long, String> mapaNombresCategorias(Long usuarioId) {
        return categoriaRepositorio.findByUsuarioId(usuarioId).stream()
                .collect(Collectors.toMap(Categoria::getId, Categoria::getNombre));
    }

    private Map<Long, String> nombreCategoriaUnica(Long categoriaId, Long usuarioId) {
        if (categoriaId == null) {
            return Collections.emptyMap();
        }
        return categoriaRepositorio.findByIdAndUsuarioId(categoriaId, usuarioId)
                .map(c -> Map.of(c.getId(), c.getNombre()))
                .orElse(Collections.emptyMap());
    }
}
