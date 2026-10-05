package com.agrosig.inventario.servicio;

import com.agrosig.compartido.excepcion.NegocioException;
import com.agrosig.compartido.excepcion.RecursoNoEncontradoException;
import com.agrosig.inventario.modelo.dto.ProductoRequestDto;
import com.agrosig.inventario.modelo.dto.ProductoRespuestaDto;
import com.agrosig.inventario.modelo.entidad.Categoria;
import com.agrosig.inventario.modelo.entidad.Producto;
import com.agrosig.inventario.repositorio.CategoriaRepositorio;
import com.agrosig.inventario.repositorio.ProductoRepositorio;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ProductoServicioImplTest {

    private static final Long USUARIO_ID = 1L;

    @Mock
    private ProductoRepositorio productoRepositorio;
    @Mock
    private CategoriaRepositorio categoriaRepositorio;

    private ProductoServicioImpl servicio;

    @BeforeEach
    void configurar() {
        servicio = new ProductoServicioImpl(productoRepositorio, categoriaRepositorio);
    }

    private ProductoRequestDto dtoBase() {
        ProductoRequestDto dto = new ProductoRequestDto();
        dto.setNombre("Concentrado pollo engorde 40kg");
        dto.setPrecioCompra(new BigDecimal("85000"));
        dto.setPrecioVenta(new BigDecimal("95000"));
        dto.setStockActual(20);
        return dto;
    }

    @Test
    void crear_conNombreDuplicadoActivo_lanzaNegocioException() {
        ProductoRequestDto dto = dtoBase();
        when(productoRepositorio.existsByUsuarioIdAndNombreIgnoreCaseAndActivoTrue(USUARIO_ID, dto.getNombre()))
                .thenReturn(true);

        assertThatThrownBy(() -> servicio.crear(dto, USUARIO_ID))
                .isInstanceOf(NegocioException.class)
                .hasMessage("Ya tienes un producto con ese nombre");

        verify(productoRepositorio, never()).save(any());
    }

    @Test
    void crear_conCategoriaAjena_lanzaRecursoNoEncontrado() {
        ProductoRequestDto dto = dtoBase();
        dto.setCategoriaId(99L);
        when(productoRepositorio.existsByUsuarioIdAndNombreIgnoreCaseAndActivoTrue(USUARIO_ID, dto.getNombre()))
                .thenReturn(false);
        when(categoriaRepositorio.findByIdAndUsuarioId(99L, USUARIO_ID)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> servicio.crear(dto, USUARIO_ID))
                .isInstanceOf(RecursoNoEncontradoException.class);

        verify(productoRepositorio, never()).save(any());
    }

    @Test
    void crear_sinColision_guardaProductoDelUsuario() {
        ProductoRequestDto dto = dtoBase();
        when(productoRepositorio.existsByUsuarioIdAndNombreIgnoreCaseAndActivoTrue(USUARIO_ID, dto.getNombre()))
                .thenReturn(false);
        when(productoRepositorio.save(any(Producto.class))).thenAnswer(inv -> {
            Producto p = inv.getArgument(0);
            p.setId(1L);
            return p;
        });

        ProductoRespuestaDto resultado = servicio.crear(dto, USUARIO_ID);

        assertThat(resultado.getId()).isEqualTo(1L);
        assertThat(resultado.getNombre()).isEqualTo(dto.getNombre());
        assertThat(resultado.getEstado()).isEqualTo("NORMAL");

        ArgumentCaptor<Producto> captor = ArgumentCaptor.forClass(Producto.class);
        verify(productoRepositorio).save(captor.capture());
        assertThat(captor.getValue().getUsuarioId()).isEqualTo(USUARIO_ID);
    }

    @Test
    void obtenerPorId_conIdAjeno_lanzaRecursoNoEncontrado() {
        when(productoRepositorio.findByIdAndUsuarioId(5L, USUARIO_ID)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> servicio.obtenerPorId(5L, USUARIO_ID))
                .isInstanceOf(RecursoNoEncontradoException.class);
    }

    @Test
    void actualizar_sinCambiarNombre_noDisparaConflictoDeNombrePropio() {
        Producto existente = Producto.builder().id(2L).usuarioId(USUARIO_ID).nombre("Vitamina AD3")
                .precioCompra(new BigDecimal("10000")).precioVenta(new BigDecimal("15000"))
                .stockActual(5).stockMinimo(2).activo(true).build();
        ProductoRequestDto dto = dtoBase();
        dto.setNombre("Vitamina AD3");
        dto.setStockActual(8);

        when(productoRepositorio.findByIdAndUsuarioId(2L, USUARIO_ID)).thenReturn(Optional.of(existente));
        when(productoRepositorio.existsByUsuarioIdAndNombreIgnoreCaseAndActivoTrueAndIdNot(USUARIO_ID, "Vitamina AD3", 2L))
                .thenReturn(false);
        when(productoRepositorio.save(any(Producto.class))).thenAnswer(inv -> inv.getArgument(0));

        ProductoRespuestaDto resultado = servicio.actualizar(2L, dto, USUARIO_ID);

        assertThat(resultado.getStockActual()).isEqualTo(8);
        verify(productoRepositorio).existsByUsuarioIdAndNombreIgnoreCaseAndActivoTrueAndIdNot(USUARIO_ID, "Vitamina AD3", 2L);
    }

    @Test
    void actualizar_conNombreQueColisionaConOtroProducto_lanzaNegocioException() {
        Producto existente = Producto.builder().id(2L).usuarioId(USUARIO_ID).nombre("Vitamina AD3")
                .precioCompra(new BigDecimal("10000")).precioVenta(new BigDecimal("15000"))
                .stockActual(5).stockMinimo(2).activo(true).build();
        ProductoRequestDto dto = dtoBase();
        dto.setNombre("Bebedero plastico");

        when(productoRepositorio.findByIdAndUsuarioId(2L, USUARIO_ID)).thenReturn(Optional.of(existente));
        when(productoRepositorio.existsByUsuarioIdAndNombreIgnoreCaseAndActivoTrueAndIdNot(USUARIO_ID, "Bebedero plastico", 2L))
                .thenReturn(true);

        assertThatThrownBy(() -> servicio.actualizar(2L, dto, USUARIO_ID))
                .isInstanceOf(NegocioException.class)
                .hasMessage("Ya tienes un producto con ese nombre");

        verify(productoRepositorio, never()).save(any());
    }

    @Test
    void eliminar_marcaProductoComoInactivo() {
        Producto existente = Producto.builder().id(3L).usuarioId(USUARIO_ID).nombre("Comedero")
                .precioCompra(BigDecimal.ONE).precioVenta(BigDecimal.TEN).stockActual(1).stockMinimo(1).activo(true).build();
        when(productoRepositorio.findByIdAndUsuarioId(3L, USUARIO_ID)).thenReturn(Optional.of(existente));
        when(productoRepositorio.save(any(Producto.class))).thenAnswer(inv -> inv.getArgument(0));

        servicio.eliminar(3L, USUARIO_ID);

        ArgumentCaptor<Producto> captor = ArgumentCaptor.forClass(Producto.class);
        verify(productoRepositorio).save(captor.capture());
        assertThat(captor.getValue().isActivo()).isFalse();
    }

    @Test
    void eliminar_conIdAjeno_lanzaRecursoNoEncontrado() {
        when(productoRepositorio.findByIdAndUsuarioId(7L, USUARIO_ID)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> servicio.eliminar(7L, USUARIO_ID))
                .isInstanceOf(RecursoNoEncontradoException.class);

        verify(productoRepositorio, never()).save(any());
    }

    @Test
    void crear_conCategoriaValida_incluyeNombreDeCategoriaEnLaRespuesta() {
        ProductoRequestDto dto = dtoBase();
        dto.setCategoriaId(4L);
        Categoria categoria = Categoria.builder().id(4L).usuarioId(USUARIO_ID).nombre("Concentrados").activa(true).build();

        when(productoRepositorio.existsByUsuarioIdAndNombreIgnoreCaseAndActivoTrue(USUARIO_ID, dto.getNombre()))
                .thenReturn(false);
        when(categoriaRepositorio.findByIdAndUsuarioId(4L, USUARIO_ID)).thenReturn(Optional.of(categoria));
        when(productoRepositorio.save(any(Producto.class))).thenAnswer(inv -> {
            Producto p = inv.getArgument(0);
            p.setId(10L);
            return p;
        });

        ProductoRespuestaDto resultado = servicio.crear(dto, USUARIO_ID);

        assertThat(resultado.getCategoriaId()).isEqualTo(4L);
        assertThat(resultado.getCategoriaNombre()).isEqualTo("Concentrados");
    }

    @Test
    void obtenerPorId_conProductoYCategoria_devuelveNombreDeCategoria() {
        Producto producto = Producto.builder().id(1L).usuarioId(USUARIO_ID).nombre("Vacuna triple")
                .precioCompra(BigDecimal.TEN).precioVenta(new BigDecimal("20")).stockActual(5).stockMinimo(2)
                .activo(true).categoriaId(4L).build();
        Categoria categoria = Categoria.builder().id(4L).usuarioId(USUARIO_ID).nombre("Medicamentos y vacunas").activa(true).build();

        when(productoRepositorio.findByIdAndUsuarioId(1L, USUARIO_ID)).thenReturn(Optional.of(producto));
        when(categoriaRepositorio.findByIdAndUsuarioId(4L, USUARIO_ID)).thenReturn(Optional.of(categoria));

        ProductoRespuestaDto resultado = servicio.obtenerPorId(1L, USUARIO_ID);

        assertThat(resultado.getCategoriaNombre()).isEqualTo("Medicamentos y vacunas");
    }

    @Test
    void listarTodos_conBusquedaYCategoria_resuelveNombresDeCategoriaSinConsultarUnaPorUna() {
        Producto producto = Producto.builder().id(1L).usuarioId(USUARIO_ID).nombre("Concentrado cerdo 40kg")
                .precioCompra(BigDecimal.TEN).precioVenta(new BigDecimal("20")).stockActual(5).stockMinimo(2)
                .activo(true).categoriaId(4L).build();
        Categoria categoria = Categoria.builder().id(4L).usuarioId(USUARIO_ID).nombre("Concentrados").activa(true).build();

        when(productoRepositorio.buscar(USUARIO_ID, "cerdo", 4L)).thenReturn(List.of(producto));
        when(categoriaRepositorio.findByUsuarioId(USUARIO_ID)).thenReturn(List.of(categoria));

        List<ProductoRespuestaDto> resultado = servicio.listarTodos(USUARIO_ID, "cerdo", 4L);

        assertThat(resultado).hasSize(1);
        assertThat(resultado.get(0).getCategoriaNombre()).isEqualTo("Concentrados");
        verify(categoriaRepositorio, times(1)).findByUsuarioId(USUARIO_ID);
    }

    @Test
    void listarTodos_conBusquedaEnBlanco_laConvierteANullAntesDeConsultar() {
        when(productoRepositorio.buscar(eq(USUARIO_ID), isNull(), isNull())).thenReturn(List.of());
        when(categoriaRepositorio.findByUsuarioId(USUARIO_ID)).thenReturn(List.of());

        List<ProductoRespuestaDto> resultado = servicio.listarTodos(USUARIO_ID, "   ", null);

        assertThat(resultado).isEmpty();
        verify(productoRepositorio).buscar(eq(USUARIO_ID), isNull(), isNull());
    }

    @Test
    void listarConStockBajo_devuelveProductosConNombreDeCategoria() {
        Producto producto = Producto.builder().id(2L).usuarioId(USUARIO_ID).nombre("Vitamina AD3")
                .precioCompra(BigDecimal.ONE).precioVenta(BigDecimal.TEN).stockActual(1).stockMinimo(5)
                .activo(true).categoriaId(9L).build();
        Categoria categoria = Categoria.builder().id(9L).usuarioId(USUARIO_ID).nombre("Suplementos").activa(true).build();

        when(productoRepositorio.findProductosConStockBajo(USUARIO_ID)).thenReturn(List.of(producto));
        when(categoriaRepositorio.findByUsuarioId(USUARIO_ID)).thenReturn(List.of(categoria));

        List<ProductoRespuestaDto> resultado = servicio.listarConStockBajo(USUARIO_ID);

        assertThat(resultado).hasSize(1);
        assertThat(resultado.get(0).getEstado()).isEqualTo("STOCK_BAJO");
        assertThat(resultado.get(0).getCategoriaNombre()).isEqualTo("Suplementos");
    }
}
