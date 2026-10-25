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
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.springframework.data.domain.Pageable;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * Bordes de día y de mes con Clock fijo (America/Bogota), mezcla de movimientos, serie de 7 días
 * y aislamiento: cada consulta recibe el usuario autenticado.
 */
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class DashboardServicioImplTest {

    private static final ZoneId ZONA_BOGOTA = ZoneId.of("America/Bogota");
    private static final Long USUARIO_ID = 7L;

    @Mock private VentaRepositorio ventaRepositorio;
    @Mock private ItemVentaRepositorio itemVentaRepositorio;
    @Mock private ProductoRepositorio productoRepositorio;
    @Mock private CreditoRepositorio creditoRepositorio;
    @Mock private PagoRepositorio pagoRepositorio;
    @Mock private CompraRepositorio compraRepositorio;

    private DashboardServicioImpl servicio(Clock clock) {
        return new DashboardServicioImpl(ventaRepositorio, itemVentaRepositorio, productoRepositorio,
                creditoRepositorio, pagoRepositorio, compraRepositorio, clock);
    }

    private static Clock relojEnBogota(LocalDateTime momento) {
        return Clock.fixed(momento.atZone(ZONA_BOGOTA).toInstant(), ZONA_BOGOTA);
    }

    private static LocalDateTime t(String iso) {
        return LocalDateTime.parse(iso);
    }

    /** Captura los dos rangos [desde, hasta) de sumarTotalActivasEntre: el primero es hoy, el segundo el mes. */
    private List<List<LocalDateTime>> capturarRangosVentas(Clock clock) {
        servicio(clock).obtenerResumen(USUARIO_ID);
        ArgumentCaptor<LocalDateTime> desde = ArgumentCaptor.forClass(LocalDateTime.class);
        ArgumentCaptor<LocalDateTime> hasta = ArgumentCaptor.forClass(LocalDateTime.class);
        verify(ventaRepositorio, org.mockito.Mockito.times(2))
                .sumarTotalActivasEntre(eq(USUARIO_ID), desde.capture(), hasta.capture());
        return List.of(
                List.of(desde.getAllValues().get(0), hasta.getAllValues().get(0)),
                List.of(desde.getAllValues().get(1), hasta.getAllValues().get(1)));
    }

    private static ConteoStockProyeccion conteo(Long sinStock, Long stockBajo, Long alertas) {
        return new ConteoStockProyeccion() {
            public Long getSinStock() { return sinStock; }
            public Long getStockBajo() { return stockBajo; }
            public Long getAlertasStock() { return alertas; }
        };
    }

    // ---------- Bordes de día y de mes ----------

    @Test
    void diaNormal_hoyEsElDiaCalendarioYMesEsElMesCalendario() {
        List<List<LocalDateTime>> rangos = capturarRangosVentas(relojEnBogota(t("2026-10-24T10:00")));
        assertThat(rangos.get(0)).containsExactly(t("2026-10-24T00:00"), t("2026-10-25T00:00"));
        assertThat(rangos.get(1)).containsExactly(t("2026-10-01T00:00"), t("2026-11-01T00:00"));
    }

    @Test
    void primerInstanteDelMes_hoyYMesSonDelMesNuevo() {
        List<List<LocalDateTime>> rangos = capturarRangosVentas(relojEnBogota(t("2026-11-01T00:00")));
        assertThat(rangos.get(0)).containsExactly(t("2026-11-01T00:00"), t("2026-11-02T00:00"));
        assertThat(rangos.get(1)).containsExactly(t("2026-11-01T00:00"), t("2026-12-01T00:00"));
    }

    @Test
    void ultimoSegundoDelMesEnBogota_aunqueEnUtcYaSeaOtroMes_sigueSiendoOctubre() {
        // 2026-11-01T04:59:59Z = 2026-10-31T23:59:59 en Bogotá (UTC-5)
        Clock clock = Clock.fixed(Instant.parse("2026-11-01T04:59:59Z"), ZONA_BOGOTA);
        List<List<LocalDateTime>> rangos = capturarRangosVentas(clock);
        assertThat(rangos.get(0)).containsExactly(t("2026-10-31T00:00"), t("2026-11-01T00:00"));
        assertThat(rangos.get(1)).containsExactly(t("2026-10-01T00:00"), t("2026-11-01T00:00"));
    }

    @Test
    void finDeAnio_elMesTerminaElPrimeroDeEneroSiguiente() {
        List<List<LocalDateTime>> rangos = capturarRangosVentas(relojEnBogota(t("2026-12-31T18:00")));
        assertThat(rangos.get(1)).containsExactly(t("2026-12-01T00:00"), t("2027-01-01T00:00"));
    }

    @Test
    void febreroBisiesto_elMesIncluyeEl29() {
        List<List<LocalDateTime>> rangos = capturarRangosVentas(relojEnBogota(t("2028-02-29T12:00")));
        assertThat(rangos.get(0)).containsExactly(t("2028-02-29T00:00"), t("2028-03-01T00:00"));
        assertThat(rangos.get(1)).containsExactly(t("2028-02-01T00:00"), t("2028-03-01T00:00"));
    }

    @Test
    void gananciaYExcluidas_usanElMismoRangoDelMes() {
        when(itemVentaRepositorio.sumarGananciaEntre(any(), any(), any())).thenReturn(new BigDecimal("54000.00"));
        when(itemVentaRepositorio.contarVentasSinCostoEntre(any(), any(), any())).thenReturn(4L);

        ResumenDashboardDto r = servicio(relojEnBogota(t("2026-10-01T00:00"))).obtenerResumen(USUARIO_ID);

        assertThat(r.getGananciaEstimadaMes()).isEqualByComparingTo("54000");
        assertThat(r.getVentasExcluidasDeGanancia()).isEqualTo(4);
        verify(itemVentaRepositorio).sumarGananciaEntre(USUARIO_ID, t("2026-10-01T00:00"), t("2026-11-01T00:00"));
        verify(itemVentaRepositorio).contarVentasSinCostoEntre(USUARIO_ID, t("2026-10-01T00:00"), t("2026-11-01T00:00"));
    }

    // ---------- Cifras ----------

    @Test
    void cifras_seCopianDeLasConsultasAgregadas() {
        when(ventaRepositorio.sumarTotalActivasEntre(USUARIO_ID, t("2026-10-24T00:00"), t("2026-10-25T00:00")))
                .thenReturn(new BigDecimal("314000"));
        when(ventaRepositorio.sumarTotalActivasEntre(USUARIO_ID, t("2026-10-01T00:00"), t("2026-11-01T00:00")))
                .thenReturn(new BigDecimal("4350000"));
        when(productoRepositorio.contarEstadosStock(USUARIO_ID)).thenReturn(conteo(2L, 1L, 2L));
        when(creditoRepositorio.sumarSaldoPendiente(USUARIO_ID, FiltroEstadoCredito.ACTIVOS, null))
                .thenReturn(new BigDecimal("79500"));
        when(creditoRepositorio.contarAlertas(USUARIO_ID, LocalDate.parse("2026-10-27"))).thenReturn(1L);

        ResumenDashboardDto r = servicio(relojEnBogota(t("2026-10-24T10:00"))).obtenerResumen(USUARIO_ID);

        assertThat(r.getVentasHoy()).isEqualByComparingTo("314000");
        assertThat(r.getVentasMes()).isEqualByComparingTo("4350000");
        assertThat(r.getProductosSinStock()).isEqualTo(2);
        assertThat(r.getProductosStockBajo()).isEqualTo(1);
        assertThat(r.getTotalCarteraPendiente()).isEqualByComparingTo("79500");
        // alertas = productos con stock <= mínimo (2) + fiados vencidos o a <= 3 días (1)
        assertThat(r.getAlertasActivas()).isEqualTo(3);
    }

    @Test
    void alertasDeCreditos_usanHoyMasTresDias_inclusoCruzandoElMes() {
        servicio(relojEnBogota(t("2026-10-30T08:00"))).obtenerResumen(USUARIO_ID);
        verify(creditoRepositorio).contarAlertas(USUARIO_ID, LocalDate.parse("2026-11-02"));
    }

    @Test
    void usuarioSinDatos_todoEnCeroSinNulos() {
        // Los mocks devuelven null/0/listas vacías: la respuesta nunca debe llevar nulos
        ResumenDashboardDto r = servicio(relojEnBogota(t("2026-10-24T10:00"))).obtenerResumen(USUARIO_ID);

        assertThat(r.getVentasHoy()).isEqualByComparingTo("0");
        assertThat(r.getVentasMes()).isEqualByComparingTo("0");
        assertThat(r.getGananciaEstimadaMes()).isEqualByComparingTo("0");
        assertThat(r.getTotalCarteraPendiente()).isEqualByComparingTo("0");
        assertThat(r.getProductosSinStock()).isZero();
        assertThat(r.getProductosStockBajo()).isZero();
        assertThat(r.getAlertasActivas()).isZero();
        assertThat(r.getUltimosMovimientos()).isEmpty();
        assertThat(r.getVentasUltimos7Dias()).hasSize(7)
                .allSatisfy(d -> assertThat(d.getTotal()).isEqualByComparingTo("0"));
    }

    @Test
    void conteoDeStockConSumasNulas_seTrataComoCero() {
        when(productoRepositorio.contarEstadosStock(USUARIO_ID)).thenReturn(conteo(null, null, null));
        ResumenDashboardDto r = servicio(relojEnBogota(t("2026-10-24T10:00"))).obtenerResumen(USUARIO_ID);
        assertThat(r.getProductosSinStock()).isZero();
        assertThat(r.getAlertasActivas()).isZero();
    }

    // ---------- Serie de 7 días ----------

    @Test
    void serie7Dias_rellenaCerosYCruzaElCambioDeMes() {
        when(ventaRepositorio.sumarTotalesPorDia(USUARIO_ID, t("2026-10-27T00:00"), t("2026-11-03T00:00")))
                .thenReturn(List.of(
                        new TotalDiaProyeccion(LocalDate.parse("2026-10-31"), new BigDecimal("50000")),
                        new TotalDiaProyeccion(LocalDate.parse("2026-11-02"), new BigDecimal("95000"))));

        List<VentaDiaDto> serie = servicio(relojEnBogota(t("2026-11-02T09:00")))
                .obtenerResumen(USUARIO_ID).getVentasUltimos7Dias();

        assertThat(serie).extracting(VentaDiaDto::getFecha).containsExactly(
                LocalDate.parse("2026-10-27"), LocalDate.parse("2026-10-28"), LocalDate.parse("2026-10-29"),
                LocalDate.parse("2026-10-30"), LocalDate.parse("2026-10-31"), LocalDate.parse("2026-11-01"),
                LocalDate.parse("2026-11-02"));
        assertThat(serie).extracting(d -> d.getTotal().intValue())
                .containsExactly(0, 0, 0, 0, 50000, 0, 95000);
    }

    // ---------- Últimos movimientos ----------

    @Test
    void movimientos_mezclaLosTresTipos_ordenaDescYSeQuedaConCinco() {
        when(ventaRepositorio.buscarUltimasActivas(eq(USUARIO_ID), any(Pageable.class))).thenReturn(List.of(
                new VentaResumenProyeccion(3L, t("2026-10-24T09:00"), new BigDecimal("95000"), Venta.TipoPago.CREDITO, "Juan"),
                new VentaResumenProyeccion(2L, t("2026-10-24T08:00"), new BigDecimal("14500"), Venta.TipoPago.CONTADO, null),
                new VentaResumenProyeccion(1L, t("2026-10-20T08:00"), new BigDecimal("190000"), Venta.TipoPago.CREDITO, " ")));
        when(compraRepositorio.buscarUltimas(eq(USUARIO_ID), any(Pageable.class))).thenReturn(List.of(
                new CompraResumenProyeccion(5L, t("2026-10-24T10:00"), new BigDecimal("164000"), "Solla"),
                new CompraResumenProyeccion(4L, t("2026-10-19T10:00"), new BigDecimal("80000"), null)));
        when(pagoRepositorio.buscarUltimos(eq(USUARIO_ID), any(Pageable.class))).thenReturn(List.of(
                new AbonoResumenProyeccion(9L, t("2026-10-24T11:00"), new BigDecimal("30000"), "Juan")));

        List<MovimientoDto> movs = servicio(relojEnBogota(t("2026-10-24T12:00")))
                .obtenerResumen(USUARIO_ID).getUltimosMovimientos();

        assertThat(movs).hasSize(5);
        assertThat(movs).extracting(MovimientoDto::getTipo).containsExactly(
                TipoMovimiento.ABONO, TipoMovimiento.COMPRA, TipoMovimiento.VENTA, TipoMovimiento.VENTA, TipoMovimiento.VENTA);
        assertThat(movs).extracting(MovimientoDto::getDescripcion).containsExactly(
                "Abono de Juan", "Compra a Solla", "Venta fiada a Juan", "Venta de contado", "Venta fiada");
        assertThat(movs).extracting(m -> m.getMonto().intValue()).containsExactly(30000, 164000, 95000, 14500, 190000);
    }

    @Test
    void movimientos_sinNombres_usanDescripcionGenerica_yPidenCincoPorTipo() {
        when(compraRepositorio.buscarUltimas(eq(USUARIO_ID), any(Pageable.class))).thenReturn(List.of(
                new CompraResumenProyeccion(1L, t("2026-10-24T10:00"), new BigDecimal("10"), null)));
        when(pagoRepositorio.buscarUltimos(eq(USUARIO_ID), any(Pageable.class))).thenReturn(List.of(
                new AbonoResumenProyeccion(1L, t("2026-10-24T09:00"), new BigDecimal("5"), null)));

        List<MovimientoDto> movs = servicio(relojEnBogota(t("2026-10-24T12:00")))
                .obtenerResumen(USUARIO_ID).getUltimosMovimientos();

        assertThat(movs).extracting(MovimientoDto::getDescripcion).containsExactly("Compra", "Abono");
        ArgumentCaptor<Pageable> pageable = ArgumentCaptor.forClass(Pageable.class);
        verify(ventaRepositorio).buscarUltimasActivas(eq(USUARIO_ID), pageable.capture());
        assertThat(pageable.getValue().getPageSize()).isEqualTo(5);
        assertThat(pageable.getValue().getPageNumber()).isZero();
    }

    // ---------- Aislamiento multi-tenant ----------

    @Test
    void todasLasConsultas_recibenElUsuarioAutenticado() {
        servicio(relojEnBogota(t("2026-10-24T10:00"))).obtenerResumen(USUARIO_ID);

        verify(ventaRepositorio, org.mockito.Mockito.times(2)).sumarTotalActivasEntre(eq(USUARIO_ID), any(), any());
        verify(ventaRepositorio).buscarUltimasActivas(eq(USUARIO_ID), any());
        verify(ventaRepositorio).sumarTotalesPorDia(eq(USUARIO_ID), any(), any());
        verify(itemVentaRepositorio).sumarGananciaEntre(eq(USUARIO_ID), any(), any());
        verify(itemVentaRepositorio).contarVentasSinCostoEntre(eq(USUARIO_ID), any(), any());
        verify(productoRepositorio).contarEstadosStock(USUARIO_ID);
        verify(creditoRepositorio).sumarSaldoPendiente(USUARIO_ID, FiltroEstadoCredito.ACTIVOS, null);
        verify(creditoRepositorio).contarAlertas(eq(USUARIO_ID), any());
        verify(pagoRepositorio).buscarUltimos(eq(USUARIO_ID), any());
        verify(compraRepositorio).buscarUltimas(eq(USUARIO_ID), any());
        org.mockito.Mockito.verifyNoMoreInteractions(ventaRepositorio, itemVentaRepositorio, productoRepositorio,
                creditoRepositorio, pagoRepositorio, compraRepositorio);
    }
}
