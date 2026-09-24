package com.agrosig.ventas.servicio;

import com.agrosig.compartido.excepcion.NegocioException;
import com.agrosig.compartido.excepcion.RecursoNoEncontradoException;
import com.agrosig.inventario.modelo.entidad.Producto;
import com.agrosig.inventario.repositorio.ProductoRepositorio;
import com.agrosig.ventas.mapper.VentaMapper;
import com.agrosig.ventas.modelo.dto.VentaRequestDto;
import com.agrosig.ventas.modelo.dto.VentaRespuestaDto;
import com.agrosig.ventas.modelo.entidad.ItemVenta;
import com.agrosig.ventas.modelo.entidad.Venta;
import com.agrosig.ventas.repositorio.VentaRepositorio;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class VentaServicioImpl implements VentaServicio {

    private final VentaRepositorio ventaRepositorio;
    private final ProductoRepositorio productoRepositorio;

    @Override
    @Transactional
    public VentaRespuestaDto registrar(VentaRequestDto dto, Long usuarioId) {
        List<ItemVenta> items = new ArrayList<>();
        BigDecimal total = BigDecimal.ZERO;

        Venta venta = Venta.builder()
                .fechaVenta(LocalDateTime.now())
                .nombreCliente(dto.getNombreCliente())
                .tipoPago(Venta.TipoPago.valueOf(dto.getTipoPago()))
                .usuarioId(usuarioId)
                .totalVenta(BigDecimal.ZERO)
                .build();
        venta = ventaRepositorio.save(venta);

        for (var itemDto : dto.getItems()) {
            Producto producto = productoRepositorio.findByIdAndUsuarioId(itemDto.getProductoId(), usuarioId)
                    .orElseThrow(() -> new RecursoNoEncontradoException("Producto", itemDto.getProductoId()));

            if (producto.getStockActual() < itemDto.getCantidad()) {
                throw new NegocioException("Stock insuficiente para el producto: " + producto.getNombre()
                        + ". Stock disponible: " + producto.getStockActual());
            }

            BigDecimal subtotal = producto.getPrecioVenta().multiply(BigDecimal.valueOf(itemDto.getCantidad()));
            total = total.add(subtotal);

            producto.setStockActual(producto.getStockActual() - itemDto.getCantidad());
            productoRepositorio.save(producto);

            ItemVenta item = ItemVenta.builder()
                    .venta(venta)
                    .productoId(producto.getId())
                    .nombreProducto(producto.getNombre())
                    .cantidad(itemDto.getCantidad())
                    .precioUnitario(producto.getPrecioVenta())
                    .subtotal(subtotal)
                    .build();
            items.add(item);
        }

        venta.setItems(items);
        venta.setTotalVenta(total);
        return VentaMapper.toDto(ventaRepositorio.save(venta));
    }

    @Override
    public List<VentaRespuestaDto> listarPorUsuario(Long usuarioId) {
        return ventaRepositorio.findByUsuarioIdOrderByFechaVentaDesc(usuarioId)
                .stream().map(VentaMapper::toDto).collect(Collectors.toList());
    }

    @Override
    public VentaRespuestaDto obtenerPorId(Long id, Long usuarioId) {
        return VentaMapper.toDto(ventaRepositorio.findByIdAndUsuarioId(id, usuarioId)
                .orElseThrow(() -> new RecursoNoEncontradoException("Venta", id)));
    }
}
