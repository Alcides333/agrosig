package com.agrosig.ventas.servicio;

import com.agrosig.creditos.repositorio.ClienteRepositorio;
import com.agrosig.creditos.repositorio.CreditoRepositorio;
import com.agrosig.inventario.repositorio.ProductoRepositorio;
import com.agrosig.ventas.repositorio.VentaRepositorio;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Clock;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.temporal.TemporalAdjusters;
import java.util.Collections;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * Cubre los bordes exactos de calcularDesde() (semana/mes de calendario en America/Bogota)
 * con un Clock fijo, ya que el smoke test no puede probar rigurosamente estos bordes.
 */
@ExtendWith(MockitoExtension.class)
class VentaServicioImplTest {

    private static final ZoneId ZONA_BOGOTA = ZoneId.of("America/Bogota");
    private static final Long USUARIO_ID = 1L;

    @Mock
    private VentaRepositorio ventaRepositorio;
    @Mock
    private ProductoRepositorio productoRepositorio;
    @Mock
    private ClienteRepositorio clienteRepositorio;
    @Mock
    private CreditoRepositorio creditoRepositorio;

    private VentaServicioImpl crearServicio(Clock clock) {
        return new VentaServicioImpl(ventaRepositorio, productoRepositorio, clienteRepositorio, creditoRepositorio, clock);
    }

    private Clock relojFijoEn(LocalDateTime momento) {
        return Clock.fixed(momento.atZone(ZONA_BOGOTA).toInstant(), ZONA_BOGOTA);
    }

    private LocalDateTime capturarDesde(VentaServicioImpl servicio, String periodo) {
        when(ventaRepositorio.buscarPorUsuarioDesde(eq(USUARIO_ID), any())).thenReturn(Collections.emptyList());
        servicio.listarPorUsuario(USUARIO_ID, periodo);
        ArgumentCaptor<LocalDateTime> captor = ArgumentCaptor.forClass(LocalDateTime.class);
        verify(ventaRepositorio).buscarPorUsuarioDesde(eq(USUARIO_ID), captor.capture());
        return captor.getValue();
    }

    @Test
    void periodoSemana_domingoPorLaNoche_devuelveLunesDeEsaMismaSemana() {
        LocalDate domingo = LocalDate.now(ZONA_BOGOTA).with(TemporalAdjusters.nextOrSame(DayOfWeek.SUNDAY));
        Clock reloj = relojFijoEn(domingo.atTime(23, 0));
        LocalDateTime lunesEsperado = domingo.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY)).atStartOfDay();

        assertEquals(lunesEsperado, capturarDesde(crearServicio(reloj), "semana"));
    }

    @Test
    void periodoSemana_lunesAMedianoche_devuelveEseMismoLunes() {
        LocalDate lunes = LocalDate.now(ZONA_BOGOTA).with(TemporalAdjusters.nextOrSame(DayOfWeek.MONDAY));
        LocalDateTime lunesMedianoche = lunes.atStartOfDay();
        Clock reloj = relojFijoEn(lunesMedianoche);

        assertEquals(lunesMedianoche, capturarDesde(crearServicio(reloj), "semana"));
    }

    @Test
    void periodoMes_cualquierDiaDelMes_devuelveDiaUnoDeEseMes() {
        LocalDate hoy = LocalDate.now(ZONA_BOGOTA);
        Clock reloj = relojFijoEn(hoy.atTime(14, 30));
        LocalDateTime diaUnoEsperado = hoy.withDayOfMonth(1).atStartOfDay();

        assertEquals(diaUnoEsperado, capturarDesde(crearServicio(reloj), "mes"));
    }

    @Test
    void periodoMes_ultimoDiaDelMesA23_59_devuelveDiaUnoDeEseMismoMes() {
        LocalDate ultimoDia = LocalDate.now(ZONA_BOGOTA).with(TemporalAdjusters.lastDayOfMonth());
        Clock reloj = relojFijoEn(ultimoDia.atTime(23, 59));
        LocalDateTime diaUnoEsperado = ultimoDia.withDayOfMonth(1).atStartOfDay();

        assertEquals(diaUnoEsperado, capturarDesde(crearServicio(reloj), "mes"));
    }
}
