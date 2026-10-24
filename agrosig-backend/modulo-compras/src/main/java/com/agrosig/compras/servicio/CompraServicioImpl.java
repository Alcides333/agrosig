package com.agrosig.compras.servicio;

import com.agrosig.compartido.excepcion.NegocioException;
import com.agrosig.compartido.excepcion.RecursoNoEncontradoException;
import com.agrosig.compras.mapper.CompraMapper;
import com.agrosig.compras.modelo.dto.CompraRequestDto;
import com.agrosig.compras.modelo.dto.CompraRespuestaDto;
import com.agrosig.compras.modelo.dto.ItemCompraRequestDto;
import com.agrosig.compras.modelo.entidad.Compra;
import com.agrosig.compras.modelo.entidad.ItemCompra;
import com.agrosig.compras.modelo.entidad.Proveedor;
import com.agrosig.compras.repositorio.CompraRepositorio;
import com.agrosig.compras.repositorio.ProveedorRepositorio;
import com.agrosig.inventario.modelo.entidad.Producto;
import com.agrosig.inventario.repositorio.ProductoRepositorio;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class CompraServicioImpl implements CompraServicio {

    // compras.total e items_compra.subtotal son DECIMAL(12,2)
    private static final BigDecimal MONTO_MAXIMO = new BigDecimal("9999999999.99");

    private final CompraRepositorio compraRepositorio;
    private final ProveedorRepositorio proveedorRepositorio;
    private final ProductoRepositorio productoRepositorio;
    private final Clock clock;

    @Override
    @Transactional
    public CompraRespuestaDto registrar(CompraRequestDto dto, Long usuarioId) {
        Proveedor proveedor = null;
        if (dto.getProveedorId() != null) {
            proveedor = proveedorRepositorio.findByIdAndUsuarioId(dto.getProveedorId(), usuarioId)
                    .orElseThrow(() -> new RecursoNoEncontradoException("Proveedor", dto.getProveedorId()));
            if (!proveedor.isActivo()) {
                throw new NegocioException("Este proveedor está desactivado. Elige otro o regístralo de nuevo");
            }
        }

        // Primero se validan todos los productos; solo si todos son válidos se toca el stock
        List<Producto> productos = new ArrayList<>();
        for (ItemCompraRequestDto itemDto : dto.getItems()) {
            Producto producto = productoRepositorio.findByIdAndUsuarioId(itemDto.getProductoId(), usuarioId)
                    .orElseThrow(() -> new RecursoNoEncontradoException("Producto", itemDto.getProductoId()));
            if (!producto.isActivo()) {
                throw new NegocioException("El producto «" + producto.getNombre()
                        + "» está desactivado; no se le pueden registrar compras");
            }
            productos.add(producto);
        }

        Compra compra = Compra.builder()
                .usuarioId(usuarioId)
                .proveedor(proveedor)
                .observaciones(dto.getObservaciones())
                .fechaCompra(LocalDateTime.now(clock))
                .build();

        BigDecimal total = BigDecimal.ZERO;
        for (int i = 0; i < productos.size(); i++) {
            ItemCompraRequestDto itemDto = dto.getItems().get(i);
            Producto producto = productos.get(i);

            BigDecimal subtotal = itemDto.getPrecioUnitario().multiply(BigDecimal.valueOf(itemDto.getCantidad()));
            total = total.add(subtotal);
            if (total.compareTo(MONTO_MAXIMO) > 0) {
                throw new NegocioException("El total de la compra es demasiado grande. Revisa las cantidades y los precios");
            }

            int nuevoStock;
            try {
                nuevoStock = Math.addExact(producto.getStockActual(), itemDto.getCantidad());
            } catch (ArithmeticException e) {
                throw new NegocioException("El stock de «" + producto.getNombre() + "» superaría el máximo permitido");
            }
            producto.setStockActual(nuevoStock);
            producto.setPrecioCompra(itemDto.getPrecioUnitario());
            productoRepositorio.save(producto);

            compra.getItems().add(ItemCompra.builder()
                    .compra(compra)
                    .productoId(producto.getId())
                    .nombreProducto(producto.getNombre())
                    .cantidad(itemDto.getCantidad())
                    .precioUnitario(itemDto.getPrecioUnitario())
                    .subtotal(subtotal)
                    .build());
        }
        compra.setTotal(total);

        return CompraMapper.toDto(compraRepositorio.save(compra));
    }

    @Override
    public List<CompraRespuestaDto> listar(Long usuarioId, LocalDate desde, LocalDate hasta, Long proveedorId) {
        // "hasta" es inclusivo: se consulta hasta el inicio del día siguiente (exclusivo)
        LocalDateTime desdeInicio = desde != null ? desde.atStartOfDay() : null;
        LocalDateTime hastaExclusivo = hasta != null ? hasta.plusDays(1).atStartOfDay() : null;
        return compraRepositorio.buscar(usuarioId, desdeInicio, hastaExclusivo, proveedorId).stream()
                .map(CompraMapper::toDto).collect(Collectors.toList());
    }

    @Override
    public CompraRespuestaDto obtenerPorId(Long id, Long usuarioId) {
        return CompraMapper.toDto(compraRepositorio.findByIdAndUsuarioId(id, usuarioId)
                .orElseThrow(() -> new RecursoNoEncontradoException("Compra", id)));
    }
}
