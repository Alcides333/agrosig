package com.agrosig.ventas.servicio;

import com.agrosig.compartido.excepcion.NegocioException;
import com.agrosig.compartido.excepcion.RecursoNoEncontradoException;
import com.agrosig.creditos.modelo.entidad.Cliente;
import com.agrosig.creditos.modelo.entidad.Credito;
import com.agrosig.creditos.repositorio.ClienteRepositorio;
import com.agrosig.creditos.repositorio.CreditoRepositorio;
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
import java.time.Clock;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.temporal.TemporalAdjusters;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class VentaServicioImpl implements VentaServicio {

    private static final int DIAS_CREDITO_POR_DEFECTO = 30;

    private final VentaRepositorio ventaRepositorio;
    private final ProductoRepositorio productoRepositorio;
    private final ClienteRepositorio clienteRepositorio;
    private final CreditoRepositorio creditoRepositorio;
    private final Clock clock;

    @Override
    @Transactional
    public VentaRespuestaDto registrar(VentaRequestDto dto, Long usuarioId) {
        Venta.TipoPago tipoPago = Venta.TipoPago.valueOf(dto.getTipoPago());

        Cliente cliente = null;
        if (dto.getClienteId() != null) {
            cliente = clienteRepositorio.findByIdAndUsuarioId(dto.getClienteId(), usuarioId)
                    .orElseThrow(() -> new RecursoNoEncontradoException("Cliente", dto.getClienteId()));
        }
        if (tipoPago == Venta.TipoPago.CREDITO && cliente == null) {
            throw new NegocioException("Debes seleccionar un cliente para una venta a crédito (fiado)");
        }

        List<ItemVenta> items = new ArrayList<>();
        BigDecimal total = BigDecimal.ZERO;

        Venta venta = Venta.builder()
                .fechaVenta(LocalDateTime.now(clock))
                .nombreCliente(cliente != null ? cliente.getNombre() : dto.getNombreCliente())
                .clienteId(cliente != null ? cliente.getId() : null)
                .tipoPago(tipoPago)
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
                    .precioCompra(producto.getPrecioCompra())
                    .subtotal(subtotal)
                    .build();
            items.add(item);
        }

        venta.setItems(items);
        venta.setTotalVenta(total);
        venta = ventaRepositorio.save(venta);

        if (tipoPago == Venta.TipoPago.CREDITO) {
            int dias = dto.getDiasParaPagar() != null ? dto.getDiasParaPagar() : DIAS_CREDITO_POR_DEFECTO;
            Credito credito = Credito.builder()
                    .nombreCliente(cliente.getNombre())
                    .telefonoCliente(cliente.getTelefono())
                    .montoTotal(total)
                    .fechaCredito(LocalDateTime.now(clock))
                    .fechaVencimiento(LocalDate.now(clock).plusDays(dias))
                    .ventaId(venta.getId())
                    .clienteId(cliente.getId())
                    .usuarioId(usuarioId)
                    .build();
            creditoRepositorio.save(credito);
        }

        return VentaMapper.toDto(venta);
    }

    @Override
    public List<VentaRespuestaDto> listarPorUsuario(Long usuarioId, String periodo) {
        LocalDateTime desde = calcularDesde(periodo);
        return ventaRepositorio.buscarPorUsuarioDesde(usuarioId, desde)
                .stream().map(VentaMapper::toDto).collect(Collectors.toList());
    }

    @Override
    public VentaRespuestaDto obtenerPorId(Long id, Long usuarioId) {
        return VentaMapper.toDto(ventaRepositorio.findByIdAndUsuarioId(id, usuarioId)
                .orElseThrow(() -> new RecursoNoEncontradoException("Venta", id)));
    }

    @Override
    @Transactional
    public VentaRespuestaDto anular(Long id, Long usuarioId) {
        Venta venta = ventaRepositorio.findByIdAndUsuarioId(id, usuarioId)
                .orElseThrow(() -> new RecursoNoEncontradoException("Venta", id));

        if (venta.getEstado() == Venta.EstadoVenta.ANULADA) {
            throw new NegocioException("Esta venta ya fue anulada");
        }

        Optional<Credito> creditoOpt = creditoRepositorio.findByVentaId(venta.getId());
        if (creditoOpt.isPresent() && creditoOpt.get().getMontoPagado().compareTo(BigDecimal.ZERO) > 0) {
            throw new NegocioException("Esta venta tiene abonos registrados; gestiona el crédito primero");
        }

        for (ItemVenta item : venta.getItems()) {
            Producto producto = productoRepositorio.findById(item.getProductoId())
                    .orElseThrow(() -> new RecursoNoEncontradoException("Producto", item.getProductoId()));
            producto.setStockActual(producto.getStockActual() + item.getCantidad());
            productoRepositorio.save(producto);
        }

        venta.setEstado(Venta.EstadoVenta.ANULADA);
        venta = ventaRepositorio.save(venta);

        creditoOpt.ifPresent(credito -> {
            credito.setEstado(Credito.EstadoCredito.ANULADO);
            creditoRepositorio.save(credito);
        });

        return VentaMapper.toDto(venta);
    }

    private LocalDateTime calcularDesde(String periodo) {
        if (periodo == null || periodo.isBlank()) {
            return null;
        }
        LocalDate hoy = LocalDate.now(clock);
        return switch (periodo.toLowerCase()) {
            case "hoy" -> hoy.atStartOfDay();
            case "semana" -> hoy.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY)).atStartOfDay();
            case "mes" -> hoy.withDayOfMonth(1).atStartOfDay();
            default -> null;
        };
    }
}
