package com.agrosig.inventario.servicio;

import com.agrosig.compartido.excepcion.RecursoNoEncontradoException;
import com.agrosig.inventario.mapper.ProductoMapper;
import com.agrosig.inventario.modelo.dto.ProductoRequestDto;
import com.agrosig.inventario.modelo.dto.ProductoRespuestaDto;
import com.agrosig.inventario.modelo.entidad.Producto;
import com.agrosig.inventario.repositorio.ProductoRepositorio;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class ProductoServicioImpl implements ProductoServicio {

    private final ProductoRepositorio productoRepositorio;

    @Override
    public ProductoRespuestaDto crear(ProductoRequestDto dto, Long usuarioId) {
        Producto producto = ProductoMapper.toEntidad(dto);
        producto.setUsuarioId(usuarioId);
        return ProductoMapper.toDto(productoRepositorio.save(producto));
    }

    @Override
    public List<ProductoRespuestaDto> listarTodos(Long usuarioId) {
        return productoRepositorio.findByActivoTrueAndUsuarioId(usuarioId).stream()
                .map(ProductoMapper::toDto).collect(Collectors.toList());
    }

    @Override
    public List<ProductoRespuestaDto> listarConStockBajo(Long usuarioId) {
        return productoRepositorio.findProductosConStockBajo(usuarioId).stream()
                .map(ProductoMapper::toDto).collect(Collectors.toList());
    }

    @Override
    public ProductoRespuestaDto obtenerPorId(Long id, Long usuarioId) {
        return ProductoMapper.toDto(buscarOlanzar(id, usuarioId));
    }

    @Override
    public ProductoRespuestaDto actualizar(Long id, ProductoRequestDto dto, Long usuarioId) {
        Producto existente = buscarOlanzar(id, usuarioId);
        existente.setNombre(dto.getNombre());
        existente.setDescripcion(dto.getDescripcion());
        existente.setPrecioCompra(dto.getPrecioCompra());
        existente.setPrecioVenta(dto.getPrecioVenta());
        existente.setStockActual(dto.getStockActual());
        existente.setStockMinimo(dto.getStockMinimo() != null ? dto.getStockMinimo() : existente.getStockMinimo());
        existente.setUnidadMedida(dto.getUnidadMedida());
        return ProductoMapper.toDto(productoRepositorio.save(existente));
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
}
