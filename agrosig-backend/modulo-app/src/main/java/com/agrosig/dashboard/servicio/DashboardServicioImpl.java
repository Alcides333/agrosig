package com.agrosig.dashboard.servicio;

import com.agrosig.compras.modelo.dto.CompraResumenProyeccion;
import com.agrosig.compras.repositorio.CompraRepositorio;
import com.agrosig.creditos.modelo.dto.AbonoResumenProyeccion;
import com.agrosig.creditos.modelo.dto.FiltroEstadoCredito;
import com.agrosig.creditos.repositorio.CreditoRepositorio;
import com.agrosig.creditos.repositorio.PagoRepositorio;
import com.agrosig.dashboard.modelo.dto.MovimientoDto;
import com.agrosig.dashboard.modelo.dto.MovimientoDto.TipoMovimiento;
import com.agrosig.dashboard.modelo.dto.ResumenDashboardDto;
import com.agrosig.dashboard.modelo.dto.VentaDiaDto;
import com.agrosig.inventario.modelo.dto.ConteoStockProyeccion;
import com.agrosig.inventario.repositorio.ProductoRepositorio;
import com.agrosig.ventas.modelo.dto.TotalDiaProyeccion;
import com.agrosig.ventas.modelo.dto.VentaResumenProyeccion;
import com.agrosig.ventas.modelo.entidad.Venta;
import com.agrosig.ventas.repositorio.ItemVentaRepositorio;
import com.agrosig.ventas.repositorio.VentaRepositorio;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * Todo se calcula en la base con consultas agregadas (SUM/COUNT) o con LIMIT; nunca se cargan
 * entidades para sumarlas en Java. Cada consulta filtra por el usuario autenticado.
 */
@Service
@RequiredArgsConstructor
public class DashboardServicioImpl implements DashboardServicio {

    static final int MAX_MOVIMIENTOS = 5;
    static final int DIAS_SERIE = 7;
    static final int DIAS_AVISO_VENCIMIENTO = 3;

    private final VentaRepositorio ventaRepositorio;
    private final ItemVentaRepositorio itemVentaRepositorio;
    private final ProductoRepositorio productoRepositorio;
    private final CreditoRepositorio creditoRepositorio;
    private final PagoRepositorio pagoRepositorio;
    private final CompraRepositorio compraRepositorio;
    private final Clock clock;

    @Override
    @Transactional(readOnly = true)
    public ResumenDashboardDto obtenerResumen(Long usuarioId) {
        LocalDate hoy = LocalDate.now(clock);
        LocalDateTime inicioHoy = hoy.atStartOfDay();
        LocalDateTime inicioManana = hoy.plusDays(1).atStartOfDay();
        LocalDate primeroDelMes = hoy.withDayOfMonth(1);
        LocalDateTime inicioMes = primeroDelMes.atStartOfDay();
        LocalDateTime inicioMesSiguiente = primeroDelMes.plusMonths(1).atStartOfDay();

        ConteoStockProyeccion stock = productoRepositorio.contarEstadosStock(usuarioId);
        long sinStock = stock == null ? 0 : valor(stock.getSinStock());
        long stockBajo = stock == null ? 0 : valor(stock.getStockBajo());
        long alertasStock = stock == null ? 0 : valor(stock.getAlertasStock());
        long alertasCreditos = creditoRepositorio.contarAlertas(usuarioId, hoy.plusDays(DIAS_AVISO_VENCIMIENTO));

        return ResumenDashboardDto.builder()
                .ventasHoy(valor(ventaRepositorio.sumarTotalActivasEntre(usuarioId, inicioHoy, inicioManana)))
                .ventasMes(valor(ventaRepositorio.sumarTotalActivasEntre(usuarioId, inicioMes, inicioMesSiguiente)))
                .gananciaEstimadaMes(valor(itemVentaRepositorio.sumarGananciaEntre(usuarioId, inicioMes, inicioMesSiguiente)))
                .ventasExcluidasDeGanancia(itemVentaRepositorio.contarVentasSinCostoEntre(usuarioId, inicioMes, inicioMesSiguiente))
                .productosSinStock(sinStock)
                .productosStockBajo(stockBajo)
                // Misma consulta y mismos estados que la cartera de GET /api/creditos (bloque c)
                .totalCarteraPendiente(valor(creditoRepositorio.sumarSaldoPendiente(
                        usuarioId, FiltroEstadoCredito.ACTIVOS, null)))
                .ultimosMovimientos(ultimosMovimientos(usuarioId))
                .alertasActivas(alertasStock + alertasCreditos)
                .ventasUltimos7Dias(serieUltimosDias(usuarioId, hoy, inicioManana))
                .build();
    }

