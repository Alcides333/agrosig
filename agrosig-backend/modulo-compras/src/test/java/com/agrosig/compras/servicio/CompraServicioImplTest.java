package com.agrosig.compras.servicio;

import com.agrosig.compartido.excepcion.NegocioException;
import com.agrosig.compartido.excepcion.RecursoNoEncontradoException;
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
import java.util.Collections;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class CompraServicioImplTest {

    private static final ZoneId ZONA_BOGOTA = ZoneId.of("America/Bogota");
    private static final Long USUARIO_ID = 1L;
    private static final LocalDateTime AHORA = LocalDateTime.of(2026, 10, 24, 9, 30);

    @Mock
    private CompraRepositorio compraRepositorio;
    @Mock
    private ProveedorRepositorio proveedorRepositorio;
    @Mock
    private ProductoRepositorio productoRepositorio;

    private CompraServicioImpl servicio;

    @BeforeEach
    void setUp() {
        Clock reloj = Clock.fixed(AHORA.atZone(ZONA_BOGOTA).toInstant(), ZONA_BOGOTA);
        servicio = new CompraServicioImpl(compraRepositorio, proveedorRepositorio, productoRepositorio, reloj);
    }

    private Producto producto(Long id, int stock, String costo, boolean activo) {
        return Producto.builder().id(id).nombre("Producto " + id).usuarioId(USUARIO_ID)
                .stockActual(stock).stockMinimo(5).precioCompra(new BigDecimal(costo))
                .precioVenta(new BigDecimal("99000")).activo(activo).build();
    }

    private Proveedor proveedor(boolean activo) {
        return Proveedor.builder().id(7L).usuarioId(USUARIO_ID).nombre("Distribuidora del Sinú")
                .activo(activo).fechaCreacion(AHORA).build();
    }

    private ItemCompraRequestDto item(Long productoId, int cantidad, String precio) {
        ItemCompraRequestDto i = new ItemCompraRequestDto();
        i.setProductoId(productoId);
        i.setCantidad(cantidad);
        i.setPrecioUnitario(new BigDecimal(precio));
        return i;
    }

    private CompraRequestDto request(Long proveedorId, ItemCompraRequestDto... items) {
        CompraRequestDto dto = new CompraRequestDto();
        dto.setProveedorId(proveedorId);
        dto.setObservaciones("Pedido semanal");
        dto.setItems(List.of(items));
        return dto;
    }

    private void compraSeGuardaConId() {
        when(compraRepositorio.save(any(Compra.class))).thenAnswer(inv -> {
            Compra c = inv.getArgument(0);
            c.setId(100L);
            return c;
        });
    }

    @Test
    void registrar_conProveedor_subeStockActualizaCostoYCalculaTotal() {
        Producto p = producto(10L, 10, "3000", true);
        when(proveedorRepositorio.findByIdAndUsuarioId(7L, USUARIO_ID)).thenReturn(Optional.of(proveedor(true)));
        when(productoRepositorio.findByIdAndUsuarioId(10L, USUARIO_ID)).thenReturn(Optional.of(p));
        compraSeGuardaConId();

        CompraRespuestaDto r = servicio.registrar(request(7L, item(10L, 5, "3500")), USUARIO_ID);

        assertThat(p.getStockActual()).isEqualTo(15);
        assertThat(p.getPrecioCompra()).isEqualByComparingTo("3500");
        verify(productoRepositorio).save(p);
        assertThat(r.getId()).isEqualTo(100L);
        assertThat(r.getTotal()).isEqualByComparingTo("17500");
        assertThat(r.getFechaCompra()).isEqualTo(AHORA);
        assertThat(r.getProveedorId()).isEqualTo(7L);
        assertThat(r.getProveedorNombre()).isEqualTo("Distribuidora del Sinú");
        assertThat(r.getObservaciones()).isEqualTo("Pedido semanal");
        assertThat(r.getItems()).hasSize(1);
        assertThat(r.getItems().get(0).getSubtotal()).isEqualByComparingTo("17500");
        assertThat(r.getItems().get(0).getNombreProducto()).isEqualTo("Producto 10");
    }

    @Test
    void registrar_sinProveedor_noConsultaProveedoresYQuedaSinProveedor() {
        Producto p = producto(10L, 0, "3000", true);
        when(productoRepositorio.findByIdAndUsuarioId(10L, USUARIO_ID)).thenReturn(Optional.of(p));
        compraSeGuardaConId();

        CompraRespuestaDto r = servicio.registrar(request(null, item(10L, 2, "2800")), USUARIO_ID);

        verify(proveedorRepositorio, never()).findByIdAndUsuarioId(anyLong(), anyLong());
        assertThat(r.getProveedorId()).isNull();
        assertThat(r.getProveedorNombre()).isNull();
        assertThat(p.getStockActual()).isEqualTo(2);
    }

    @Test
    void registrar_variosItems_actualizaCadaProductoYEnlazaItemsConLaCompra() {
        Producto a = producto(10L, 1, "3000", true);
        Producto b = producto(11L, 4, "12000", true);
        when(productoRepositorio.findByIdAndUsuarioId(10L, USUARIO_ID)).thenReturn(Optional.of(a));
        when(productoRepositorio.findByIdAndUsuarioId(11L, USUARIO_ID)).thenReturn(Optional.of(b));
        compraSeGuardaConId();

        CompraRespuestaDto r = servicio.registrar(
                request(null, item(10L, 10, "83000.50"), item(11L, 5, "12000")), USUARIO_ID);

        assertThat(a.getStockActual()).isEqualTo(11);
        assertThat(b.getStockActual()).isEqualTo(9);
        assertThat(a.getPrecioCompra()).isEqualByComparingTo("83000.50");
        assertThat(r.getTotal()).isEqualByComparingTo("890005.00");

        ArgumentCaptor<Compra> captor = ArgumentCaptor.forClass(Compra.class);
        verify(compraRepositorio).save(captor.capture());
        Compra guardada = captor.getValue();
        assertThat(guardada.getUsuarioId()).isEqualTo(USUARIO_ID);
        assertThat(guardada.getItems()).extracting(ItemCompra::getCompra).containsOnly(guardada);
    }

    @Test
    void registrar_proveedorDeOtroUsuario_lanza404SinTocarNada() {
        when(proveedorRepositorio.findByIdAndUsuarioId(7L, USUARIO_ID)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> servicio.registrar(request(7L, item(10L, 1, "1000")), USUARIO_ID))
                .isInstanceOf(RecursoNoEncontradoException.class);
        verify(productoRepositorio, never()).save(any());
        verify(compraRepositorio, never()).save(any());
    }

    @Test
    void registrar_proveedorDesactivado_lanza409() {
        when(proveedorRepositorio.findByIdAndUsuarioId(7L, USUARIO_ID)).thenReturn(Optional.of(proveedor(false)));

        assertThatThrownBy(() -> servicio.registrar(request(7L, item(10L, 1, "1000")), USUARIO_ID))
                .isInstanceOf(NegocioException.class)
                .hasMessageContaining("proveedor está desactivado");
        verify(compraRepositorio, never()).save(any());
    }

    @Test
    void registrar_productoDeOtroUsuario_lanza404() {
        when(productoRepositorio.findByIdAndUsuarioId(10L, USUARIO_ID)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> servicio.registrar(request(null, item(10L, 1, "1000")), USUARIO_ID))
                .isInstanceOf(RecursoNoEncontradoException.class);
        verify(compraRepositorio, never()).save(any());
    }

    @Test
    void registrar_productoDesactivado_lanza409() {
        when(productoRepositorio.findByIdAndUsuarioId(10L, USUARIO_ID))
                .thenReturn(Optional.of(producto(10L, 3, "1000", false)));

        assertThatThrownBy(() -> servicio.registrar(request(null, item(10L, 1, "1000")), USUARIO_ID))
                .isInstanceOf(NegocioException.class)
                .hasMessageContaining("Producto 10")
                .hasMessageContaining("desactivado");
        verify(compraRepositorio, never()).save(any());
    }

    @Test
    void registrar_segundoItemDesactivado_noTocaElStockDelPrimeroNiGuardaLaCompra() {
        Producto valido = producto(10L, 10, "3000", true);
        when(productoRepositorio.findByIdAndUsuarioId(10L, USUARIO_ID)).thenReturn(Optional.of(valido));
        when(productoRepositorio.findByIdAndUsuarioId(11L, USUARIO_ID))
                .thenReturn(Optional.of(producto(11L, 3, "1000", false)));

        assertThatThrownBy(() -> servicio.registrar(
                request(null, item(10L, 5, "3500"), item(11L, 1, "1000")), USUARIO_ID))
                .isInstanceOf(NegocioException.class);

        assertThat(valido.getStockActual()).isEqualTo(10);
        assertThat(valido.getPrecioCompra()).isEqualByComparingTo("3000");
        verify(productoRepositorio, never()).save(any());
        verify(compraRepositorio, never()).save(any());
    }

    @Test
    void registrar_totalQueNoCabeEnLaColumna_lanza409SinGuardar() {
        when(productoRepositorio.findByIdAndUsuarioId(10L, USUARIO_ID))
                .thenReturn(Optional.of(producto(10L, 0, "1000", true)));

        assertThatThrownBy(() -> servicio.registrar(request(null, item(10L, 100000, "99999999.99")), USUARIO_ID))
                .isInstanceOf(NegocioException.class)
                .hasMessageContaining("demasiado grande");
        verify(compraRepositorio, never()).save(any());
    }

    @Test
    void registrar_stockQueDesbordaElEntero_lanza409() {
        when(productoRepositorio.findByIdAndUsuarioId(10L, USUARIO_ID))
                .thenReturn(Optional.of(producto(10L, Integer.MAX_VALUE - 1, "1000", true)));

        assertThatThrownBy(() -> servicio.registrar(request(null, item(10L, 2, "1")), USUARIO_ID))
                .isInstanceOf(NegocioException.class)
                .hasMessageContaining("máximo permitido");
        verify(compraRepositorio, never()).save(any());
    }

    @Test
    void listar_conFechas_convierteHastaEnInicioDelDiaSiguiente() {
        when(compraRepositorio.buscar(USUARIO_ID, LocalDate.of(2026, 10, 1).atStartOfDay(),
                LocalDate.of(2026, 10, 25).atStartOfDay(), 7L)).thenReturn(Collections.emptyList());

        assertThat(servicio.listar(USUARIO_ID, LocalDate.of(2026, 10, 1), LocalDate.of(2026, 10, 24), 7L)).isEmpty();
    }

    @Test
    void listar_sinFiltros_pasaNulosYMapeaResultados() {
        Compra c = Compra.builder().id(5L).usuarioId(USUARIO_ID).total(new BigDecimal("1000"))
                .fechaCompra(AHORA).build();
        when(compraRepositorio.buscar(USUARIO_ID, null, null, null)).thenReturn(List.of(c));

        List<CompraRespuestaDto> r = servicio.listar(USUARIO_ID, null, null, null);

        assertThat(r).extracting(CompraRespuestaDto::getId).containsExactly(5L);
        verify(compraRepositorio).buscar(any(), isNull(), isNull(), isNull());
    }

    @Test
    void obtenerPorId_delUsuario_devuelveDetalle() {
        Compra c = Compra.builder().id(5L).usuarioId(USUARIO_ID).total(new BigDecimal("1000"))
                .fechaCompra(AHORA).proveedor(proveedor(true)).build();
        when(compraRepositorio.findByIdAndUsuarioId(5L, USUARIO_ID)).thenReturn(Optional.of(c));

        assertThat(servicio.obtenerPorId(5L, USUARIO_ID).getProveedorId()).isEqualTo(7L);
    }

    @Test
    void obtenerPorId_deOtroUsuario_lanza404() {
        when(compraRepositorio.findByIdAndUsuarioId(5L, USUARIO_ID)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> servicio.obtenerPorId(5L, USUARIO_ID))
                .isInstanceOf(RecursoNoEncontradoException.class);
    }
}
