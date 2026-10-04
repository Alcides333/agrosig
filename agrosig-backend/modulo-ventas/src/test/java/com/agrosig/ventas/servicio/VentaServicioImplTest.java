package com.agrosig.ventas.servicio;

import com.agrosig.compartido.excepcion.NegocioException;
import com.agrosig.compartido.excepcion.RecursoNoEncontradoException;
import com.agrosig.creditos.modelo.entidad.Cliente;
import com.agrosig.creditos.modelo.entidad.Credito;
import com.agrosig.creditos.repositorio.ClienteRepositorio;
import com.agrosig.creditos.repositorio.CreditoRepositorio;
import com.agrosig.inventario.modelo.entidad.Producto;
import com.agrosig.inventario.repositorio.ProductoRepositorio;
import com.agrosig.ventas.modelo.dto.ItemVentaRequestDto;
import com.agrosig.ventas.modelo.dto.VentaRequestDto;
import com.agrosig.ventas.modelo.dto.VentaRespuestaDto;
import com.agrosig.ventas.modelo.entidad.ItemVenta;
import com.agrosig.ventas.modelo.entidad.Venta;
import com.agrosig.ventas.repositorio.VentaRepositorio;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.temporal.TemporalAdjusters;
import java.util.Collections;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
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

    // --- registrar(): caso feliz, venta de contado ---

    @Test
    void registrar_ventaContado_descuentaStockExactoYCopiaPreciosAlItem() {
        Producto producto = Producto.builder().id(10L).usuarioId(USUARIO_ID).nombre("Concentrado pollo 40kg")
                .precioVenta(new BigDecimal("5000")).precioCompra(new BigDecimal("3000"))
                .stockActual(20).stockMinimo(5).activo(true).build();
        when(productoRepositorio.findByIdAndUsuarioId(10L, USUARIO_ID)).thenReturn(Optional.of(producto));
        when(ventaRepositorio.save(any(Venta.class))).thenAnswer(inv -> inv.getArgument(0));

        VentaRequestDto dto = new VentaRequestDto();
        dto.setTipoPago("CONTADO");
        dto.setNombreCliente("Cliente de mostrador");
        ItemVentaRequestDto item = new ItemVentaRequestDto();
        item.setProductoId(10L);
        item.setCantidad(3);
        dto.setItems(List.of(item));

        VentaRespuestaDto resultado = crearServicio(relojFijoEn(LocalDateTime.of(2026, 1, 10, 9, 0)))
                .registrar(dto, USUARIO_ID);

        assertThat(resultado.getTotalVenta()).isEqualByComparingTo("15000");
        assertThat(resultado.getItems()).hasSize(1);
        VentaRespuestaDto.ItemVentaRespuestaDto itemResultado = resultado.getItems().get(0);
        assertThat(itemResultado.getPrecioUnitario()).isEqualByComparingTo("5000");
        assertThat(itemResultado.getPrecioCompra()).isEqualByComparingTo("3000");
        assertThat(itemResultado.getSubtotal()).isEqualByComparingTo("15000");

        ArgumentCaptor<Producto> captor = ArgumentCaptor.forClass(Producto.class);
        verify(productoRepositorio).save(captor.capture());
        assertThat(captor.getValue().getStockActual()).isEqualTo(17);
        verify(creditoRepositorio, never()).save(any());
    }

    // --- registrar(): caso feliz, venta a crédito ---

    @Test
    void registrar_ventaCredito_creaCreditoConSaldoTotalYFechaVencimientoSegunClockFijo() {
        Cliente cliente = Cliente.builder().id(5L).usuarioId(USUARIO_ID).nombre("Juan Pérez")
                .telefono("3001234567").activo(true).build();
        Producto producto = Producto.builder().id(10L).usuarioId(USUARIO_ID).nombre("Concentrado cerdo 40kg")
                .precioVenta(new BigDecimal("2000")).precioCompra(new BigDecimal("1000"))
                .stockActual(50).stockMinimo(5).activo(true).build();
        when(clienteRepositorio.findByIdAndUsuarioId(5L, USUARIO_ID)).thenReturn(Optional.of(cliente));
        when(productoRepositorio.findByIdAndUsuarioId(10L, USUARIO_ID)).thenReturn(Optional.of(producto));
        when(ventaRepositorio.save(any(Venta.class))).thenAnswer(inv -> inv.getArgument(0));
        when(creditoRepositorio.save(any(Credito.class))).thenAnswer(inv -> inv.getArgument(0));

        VentaRequestDto dto = new VentaRequestDto();
        dto.setTipoPago("CREDITO");
        dto.setClienteId(5L);
        dto.setDiasParaPagar(15);
        ItemVentaRequestDto item = new ItemVentaRequestDto();
        item.setProductoId(10L);
        item.setCantidad(5);
        dto.setItems(List.of(item));

        LocalDate hoy = LocalDate.now(ZONA_BOGOTA).withDayOfMonth(10);
        Clock reloj = relojFijoEn(hoy.atTime(9, 0));

        crearServicio(reloj).registrar(dto, USUARIO_ID);

        ArgumentCaptor<Credito> captor = ArgumentCaptor.forClass(Credito.class);
        verify(creditoRepositorio).save(captor.capture());
        Credito creditoGuardado = captor.getValue();
        assertThat(creditoGuardado.getMontoTotal()).isEqualByComparingTo("10000");
        assertThat(creditoGuardado.getMontoPagado()).isEqualByComparingTo(BigDecimal.ZERO);
        assertThat(creditoGuardado.getFechaVencimiento()).isEqualTo(hoy.plusDays(15));
        assertThat(creditoGuardado.getClienteId()).isEqualTo(5L);
    }

    // --- registrar(): casos de error ---

    @Test
    void registrar_conStockInsuficiente_lanzaNegocioException() {
        Producto producto = Producto.builder().id(10L).usuarioId(USUARIO_ID).nombre("Vitamina AD3")
                .precioVenta(new BigDecimal("20000")).precioCompra(new BigDecimal("12000"))
                .stockActual(2).stockMinimo(1).activo(true).build();
        when(productoRepositorio.findByIdAndUsuarioId(10L, USUARIO_ID)).thenReturn(Optional.of(producto));
        when(ventaRepositorio.save(any(Venta.class))).thenAnswer(inv -> inv.getArgument(0));

        VentaRequestDto dto = new VentaRequestDto();
        dto.setTipoPago("CONTADO");
        dto.setNombreCliente("Cliente de mostrador");
        ItemVentaRequestDto item = new ItemVentaRequestDto();
        item.setProductoId(10L);
        item.setCantidad(5);
        dto.setItems(List.of(item));

        assertThatThrownBy(() -> crearServicio(relojFijoEn(LocalDateTime.of(2026, 1, 10, 9, 0)))
                .registrar(dto, USUARIO_ID))
                .isInstanceOf(NegocioException.class)
                .hasMessageContaining("Stock insuficiente");

        verify(productoRepositorio, never()).save(any());
    }

    @Test
    void registrar_ventaCreditoSinCliente_lanzaNegocioException() {
        VentaRequestDto dto = new VentaRequestDto();
        dto.setTipoPago("CREDITO");
        ItemVentaRequestDto item = new ItemVentaRequestDto();
        item.setProductoId(10L);
        item.setCantidad(1);
        dto.setItems(List.of(item));

        assertThatThrownBy(() -> crearServicio(relojFijoEn(LocalDateTime.of(2026, 1, 10, 9, 0)))
                .registrar(dto, USUARIO_ID))
                .isInstanceOf(NegocioException.class)
                .hasMessage("Debes seleccionar un cliente para una venta a crédito (fiado)");

        verify(ventaRepositorio, never()).save(any());
    }

    @Test
    void registrar_conClienteAjeno_lanzaRecursoNoEncontrado() {
        when(clienteRepositorio.findByIdAndUsuarioId(99L, USUARIO_ID)).thenReturn(Optional.empty());

        VentaRequestDto dto = new VentaRequestDto();
        dto.setTipoPago("CREDITO");
        dto.setClienteId(99L);
        ItemVentaRequestDto item = new ItemVentaRequestDto();
        item.setProductoId(10L);
        item.setCantidad(1);
        dto.setItems(List.of(item));

        assertThatThrownBy(() -> crearServicio(relojFijoEn(LocalDateTime.of(2026, 1, 10, 9, 0)))
                .registrar(dto, USUARIO_ID))
                .isInstanceOf(RecursoNoEncontradoException.class);

        verify(ventaRepositorio, never()).save(any());
    }

    // --- obtenerPorId() ---

    @Test
    void obtenerPorId_conVentaAjena_lanzaRecursoNoEncontrado() {
        when(ventaRepositorio.findByIdAndUsuarioId(1L, USUARIO_ID)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> crearServicio(relojFijoEn(LocalDateTime.of(2026, 1, 10, 9, 0)))
                .obtenerPorId(1L, USUARIO_ID))
                .isInstanceOf(RecursoNoEncontradoException.class);
    }

    // --- anular() ---

    @Test
    void anular_conVentaInexistente_lanzaRecursoNoEncontrado() {
        when(ventaRepositorio.findByIdAndUsuarioId(1L, USUARIO_ID)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> crearServicio(relojFijoEn(LocalDateTime.of(2026, 1, 10, 9, 0)))
                .anular(1L, USUARIO_ID))
                .isInstanceOf(RecursoNoEncontradoException.class);
    }

    @Test
    void anular_conVentaYaAnulada_lanzaNegocioException() {
        Venta venta = Venta.builder().id(1L).usuarioId(USUARIO_ID).totalVenta(BigDecimal.TEN)
                .tipoPago(Venta.TipoPago.CONTADO).estado(Venta.EstadoVenta.ANULADA).items(Collections.emptyList())
                .build();
        when(ventaRepositorio.findByIdAndUsuarioId(1L, USUARIO_ID)).thenReturn(Optional.of(venta));

        assertThatThrownBy(() -> crearServicio(relojFijoEn(LocalDateTime.of(2026, 1, 10, 9, 0)))
                .anular(1L, USUARIO_ID))
                .isInstanceOf(NegocioException.class)
                .hasMessage("Esta venta ya fue anulada");
    }

    @Test
    void anular_conAbonosRegistrados_lanzaNegocioExceptionYNoModificaNada() {
        Venta venta = Venta.builder().id(1L).usuarioId(USUARIO_ID).totalVenta(new BigDecimal("10000"))
                .tipoPago(Venta.TipoPago.CREDITO).estado(Venta.EstadoVenta.ACTIVA)
                .items(Collections.emptyList()).build();
        Credito credito = Credito.builder().id(7L).ventaId(1L).usuarioId(USUARIO_ID)
                .montoTotal(new BigDecimal("10000")).montoPagado(new BigDecimal("2000"))
                .estado(Credito.EstadoCredito.PAGADO_PARCIAL).build();
        when(ventaRepositorio.findByIdAndUsuarioId(1L, USUARIO_ID)).thenReturn(Optional.of(venta));
        when(creditoRepositorio.findByVentaId(1L)).thenReturn(Optional.of(credito));

        assertThatThrownBy(() -> crearServicio(relojFijoEn(LocalDateTime.of(2026, 1, 10, 9, 0)))
                .anular(1L, USUARIO_ID))
                .isInstanceOf(NegocioException.class)
                .hasMessage("Esta venta tiene abonos registrados; gestiona el crédito primero");

        verify(ventaRepositorio, never()).save(any());
        verify(productoRepositorio, never()).save(any());
        verify(creditoRepositorio, never()).save(any());
    }

    @Test
    void anular_sinAbonos_revierteStockYAnulaElCredito() {
        ItemVenta item = ItemVenta.builder().id(100L).productoId(10L).nombreProducto("Comedero")
                .cantidad(4).precioUnitario(BigDecimal.TEN).subtotal(new BigDecimal("40")).build();
        Venta venta = Venta.builder().id(1L).usuarioId(USUARIO_ID).totalVenta(new BigDecimal("40"))
                .tipoPago(Venta.TipoPago.CREDITO).estado(Venta.EstadoVenta.ACTIVA)
                .items(List.of(item)).build();
        Producto producto = Producto.builder().id(10L).usuarioId(USUARIO_ID).nombre("Comedero")
                .precioVenta(BigDecimal.TEN).precioCompra(BigDecimal.ONE).stockActual(6).stockMinimo(1).build();
        Credito credito = Credito.builder().id(7L).ventaId(1L).usuarioId(USUARIO_ID)
                .montoTotal(new BigDecimal("40")).montoPagado(BigDecimal.ZERO)
                .estado(Credito.EstadoCredito.PENDIENTE).build();

        when(ventaRepositorio.findByIdAndUsuarioId(1L, USUARIO_ID)).thenReturn(Optional.of(venta));
        when(creditoRepositorio.findByVentaId(1L)).thenReturn(Optional.of(credito));
        when(productoRepositorio.findById(10L)).thenReturn(Optional.of(producto));
        when(productoRepositorio.save(any(Producto.class))).thenAnswer(inv -> inv.getArgument(0));
        when(ventaRepositorio.save(any(Venta.class))).thenAnswer(inv -> inv.getArgument(0));
        when(creditoRepositorio.save(any(Credito.class))).thenAnswer(inv -> inv.getArgument(0));

        VentaRespuestaDto resultado = crearServicio(relojFijoEn(LocalDateTime.of(2026, 1, 10, 9, 0)))
                .anular(1L, USUARIO_ID);

        assertThat(resultado.getEstado()).isEqualTo("ANULADA");

        ArgumentCaptor<Producto> productoCaptor = ArgumentCaptor.forClass(Producto.class);
        verify(productoRepositorio).save(productoCaptor.capture());
        assertThat(productoCaptor.getValue().getStockActual()).isEqualTo(10);

        ArgumentCaptor<Credito> creditoCaptor = ArgumentCaptor.forClass(Credito.class);
        verify(creditoRepositorio).save(creditoCaptor.capture());
        assertThat(creditoCaptor.getValue().getEstado()).isEqualTo(Credito.EstadoCredito.ANULADO);
    }
}