    /** Trae los 5 más recientes de cada tipo (LIMIT en la base) y se queda con los 5 más recientes en total. */
    private List<MovimientoDto> ultimosMovimientos(Long usuarioId) {
        Pageable limite = PageRequest.of(0, MAX_MOVIMIENTOS);
        List<MovimientoDto> movimientos = new ArrayList<>();
        for (VentaResumenProyeccion v : ventaRepositorio.buscarUltimasActivas(usuarioId, limite)) {
            movimientos.add(movimiento(TipoMovimiento.VENTA, descripcionVenta(v), v.total(), v.fecha()));
        }
        for (CompraResumenProyeccion c : compraRepositorio.buscarUltimas(usuarioId, limite)) {
            String descripcion = tieneTexto(c.nombreProveedor()) ? "Compra a " + c.nombreProveedor() : "Compra";
            movimientos.add(movimiento(TipoMovimiento.COMPRA, descripcion, c.total(), c.fecha()));
        }
        for (AbonoResumenProyeccion a : pagoRepositorio.buscarUltimos(usuarioId, limite)) {
            String descripcion = tieneTexto(a.nombreCliente()) ? "Abono de " + a.nombreCliente() : "Abono";
            movimientos.add(movimiento(TipoMovimiento.ABONO, descripcion, a.monto(), a.fecha()));
        }
        return movimientos.stream()
                .sorted(Comparator.comparing(MovimientoDto::getFecha).reversed())
                .limit(MAX_MOVIMIENTOS)
                .toList();
    }

    private static String descripcionVenta(VentaResumenProyeccion v) {
        if (v.tipoPago() == Venta.TipoPago.CREDITO) {
            return tieneTexto(v.nombreCliente()) ? "Venta fiada a " + v.nombreCliente() : "Venta fiada";
        }
        return "Venta de contado";
    }

    /** Hoy y los 6 días anteriores; la base solo devuelve los días con ventas, el resto va en 0. */
    private List<VentaDiaDto> serieUltimosDias(Long usuarioId, LocalDate hoy, LocalDateTime inicioManana) {
        LocalDate primerDia = hoy.minusDays(DIAS_SERIE - 1L);
        Map<LocalDate, BigDecimal> totalesPorDia = ventaRepositorio
                .sumarTotalesPorDia(usuarioId, primerDia.atStartOfDay(), inicioManana).stream()
                .collect(Collectors.toMap(TotalDiaProyeccion::fecha, t -> valor(t.total()), BigDecimal::add));
        List<VentaDiaDto> serie = new ArrayList<>(DIAS_SERIE);
        for (LocalDate dia = primerDia; !dia.isAfter(hoy); dia = dia.plusDays(1)) {
            serie.add(VentaDiaDto.builder().fecha(dia).total(totalesPorDia.getOrDefault(dia, BigDecimal.ZERO)).build());
        }
        return serie;
    }

    private static MovimientoDto movimiento(TipoMovimiento tipo, String descripcion, BigDecimal monto, LocalDateTime fecha) {
        return MovimientoDto.builder().tipo(tipo).descripcion(descripcion).monto(monto).fecha(fecha).build();
    }

    private static boolean tieneTexto(String texto) {
        return texto != null && !texto.isBlank();
    }

    private static BigDecimal valor(BigDecimal monto) {
        return monto == null ? BigDecimal.ZERO : monto;
    }

    private static long valor(Long conteo) {
        return conteo == null ? 0 : conteo;
    }
}
