package com.agrosig.creditos.servicio;

import com.agrosig.compartido.excepcion.NegocioException;
import com.agrosig.compartido.excepcion.RecursoNoEncontradoException;
import com.agrosig.creditos.modelo.dto.CreditoRequestDto;
import com.agrosig.creditos.modelo.dto.CreditoRespuestaDto;
import com.agrosig.creditos.modelo.entidad.Credito;
import com.agrosig.creditos.repositorio.CreditoRepositorio;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class CreditoServicioImplTest {

    private static final ZoneId ZONA_BOGOTA = ZoneId.of("America/Bogota");
    private static final Long USUARIO_ID = 1L;

    @Mock
    private CreditoRepositorio creditoRepositorio;

    private CreditoServicioImpl servicio;

    @BeforeEach
    void configurar() {
        Clock reloj = Clock.fixed(LocalDateTime.of(2026, 1, 15, 10, 0).atZone(ZONA_BOGOTA).toInstant(), ZONA_BOGOTA);
        servicio = new CreditoServicioImpl(creditoRepositorio, reloj);
    }

    private Credito creditoBase(BigDecimal montoTotal, BigDecimal montoPagado, Credito.EstadoCredito estado) {
        return Credito.builder()
                .id(1L)
                .usuarioId(USUARIO_ID)
                .nombreCliente("Juan Pérez")
                .montoTotal(montoTotal)
                .montoPagado(montoPagado)
                .estado(estado)
                .build();
    }

    @Test
    void registrarPago_pagoParcialCorrecto_actualizaMontoPagadoYSaldoPendiente() {
        Credito credito = creditoBase(new BigDecimal("100.00"), BigDecimal.ZERO, Credito.EstadoCredito.PENDIENTE);
        when(creditoRepositorio.findByIdAndUsuarioId(1L, USUARIO_ID)).thenReturn(Optional.of(credito));
        when(creditoRepositorio.save(any(Credito.class))).thenAnswer(inv -> inv.getArgument(0));

        CreditoRespuestaDto resultado = servicio.registrarPago(1L, new BigDecimal("40.00"), USUARIO_ID);

        assertThat(resultado.getMontoPagado()).isEqualByComparingTo("40.00");
        assertThat(resultado.getSaldoPendiente()).isEqualByComparingTo("60.00");
        assertThat(resultado.getEstado()).isEqualTo("PAGADO_PARCIAL");
    }

    @Test
    void registrarPago_conCreditoAjeno_lanzaRecursoNoEncontrado() {
        when(creditoRepositorio.findByIdAndUsuarioId(1L, USUARIO_ID)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> servicio.registrarPago(1L, new BigDecimal("10.00"), USUARIO_ID))
                .isInstanceOf(RecursoNoEncontradoException.class);

        verify(creditoRepositorio, never()).save(any());
    }

    @Test
    void registrarPago_sobreCreditoYaPagadoTotal_lanzaNegocioException() {
        Credito credito = creditoBase(new BigDecimal("100.00"), new BigDecimal("100.00"), Credito.EstadoCredito.PAGADO_TOTAL);
        when(creditoRepositorio.findByIdAndUsuarioId(1L, USUARIO_ID)).thenReturn(Optional.of(credito));

        assertThatThrownBy(() -> servicio.registrarPago(1L, new BigDecimal("10.00"), USUARIO_ID))
                .isInstanceOf(NegocioException.class)
                .hasMessage("Este credito ya se encuentra pagado en su totalidad");

        verify(creditoRepositorio, never()).save(any());
    }

    @Test
    void registrarPago_conMontoMayorAlSaldo_lanzaNegocioExceptionConElSaldo() {
        Credito credito = creditoBase(new BigDecimal("100.00"), new BigDecimal("30.00"), Credito.EstadoCredito.PAGADO_PARCIAL);
        when(creditoRepositorio.findByIdAndUsuarioId(1L, USUARIO_ID)).thenReturn(Optional.of(credito));

        assertThatThrownBy(() -> servicio.registrarPago(1L, new BigDecimal("80.00"), USUARIO_ID))
                .isInstanceOf(NegocioException.class)
                .hasMessage("El pago supera el saldo pendiente de $70.00");

        verify(creditoRepositorio, never()).save(any());
    }

    @Test
    void registrarPago_queDejaElSaldoExactamenteEnCero_quedaPagadoTotal() {
        // Escalas elegidas a propósito para que 40.0 + 60.00 = 100.00 (escala 2) tenga el mismo
        // valor que montoTotal = 100.0 (escala 1) pero NO sea igual con equals() (que compara
        // también la escala): si el servicio comparara con equals() en vez de compareTo(),
        // este caso quedaría en PAGADO_PARCIAL en vez de PAGADO_TOTAL y el test fallaría.
        Credito credito = creditoBase(new BigDecimal("100.0"), new BigDecimal("40.0"), Credito.EstadoCredito.PAGADO_PARCIAL);
        when(creditoRepositorio.findByIdAndUsuarioId(1L, USUARIO_ID)).thenReturn(Optional.of(credito));
        when(creditoRepositorio.save(any(Credito.class))).thenAnswer(inv -> inv.getArgument(0));

        CreditoRespuestaDto resultado = servicio.registrarPago(1L, new BigDecimal("60.00"), USUARIO_ID);

        assertThat(resultado.getSaldoPendiente()).isEqualByComparingTo(BigDecimal.ZERO);
        assertThat(resultado.getEstado()).isEqualTo("PAGADO_TOTAL");

        ArgumentCaptor<Credito> captor = ArgumentCaptor.forClass(Credito.class);
        verify(creditoRepositorio).save(captor.capture());
        assertThat(captor.getValue().getEstado()).isEqualTo(Credito.EstadoCredito.PAGADO_TOTAL);
    }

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
    }

    @Test
    void listarPorUsuario_devuelveLosCreditosDelUsuarioOrdenadosPorFecha() {
        Credito credito = creditoBase(new BigDecimal("30000"), BigDecimal.ZERO, Credito.EstadoCredito.PENDIENTE);
        when(creditoRepositorio.findByUsuarioIdOrderByFechaCreditoDesc(USUARIO_ID)).thenReturn(List.of(credito));

        List<CreditoRespuestaDto> resultado = servicio.listarPorUsuario(USUARIO_ID);

        assertThat(resultado).hasSize(1);
        assertThat(resultado.get(0).getMontoTotal()).isEqualByComparingTo("30000");
    }

    @Test
    void listarPendientes_excluyeLosPagadosEnTotalidad() {
        Credito credito = creditoBase(new BigDecimal("20000"), new BigDecimal("5000"), Credito.EstadoCredito.PAGADO_PARCIAL);
        when(creditoRepositorio.findByUsuarioIdAndEstadoNot(USUARIO_ID, Credito.EstadoCredito.PAGADO_TOTAL))
                .thenReturn(List.of(credito));

        List<CreditoRespuestaDto> resultado = servicio.listarPendientes(USUARIO_ID);

        assertThat(resultado).hasSize(1);
        assertThat(resultado.get(0).getEstado()).isEqualTo("PAGADO_PARCIAL");
    }
}
