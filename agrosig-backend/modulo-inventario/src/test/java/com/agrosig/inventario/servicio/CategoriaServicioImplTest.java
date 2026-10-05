package com.agrosig.inventario.servicio;

import com.agrosig.compartido.excepcion.NegocioException;
import com.agrosig.compartido.excepcion.RecursoNoEncontradoException;
import com.agrosig.inventario.modelo.dto.CategoriaRequestDto;
import com.agrosig.inventario.modelo.dto.CategoriaRespuestaDto;
import com.agrosig.inventario.modelo.entidad.Categoria;
import com.agrosig.inventario.repositorio.CategoriaRepositorio;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class CategoriaServicioImplTest {

    private static final Long USUARIO_ID = 1L;

    @Mock
    private CategoriaRepositorio categoriaRepositorio;

    private CategoriaServicioImpl servicio;

    @BeforeEach
    void configurar() {
        servicio = new CategoriaServicioImpl(categoriaRepositorio);
    }

    @Test
    void crear_sinColision_creaCategoriaNueva() {
        CategoriaRequestDto dto = new CategoriaRequestDto();
        dto.setNombre("Concentrados");
        dto.setDescripcion("Alimento para pollos y cerdos");

        when(categoriaRepositorio.findByUsuarioIdAndNombreIgnoreCase(USUARIO_ID, "Concentrados"))
                .thenReturn(Optional.empty());
        when(categoriaRepositorio.save(any(Categoria.class))).thenAnswer(inv -> {
            Categoria c = inv.getArgument(0);
            c.setId(10L);
            return c;
        });

        CategoriaRespuestaDto resultado = servicio.crear(dto, USUARIO_ID);

        assertThat(resultado.getId()).isEqualTo(10L);
        assertThat(resultado.getNombre()).isEqualTo("Concentrados");
        assertThat(resultado.getDescripcion()).isEqualTo("Alimento para pollos y cerdos");
        assertThat(resultado.isActiva()).isTrue();

        ArgumentCaptor<Categoria> captor = ArgumentCaptor.forClass(Categoria.class);
        verify(categoriaRepositorio).save(captor.capture());
        assertThat(captor.getValue().getUsuarioId()).isEqualTo(USUARIO_ID);
    }

    @Test
    void crear_conNombreDuplicadoActiva_lanzaNegocioException() {
        CategoriaRequestDto dto = new CategoriaRequestDto();
        dto.setNombre("Concentrados");

        Categoria existente = Categoria.builder().id(5L).usuarioId(USUARIO_ID).nombre("Concentrados").activa(true).build();
        when(categoriaRepositorio.findByUsuarioIdAndNombreIgnoreCase(USUARIO_ID, "Concentrados"))
                .thenReturn(Optional.of(existente));

        assertThatThrownBy(() -> servicio.crear(dto, USUARIO_ID))
                .isInstanceOf(NegocioException.class)
                .hasMessage("Ya tienes una categoría con ese nombre");

        verify(categoriaRepositorio, never()).save(any());
    }

    @Test
    void crear_conNombreDeCategoriaInactiva_laReactivaEnVezDeCrearUnaNueva() {
        CategoriaRequestDto dto = new CategoriaRequestDto();
        dto.setNombre("Concentrados");
        dto.setDescripcion("Descripción nueva");

        Categoria inactiva = Categoria.builder().id(7L).usuarioId(USUARIO_ID).nombre("Concentrados")
                .descripcion("Descripción vieja").activa(false).build();
        when(categoriaRepositorio.findByUsuarioIdAndNombreIgnoreCase(USUARIO_ID, "Concentrados"))
                .thenReturn(Optional.of(inactiva));
        when(categoriaRepositorio.save(any(Categoria.class))).thenAnswer(inv -> inv.getArgument(0));

        CategoriaRespuestaDto resultado = servicio.crear(dto, USUARIO_ID);

        assertThat(resultado.getId()).isEqualTo(7L);
        assertThat(resultado.isActiva()).isTrue();
        assertThat(resultado.getDescripcion()).isEqualTo("Descripción nueva");

        ArgumentCaptor<Categoria> captor = ArgumentCaptor.forClass(Categoria.class);
        verify(categoriaRepositorio).save(captor.capture());
        assertThat(captor.getValue().getId()).isEqualTo(7L);
        assertThat(captor.getValue().isActiva()).isTrue();
    }

    @Test
    void actualizar_sinColision_actualizaNombreYDescripcion() {
        CategoriaRequestDto dto = new CategoriaRequestDto();
        dto.setNombre("Medicamentos y vacunas");
        dto.setDescripcion("Nueva descripción");

        Categoria categoria = Categoria.builder().id(3L).usuarioId(USUARIO_ID).nombre("Medicamentos")
                .descripcion("Vieja").activa(true).build();
        when(categoriaRepositorio.findByIdAndUsuarioId(3L, USUARIO_ID)).thenReturn(Optional.of(categoria));
        when(categoriaRepositorio.findByUsuarioIdAndNombreIgnoreCaseAndIdNot(USUARIO_ID, "Medicamentos y vacunas", 3L))
                .thenReturn(Optional.empty());
        when(categoriaRepositorio.save(any(Categoria.class))).thenAnswer(inv -> inv.getArgument(0));

        CategoriaRespuestaDto resultado = servicio.actualizar(3L, dto, USUARIO_ID);

        assertThat(resultado.getNombre()).isEqualTo("Medicamentos y vacunas");
        assertThat(resultado.getDescripcion()).isEqualTo("Nueva descripción");
    }

    @Test
    void actualizar_conIdAjeno_lanzaRecursoNoEncontrado() {
        CategoriaRequestDto dto = new CategoriaRequestDto();
        dto.setNombre("Cualquiera");

        when(categoriaRepositorio.findByIdAndUsuarioId(99L, USUARIO_ID)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> servicio.actualizar(99L, dto, USUARIO_ID))
                .isInstanceOf(RecursoNoEncontradoException.class);

        verify(categoriaRepositorio, never()).save(any());
    }

    @Test
    void actualizar_conNombreQueColisionaConOtraCategoria_lanzaNegocioException() {
        CategoriaRequestDto dto = new CategoriaRequestDto();
        dto.setNombre("Suplementos");

        Categoria categoria = Categoria.builder().id(3L).usuarioId(USUARIO_ID).nombre("Insumos").activa(true).build();
        Categoria otra = Categoria.builder().id(8L).usuarioId(USUARIO_ID).nombre("Suplementos").activa(true).build();
        when(categoriaRepositorio.findByIdAndUsuarioId(3L, USUARIO_ID)).thenReturn(Optional.of(categoria));
        when(categoriaRepositorio.findByUsuarioIdAndNombreIgnoreCaseAndIdNot(USUARIO_ID, "Suplementos", 3L))
                .thenReturn(Optional.of(otra));

        assertThatThrownBy(() -> servicio.actualizar(3L, dto, USUARIO_ID))
                .isInstanceOf(NegocioException.class)
                .hasMessage("Ya tienes una categoría con ese nombre");

        verify(categoriaRepositorio, never()).save(any());
    }

    @Test
    void listar_devuelveSoloCategoriasActivasDelUsuario() {
        Categoria categoria = Categoria.builder().id(1L).usuarioId(USUARIO_ID).nombre("Concentrados").activa(true).build();
        when(categoriaRepositorio.findByUsuarioIdAndActivaTrueOrderByNombre(USUARIO_ID)).thenReturn(List.of(categoria));

        List<CategoriaRespuestaDto> resultado = servicio.listar(USUARIO_ID);

        assertThat(resultado).hasSize(1);
        assertThat(resultado.get(0).getNombre()).isEqualTo("Concentrados");
    }

    @Test
    void eliminar_marcaCategoriaComoInactiva() {
        Categoria categoria = Categoria.builder().id(5L).usuarioId(USUARIO_ID).nombre("Insumos y equipos").activa(true).build();
        when(categoriaRepositorio.findByIdAndUsuarioId(5L, USUARIO_ID)).thenReturn(Optional.of(categoria));
        when(categoriaRepositorio.save(any(Categoria.class))).thenAnswer(inv -> inv.getArgument(0));

        servicio.eliminar(5L, USUARIO_ID);

        ArgumentCaptor<Categoria> captor = ArgumentCaptor.forClass(Categoria.class);
        verify(categoriaRepositorio).save(captor.capture());
        assertThat(captor.getValue().isActiva()).isFalse();
    }

    @Test
    void eliminar_conIdAjeno_lanzaRecursoNoEncontrado() {
        when(categoriaRepositorio.findByIdAndUsuarioId(6L, USUARIO_ID)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> servicio.eliminar(6L, USUARIO_ID))
                .isInstanceOf(RecursoNoEncontradoException.class);

        verify(categoriaRepositorio, never()).save(any());
    }
}
