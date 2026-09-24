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
    public ProductoRespuestaDto crear(ProductoRequestDto dto) {
        Producto producto = productoRepositorio.save(ProductoMapper.toEntidad(dto));
        return ProductoMapper.toDto(producto);
    }

    // debo hacer que filre por un usuario autenticado
    // el findProductTrue trae productos de todos los usuarios,
    // por ejemplo un usuario A prodria ver los productos de un usuario B
    @Override
    public List<ProductoRespuestaDto> listarTodos() {
        return productoRepositorio.findByActivoTrue().stream().map(ProductoMapper::toDto).collect(Collectors.toList());
    }

    //no filtra por usuario tampoco
    @Override
    public List<ProductoRespuestaDto> listarConStockBajo() {
        return productoRepositorio.findProductosConStockBajo().stream().map(ProductoMapper::toDto)
                .collect(Collectors.toList());
    }

    //debo verificar que el producto pertenece al usuario autenticado
    @Override
    public ProductoRespuestaDto obtenerPorId(Long id) {
        return ProductoMapper.toDto(buscarOlanzar(id));
    }

    @Override
    public ProductoRespuestaDto actualizar(Long id, ProductoRequestDto dto) {
        Producto existente = buscarOlanzar(id);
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
    public void eliminar(Long id) {
        Producto existente = buscarOlanzar(id);
        existente.setActivo(false);
        productoRepositorio.save(existente);
    }

    private Producto buscarOlanzar(Long id) {
        return productoRepositorio.findById(id)
                .orElseThrow(() -> new RecursoNoEncontradoException("Producto", id));
    }
}
