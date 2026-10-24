package com.agrosig.creditos.servicio;

import com.agrosig.creditos.modelo.dto.ClienteRequestDto;
import com.agrosig.creditos.modelo.dto.ClienteRespuestaDto;
import com.agrosig.creditos.modelo.entidad.Cliente;
import com.agrosig.creditos.repositorio.ClienteRepositorio;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.agrosig.compartido.excepcion.RecursoNoEncontradoException;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ClienteServicioImplTest {

    private static final Long USUARIO_ID = 1L;

    @Mock
    private ClienteRepositorio clienteRepositorio;

    private ClienteServicioImpl servicio;

    @BeforeEach
    void configurar() {
        servicio = new ClienteServicioImpl(clienteRepositorio);
    }

    @Test
    void crear_guardaElClienteConElUsuarioCorrectoYDevuelveElDto() {
        ClienteRequestDto dto = new ClienteRequestDto();
        dto.setNombre("Juan Pérez");
        dto.setTelefono("3001234567");

        when(clienteRepositorio.save(any(Cliente.class))).thenAnswer(inv -> {
            Cliente c = inv.getArgument(0);
            c.setId(7L);
            return c;
        });

        ClienteRespuestaDto resultado = servicio.crear(dto, USUARIO_ID);

        assertThat(resultado.getId()).isEqualTo(7L);
        assertThat(resultado.getNombre()).isEqualTo("Juan Pérez");
        assertThat(resultado.getTelefono()).isEqualTo("3001234567");
        assertThat(resultado.isActivo()).isTrue();

        ArgumentCaptor<Cliente> captor = ArgumentCaptor.forClass(Cliente.class);
        verify(clienteRepositorio).save(captor.capture());
        assertThat(captor.getValue().getUsuarioId()).isEqualTo(USUARIO_ID);
    }

    @Test
    void listar_devuelveSoloClientesActivosDelUsuarioOrdenadosPorNombre() {
        Cliente cliente = Cliente.builder().id(3L).usuarioId(USUARIO_ID).nombre("Ana Gómez")
                .telefono("3009876543").activo(true).build();
        when(clienteRepositorio.findByUsuarioIdAndActivoTrueOrderByNombre(USUARIO_ID)).thenReturn(List.of(cliente));

        List<ClienteRespuestaDto> resultado = servicio.listar(USUARIO_ID);

        assertThat(resultado).hasSize(1);
        assertThat(resultado.get(0).getNombre()).isEqualTo("Ana Gómez");
        verify(clienteRepositorio).findByUsuarioIdAndActivoTrueOrderByNombre(USUARIO_ID);
    }

    private ClienteRequestDto request(String nombre, String telefono) {
        ClienteRequestDto dto = new ClienteRequestDto();
        dto.setNombre(nombre);
        dto.setTelefono(telefono);
        return dto;
    }

    @Test
    void actualizar_clientePropio_cambiaNombreYTelefono() {
        Cliente cliente = Cliente.builder().id(3L).usuarioId(USUARIO_ID).nombre("Ana")
                .telefono("300").activo(true).build();
        when(clienteRepositorio.findByIdAndUsuarioId(3L, USUARIO_ID)).thenReturn(Optional.of(cliente));
        when(clienteRepositorio.save(any(Cliente.class))).thenAnswer(inv -> inv.getArgument(0));

        ClienteRespuestaDto resultado = servicio.actualizar(3L, request("  Ana Gómez ", "3009876543"), USUARIO_ID);

        assertThat(resultado.getNombre()).isEqualTo("Ana Gómez");
        assertThat(resultado.getTelefono()).isEqualTo("3009876543");
        ArgumentCaptor<Cliente> captor = ArgumentCaptor.forClass(Cliente.class);
        verify(clienteRepositorio).save(captor.capture());
        assertThat(captor.getValue().getUsuarioId()).isEqualTo(USUARIO_ID);
        assertThat(captor.getValue().getId()).isEqualTo(3L);
    }

    @Test
    void actualizar_clienteAjeno_lanzaRecursoNoEncontrado() {
        when(clienteRepositorio.findByIdAndUsuarioId(3L, USUARIO_ID)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> servicio.actualizar(3L, request("Ana", null), USUARIO_ID))
                .isInstanceOf(RecursoNoEncontradoException.class);

        verify(clienteRepositorio, never()).save(any());
    }

    @Test
    void actualizar_clienteInactivo_lanzaRecursoNoEncontrado() {
        Cliente inactivo = Cliente.builder().id(3L).usuarioId(USUARIO_ID).nombre("Ana").activo(false).build();
        when(clienteRepositorio.findByIdAndUsuarioId(3L, USUARIO_ID)).thenReturn(Optional.of(inactivo));

        assertThatThrownBy(() -> servicio.actualizar(3L, request("Ana", null), USUARIO_ID))
                .isInstanceOf(RecursoNoEncontradoException.class);

        verify(clienteRepositorio, never()).save(any());
    }
}
