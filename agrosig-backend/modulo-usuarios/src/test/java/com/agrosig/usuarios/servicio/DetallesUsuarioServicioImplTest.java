package com.agrosig.usuarios.servicio;

import com.agrosig.usuarios.modelo.entidad.Usuario;
import com.agrosig.usuarios.repositorio.UsuarioRepositorio;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UsernameNotFoundException;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class DetallesUsuarioServicioImplTest {

    @Mock
    private UsuarioRepositorio usuarioRepositorio;

    private DetallesUsuarioServicioImpl servicio;

    @BeforeEach
    void configurar() {
        servicio = new DetallesUsuarioServicioImpl(usuarioRepositorio);
    }

    @Test
    void loadUserByUsername_conCorreoExistente_devuelveUsuarioPrincipalConLosDatosReales() {
        Usuario usuario = Usuario.builder().id(5L).email("carlos@agrosig.co").contrasena("hash-encriptado").build();
        when(usuarioRepositorio.findByEmail("carlos@agrosig.co")).thenReturn(Optional.of(usuario));

        UserDetails resultado = servicio.loadUserByUsername("carlos@agrosig.co");

        assertThat(resultado.getUsername()).isEqualTo("carlos@agrosig.co");
        assertThat(resultado.getPassword()).isEqualTo("hash-encriptado");
    }

    @Test
    void loadUserByUsername_conCorreoInexistente_lanzaUsernameNotFoundException() {
        when(usuarioRepositorio.findByEmail("nadie@agrosig.co")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> servicio.loadUserByUsername("nadie@agrosig.co"))
                .isInstanceOf(UsernameNotFoundException.class);
    }
}
