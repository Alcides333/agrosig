package com.agrosig.compras.servicio;

import com.agrosig.compartido.excepcion.RecursoNoEncontradoException;
import com.agrosig.compras.modelo.dto.ProveedorRequestDto;
import com.agrosig.compras.modelo.dto.ProveedorRespuestaDto;
import com.agrosig.compras.modelo.entidad.Proveedor;
import com.agrosig.compras.repositorio.ProveedorRepositorio;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Clock;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ProveedorServicioImplTest {

    private static final ZoneId ZONA_BOGOTA = ZoneId.of("America/Bogota");
    private static final Long USUARIO_ID = 1L;
    private static final LocalDateTime AHORA = LocalDateTime.of(2026, 10, 24, 9, 30);

    @Mock
    private ProveedorRepositorio proveedorRepositorio;

    private ProveedorServicioImpl servicio;

    @BeforeEach
    void setUp() {
        Clock reloj = Clock.fixed(AHORA.atZone(ZONA_BOGOTA).toInstant(), ZONA_BOGOTA);
        servicio = new ProveedorServicioImpl(proveedorRepositorio, reloj);
    }

    private ProveedorRequestDto request(String nombre) {
        ProveedorRequestDto dto = new ProveedorRequestDto();
        dto.setNombre(nombre);
        dto.setTelefono("3001234567");
        dto.setProductosQueSuministra("Concentrados");
        return dto;
    }

    private Proveedor existente() {
        return Proveedor.builder().id(3L).usuarioId(USUARIO_ID).nombre("Viejo").activo(true)
                .fechaCreacion(AHORA.minusDays(10)).build();
    }

    @Test
    void crear_asignaUsuarioFechaDelRelojYActivo() {
        when(proveedorRepositorio.save(any(Proveedor.class))).thenAnswer(inv -> inv.getArgument(0));

        ProveedorRespuestaDto r = servicio.crear(request("  Distribuidora del Sinú "), USUARIO_ID);

        ArgumentCaptor<Proveedor> captor = ArgumentCaptor.forClass(Proveedor.class);
        verify(proveedorRepositorio).save(captor.capture());
        assertThat(captor.getValue().getUsuarioId()).isEqualTo(USUARIO_ID);
        assertThat(r.getNombre()).isEqualTo("Distribuidora del Sinú");
        assertThat(r.getFechaCreacion()).isEqualTo(AHORA);
        assertThat(r.isActivo()).isTrue();
    }

    @Test
    void listar_devuelveSoloLosActivosDelUsuario() {
        when(proveedorRepositorio.findByUsuarioIdAndActivoTrueOrderByNombre(USUARIO_ID))
                .thenReturn(List.of(existente()));

        assertThat(servicio.listar(USUARIO_ID)).extracting(ProveedorRespuestaDto::getId).containsExactly(3L);
    }

    @Test
    void actualizar_delUsuario_cambiaLosDatos() {
        Proveedor p = existente();
        when(proveedorRepositorio.findByIdAndUsuarioId(3L, USUARIO_ID)).thenReturn(Optional.of(p));
        when(proveedorRepositorio.save(p)).thenReturn(p);

        ProveedorRespuestaDto r = servicio.actualizar(3L, request("Nuevo nombre"), USUARIO_ID);

        assertThat(r.getNombre()).isEqualTo("Nuevo nombre");
        assertThat(r.getTelefono()).isEqualTo("3001234567");
        assertThat(r.getProductosQueSuministra()).isEqualTo("Concentrados");
    }

    @Test
    void actualizar_deOtroUsuario_lanza404() {
        when(proveedorRepositorio.findByIdAndUsuarioId(3L, USUARIO_ID)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> servicio.actualizar(3L, request("X"), USUARIO_ID))
                .isInstanceOf(RecursoNoEncontradoException.class);
        verify(proveedorRepositorio, never()).save(any());
    }

    @Test
    void eliminar_delUsuario_esSoftDelete() {
        Proveedor p = existente();
        when(proveedorRepositorio.findByIdAndUsuarioId(3L, USUARIO_ID)).thenReturn(Optional.of(p));

        servicio.eliminar(3L, USUARIO_ID);

        assertThat(p.isActivo()).isFalse();
        verify(proveedorRepositorio).save(p);
    }

    @Test
    void eliminar_deOtroUsuario_lanza404() {
        when(proveedorRepositorio.findByIdAndUsuarioId(3L, USUARIO_ID)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> servicio.eliminar(3L, USUARIO_ID))
                .isInstanceOf(RecursoNoEncontradoException.class);
        verify(proveedorRepositorio, never()).save(any());
    }
}
