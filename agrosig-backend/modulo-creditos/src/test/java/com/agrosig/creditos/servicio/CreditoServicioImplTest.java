package com.agrosig.creditos.servicio;

import com.agrosig.compartido.excepcion.NegocioException;
import com.agrosig.compartido.excepcion.RecursoNoEncontradoException;
import com.agrosig.creditos.modelo.dto.CarteraRespuestaDto;
import com.agrosig.creditos.modelo.dto.CreditoRequestDto;
import com.agrosig.creditos.modelo.dto.CreditoRespuestaDto;
import com.agrosig.creditos.modelo.dto.FiltroEstadoCredito;
import com.agrosig.creditos.modelo.dto.PagoRequestDto;
import com.agrosig.creditos.modelo.dto.PagoRespuestaDto;
import com.agrosig.creditos.modelo.entidad.Credito;
import com.agrosig.creditos.modelo.entidad.Credito.EstadoCredito;
import com.agrosig.creditos.modelo.entidad.Pago;
import com.agrosig.creditos.repositorio.CreditoRepositorio;
import com.agrosig.creditos.repositorio.PagoRepositorio;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.util.EnumSet;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class CreditoServicioImplTest {

    private static final ZoneId ZONA_BOGOTA = ZoneId.of("America/Bogota");
    private static final Long USUARIO_ID = 1L;
    private static final LocalDateTime AHORA = LocalDateTime.of(2026, 1, 15, 10, 0);

    @Mock
    private CreditoRepositorio creditoRepositorio;

    @Mock
    private PagoRepositorio pagoRepositorio;

    private CreditoServicioImpl servicio;

    @BeforeEach
    void configurar() {
        Clock reloj = Clock.fixed(AHORA.atZone(ZONA_BOGOTA).toInstant(), ZONA_BOGOTA);
        servicio = new CreditoServicioImpl(creditoRepositorio, pagoRepositorio, reloj);
    }

    private Credito creditoBase(BigDecimal montoTotal, BigDecimal montoPagado, EstadoCredito estado) {
        return Credito.builder()
                .id(1L)
                .usuarioId(USUARIO_ID)
                .nombreCliente("Juan Pérez")
                .montoTotal(montoTotal)
                .montoPagado(montoPagado)
                .estado(estado)
                .build();
    }

    private PagoRequestDto pago(String monto, String observaciones) {
        PagoRequestDto dto = new PagoRequestDto();
        dto.setMonto(new BigDecimal(monto));
        dto.setObservaciones(observaciones);
        return dto;
    }

    private void prepararPago(Credito credito) {
        when(creditoRepositorio.findParaPagoByIdAndUsuarioId(1L, USUARIO_ID)).thenReturn(Optional.of(credito));
    }

    private void guardadoDevuelveElMismo() {
        when(creditoRepositorio.save(any(Credito.class))).thenAnswer(inv -> inv.getArgument(0));
    }

    // ---------- registrarPago ----------

    @Test
    void registrarPago_parcial_actualizaSaldoYGuardaElPagoConLaFechaDelReloj() {
        prepararPago(creditoBase(new BigDecimal("100.00"), BigDecimal.ZERO, EstadoCredito.PENDIENTE));
        guardadoDevuelveElMismo();

        CreditoRespuestaDto resultado = servicio.registrarPago(1L, pago("40.00", "  Abonó en efectivo "), USUARIO_ID);

        assertThat(resultado.getMontoPagado()).isEqualByComparingTo("40.00");
        assertThat(resultado.getSaldoPendiente()).isEqualByComparingTo("60.00");
        assertThat(resultado.getEstado()).isEqualTo("PAGADO_PARCIAL");

        ArgumentCaptor<Pago> captor = ArgumentCaptor.forClass(Pago.class);
        verify(pagoRepositorio).save(captor.capture());
        Pago guardado = captor.getValue();
        assertThat(guardado.getCreditoId()).isEqualTo(1L);
        assertThat(guardado.getMonto()).isEqualByComparingTo("40.00");
        assertThat(guardado.getFechaPago()).isEqualTo(AHORA);
        assertThat(guardado.getObservaciones()).isEqualTo("Abonó en efectivo");
    }

    @Test
    void registrarPago_conObservacionesEnBlanco_guardaObservacionesNulas() {
        prepararPago(creditoBase(new BigDecimal("100.00"), BigDecimal.ZERO, EstadoCredito.PENDIENTE));
        guardadoDevuelveElMismo();

        servicio.registrarPago(1L, pago("10.00", "   "), USUARIO_ID);

        ArgumentCaptor<Pago> captor = ArgumentCaptor.forClass(Pago.class);
        verify(pagoRepositorio).save(captor.capture());
        assertThat(captor.getValue().getObservaciones()).isNull();
    }

    @Test
    void registrarPago_queDejaElSaldoExactamenteEnCero_quedaPagadoTotal() {
        // Escalas distintas a propósito: 40.0 + 60.00 = 100.00 vale lo mismo que 100.0 pero no es
        // equals(). Si el servicio comparara con equals() quedaría en PAGADO_PARCIAL.
        prepararPago(creditoBase(new BigDecimal("100.0"), new BigDecimal("40.0"), EstadoCredito.PAGADO_PARCIAL));
        guardadoDevuelveElMismo();

        CreditoRespuestaDto resultado = servicio.registrarPago(1L, pago("60.00", null), USUARIO_ID);

        assertThat(resultado.getSaldoPendiente()).isEqualByComparingTo(BigDecimal.ZERO);
        assertThat(resultado.getEstado()).isEqualTo("PAGADO_TOTAL");
        verify(pagoRepositorio).save(any(Pago.class));
    }

    @Test
    void registrarPago_parcialSobreCreditoVencido_quedaPagadoParcial() {
        prepararPago(creditoBase(new BigDecimal("100.00"), BigDecimal.ZERO, EstadoCredito.VENCIDO));
        guardadoDevuelveElMismo();

        CreditoRespuestaDto resultado = servicio.registrarPago(1L, pago("30.00", null), USUARIO_ID);

        assertThat(resultado.getEstado()).isEqualTo("PAGADO_PARCIAL");
    }

    @Test
    void registrarPago_totalSobreCreditoVencido_quedaPagadoTotal() {
        prepararPago(creditoBase(new BigDecimal("100.00"), new BigDecimal("20.00"), EstadoCredito.VENCIDO));
        guardadoDevuelveElMismo();

        CreditoRespuestaDto resultado = servicio.registrarPago(1L, pago("80.00", null), USUARIO_ID);

        assertThat(resultado.getEstado()).isEqualTo("PAGADO_TOTAL");
    }

    @Test
    void registrarPago_conCreditoAjeno_lanzaRecursoNoEncontrado() {
        when(creditoRepositorio.findParaPagoByIdAndUsuarioId(1L, USUARIO_ID)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> servicio.registrarPago(1L, pago("10.00", null), USUARIO_ID))
                .isInstanceOf(RecursoNoEncontradoException.class);

        verify(creditoRepositorio, never()).save(any());
        verifyNoInteractions(pagoRepositorio);
    }

    @Test
    void registrarPago_sobreCreditoYaPagadoTotal_lanzaNegocioException() {
        prepararPago(creditoBase(new BigDecimal("100.00"), new BigDecimal("100.00"), EstadoCredito.PAGADO_TOTAL));

        assertThatThrownBy(() -> servicio.registrarPago(1L, pago("10.00", null), USUARIO_ID))
                .isInstanceOf(NegocioException.class)
                .hasMessage("Este fiado ya está pagado por completo");

        verify(creditoRepositorio, never()).save(any());
        verifyNoInteractions(pagoRepositorio);
    }

    @Test
    void registrarPago_sobreCreditoAnulado_lanzaNegocioException() {
        prepararPago(creditoBase(new BigDecimal("100.00"), BigDecimal.ZERO, EstadoCredito.ANULADO));

        assertThatThrownBy(() -> servicio.registrarPago(1L, pago("10.00", null), USUARIO_ID))
                .isInstanceOf(NegocioException.class)
                .hasMessage("Este fiado fue anulado; no se le pueden registrar abonos");

        verify(creditoRepositorio, never()).save(any());
        verifyNoInteractions(pagoRepositorio);
    }

    @Test
    void registrarPago_conMontoMayorAlSaldo_lanzaNegocioExceptionYNoGuardaPago() {
        prepararPago(creditoBase(new BigDecimal("100.00"), new BigDecimal("30.00"), EstadoCredito.PAGADO_PARCIAL));

        assertThatThrownBy(() -> servicio.registrarPago(1L, pago("80.00", null), USUARIO_ID))
                .isInstanceOf(NegocioException.class)
                .hasMessage("El abono es mayor a lo que le deben: $ 70");

        verify(creditoRepositorio, never()).save(any());
        verifyNoInteractions(pagoRepositorio);
    }

    // ---------- listarPagos / obtener ----------

    @Test
    void listarPagos_deCreditoPropio_devuelveLosPagosEnOrden() {
        when(creditoRepositorio.findByIdAndUsuarioId(1L, USUARIO_ID))
                .thenReturn(Optional.of(creditoBase(new BigDecimal("100.00"), new BigDecimal("50.00"), EstadoCredito.PAGADO_PARCIAL)));
        Pago p1 = Pago.builder().id(5L).creditoId(1L).monto(new BigDecimal("20.00")).fechaPago(AHORA.minusDays(2)).build();
        Pago p2 = Pago.builder().id(6L).creditoId(1L).monto(new BigDecimal("30.00")).fechaPago(AHORA).observaciones("Nequi").build();
        when(pagoRepositorio.findByCreditoIdOrderByFechaPagoAscIdAsc(1L)).thenReturn(List.of(p1, p2));

        List<PagoRespuestaDto> resultado = servicio.listarPagos(1L, USUARIO_ID);

        assertThat(resultado).extracting(PagoRespuestaDto::getId).containsExactly(5L, 6L);
        assertThat(resultado.get(1).getObservaciones()).isEqualTo("Nequi");
    }

    @Test
    void listarPagos_deCreditoAjeno_lanzaRecursoNoEncontradoSinConsultarPagos() {
        when(creditoRepositorio.findByIdAndUsuarioId(1L, USUARIO_ID)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> servicio.listarPagos(1L, USUARIO_ID))
                .isInstanceOf(RecursoNoEncontradoException.class);

        verifyNoInteractions(pagoRepositorio);
    }

    @Test
    void obtener_creditoPropio_devuelveElDtoConClienteId() {
        Credito credito = creditoBase(new BigDecimal("100.00"), BigDecimal.ZERO, EstadoCredito.PENDIENTE);
        credito.setClienteId(9L);
        when(creditoRepositorio.findByIdAndUsuarioId(1L, USUARIO_ID)).thenReturn(Optional.of(credito));

        CreditoRespuestaDto resultado = servicio.obtener(1L, USUARIO_ID);

        assertThat(resultado.getId()).isEqualTo(1L);
        assertThat(resultado.getClienteId()).isEqualTo(9L);
    }

    @Test
    void obtener_creditoAjeno_lanzaRecursoNoEncontrado() {
        when(creditoRepositorio.findByIdAndUsuarioId(1L, USUARIO_ID)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> servicio.obtener(1L, USUARIO_ID))
                .isInstanceOf(RecursoNoEncontradoException.class);
    }

    // ---------- listarCartera ----------

    @Test
    void listarCartera_sinFiltro_usaLosEstadosActivosYDevuelveElTotal() {
        Credito credito = creditoBase(new BigDecimal("30000"), new BigDecimal("5000"), EstadoCredito.PAGADO_PARCIAL);
        when(creditoRepositorio.buscar(USUARIO_ID, FiltroEstadoCredito.ACTIVOS, null)).thenReturn(List.of(credito));
        when(creditoRepositorio.sumarSaldoPendiente(USUARIO_ID, FiltroEstadoCredito.ACTIVOS, null))
                .thenReturn(new BigDecimal("25000"));

        CarteraRespuestaDto resultado = servicio.listarCartera(null, null, USUARIO_ID);

        assertThat(resultado.getCreditos()).hasSize(1);
        assertThat(resultado.getTotalCarteraPendiente()).isEqualByComparingTo("25000");
        assertThat(FiltroEstadoCredito.ACTIVOS)
                .containsExactlyInAnyOrder(EstadoCredito.PENDIENTE, EstadoCredito.PAGADO_PARCIAL, EstadoCredito.VENCIDO);
    }

    @Test
    void listarCartera_conAll_incluyeTodosLosEstadosYElTotalSigueSiendoDeLosActivos() {
        when(creditoRepositorio.buscar(USUARIO_ID, EnumSet.allOf(EstadoCredito.class), null)).thenReturn(List.of());
        when(creditoRepositorio.sumarSaldoPendiente(USUARIO_ID, FiltroEstadoCredito.ACTIVOS, null))
                .thenReturn(BigDecimal.ZERO);

        CarteraRespuestaDto resultado = servicio.listarCartera(FiltroEstadoCredito.ALL, null, USUARIO_ID);

        assertThat(resultado.getCreditos()).isEmpty();
        assertThat(resultado.getTotalCarteraPendiente()).isEqualByComparingTo("0");
    }

    @Test
    void listarCartera_conEstadoYCliente_pasaAmbosFiltrosAlRepositorio() {
        when(creditoRepositorio.buscar(USUARIO_ID, EnumSet.of(EstadoCredito.VENCIDO), 7L)).thenReturn(List.of());
        when(creditoRepositorio.sumarSaldoPendiente(USUARIO_ID, FiltroEstadoCredito.ACTIVOS, 7L))
                .thenReturn(new BigDecimal("12000"));

        CarteraRespuestaDto resultado = servicio.listarCartera(FiltroEstadoCredito.VENCIDO, 7L, USUARIO_ID);

        assertThat(resultado.getTotalCarteraPendiente()).isEqualByComparingTo("12000");
        verify(creditoRepositorio).buscar(USUARIO_ID, EnumSet.of(EstadoCredito.VENCIDO), 7L);
    }

    // ---------- marcarVencidos ----------

    @Test
    void marcarVencidos_usaLaFechaDelRelojYDevuelveElConteoDelRepositorio() {
        when(creditoRepositorio.marcarVencidos(LocalDate.of(2026, 1, 15))).thenReturn(3);

        int marcados = servicio.marcarVencidos();

        assertThat(marcados).isEqualTo(3);
        verify(creditoRepositorio).marcarVencidos(LocalDate.of(2026, 1, 15));
        verifyNoMoreInteractions(creditoRepositorio);
    }

    @Test
    void marcarVencidos_alaMedianocheEnBogota_usaElDiaDeBogotaNoElDeUtc() {
        // 2026-01-15 23:30 en Bogotá = 2026-01-16 04:30 UTC: "hoy" debe ser el 15.
        ZonedDateTime nocheBogota = LocalDateTime.of(2026, 1, 15, 23, 30).atZone(ZONA_BOGOTA);
        CreditoServicioImpl servicioNoche = new CreditoServicioImpl(creditoRepositorio, pagoRepositorio,
                Clock.fixed(nocheBogota.toInstant(), ZONA_BOGOTA));
        when(creditoRepositorio.marcarVencidos(any(LocalDate.class))).thenReturn(0);

        servicioNoche.marcarVencidos();

        verify(creditoRepositorio).marcarVencidos(LocalDate.of(2026, 1, 15));
    }

    // ---------- crear ----------

    @Test
    void crear_guardaElCreditoConMontoPagadoEnCeroYUsuarioCorrecto() {
        CreditoRequestDto dto = new CreditoRequestDto();
        dto.setNombreCliente("Ana Gómez");
        dto.setTelefonoCliente("3009876543");
        dto.setMontoTotal(new BigDecimal("50000"));

        when(creditoRepositorio.save(any(Credito.class))).thenAnswer(inv -> {
            Credito c = inv.getArgument(0);
            c.setId(3L);
            return c;
        });

        CreditoRespuestaDto resultado = servicio.crear(dto, USUARIO_ID);

        assertThat(resultado.getId()).isEqualTo(3L);
        assertThat(resultado.getMontoPagado()).isEqualByComparingTo(BigDecimal.ZERO);
        assertThat(resultado.getSaldoPendiente()).isEqualByComparingTo("50000");

        ArgumentCaptor<Credito> captor = ArgumentCaptor.forClass(Credito.class);
        verify(creditoRepositorio).save(captor.capture());
        assertThat(captor.getValue().getUsuarioId()).isEqualTo(USUARIO_ID);
        assertThat(captor.getValue().getFechaCredito()).isEqualTo(AHORA);
        verify(pagoRepositorio, never()).save(any());
        verify(creditoRepositorio, never()).findByIdAndUsuarioId(anyLong(), anyLong());
    }

    // ---------- formato de pesos ----------

    @Test
    void formatearPesos_usaPuntoDeMilesYComaDecimalSoloSiHayCentavos() {
        assertThat(CreditoServicioImpl.formatearPesos(new BigDecimal("95000.00"))).isEqualTo("$ 95.000");
        assertThat(CreditoServicioImpl.formatearPesos(new BigDecimal("1234567.5"))).isEqualTo("$ 1.234.567,5");
        assertThat(CreditoServicioImpl.formatearPesos(new BigDecimal("70.00"))).isEqualTo("$ 70");
    }

    @Test
    void activos_esInmodificable() {
        assertThatThrownBy(() -> FiltroEstadoCredito.ACTIVOS.add(EstadoCredito.ANULADO))
                .isInstanceOf(UnsupportedOperationException.class);
    }
}
