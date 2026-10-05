package com.agrosig.usuarios.servicio;

import com.agrosig.compartido.excepcion.NegocioException;
import com.agrosig.seguridad.jwt.JwtProveedor;
import com.agrosig.usuarios.modelo.dto.AuthRespuestaDto;
import com.agrosig.usuarios.modelo.dto.LoginRequestDto;
import com.agrosig.usuarios.modelo.dto.RegistroRequestDto;
import com.agrosig.usuarios.modelo.entidad.Usuario;
import com.agrosig.usuarios.repositorio.UsuarioRepositorio;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AuthServicioImplTest {

    @Mock
    private UsuarioRepositorio usuarioRepositorio;
    @Mock
    private PasswordEncoder passwordEncoder;
    @Mock
    private JwtProveedor jwtProveedor;
    @Mock
    private AuthenticationManager authenticationManager;
    @Mock
    private Authentication authentication;

    private AuthServicioImpl servicio;

    @BeforeEach
    void configurar() {
        servicio = new AuthServicioImpl(usuarioRepositorio, passwordEncoder, jwtProveedor, authenticationManager);
    }

    private RegistroRequestDto registroDto() {
        RegistroRequestDto dto = new RegistroRequestDto();
        dto.setNombre("Carlos Martínez");
        dto.setEmail("carlos@agrosig.co");
        dto.setContrasena("ClaveSegura1");
        dto.setNombreNegocio("Agropecuaria Don Carlos");
        return dto;
    }

    @Test
    void registrar_sinCorreoDuplicado_creaElUsuarioYDevuelveElTokenGenerado() {
        RegistroRequestDto dto = registroDto();
        when(usuarioRepositorio.existsByEmail(dto.getEmail())).thenReturn(false);
        when(passwordEncoder.encode(dto.getContrasena())).thenReturn("hash-encriptado");
        when(usuarioRepositorio.save(any(Usuario.class))).thenAnswer(inv -> {
            Usuario u = inv.getArgument(0);
            u.setId(5L);
            return u;
        });
        when(authenticationManager.authenticate(any(UsernamePasswordAuthenticationToken.class))).thenReturn(authentication);
        when(jwtProveedor.generarToken(authentication)).thenReturn("token-generado");

        AuthRespuestaDto resultado = servicio.registrar(dto);

        assertThat(resultado.getToken()).isEqualTo("token-generado");
        assertThat(resultado.getTipo()).isEqualTo("Bearer");
        assertThat(resultado.getId()).isEqualTo(5L);
        assertThat(resultado.getNombre()).isEqualTo("Carlos Martínez");
        assertThat(resultado.getEmail()).isEqualTo("carlos@agrosig.co");
        assertThat(resultado.getNombreNegocio()).isEqualTo("Agropecuaria Don Carlos");

        ArgumentCaptor<Usuario> captor = ArgumentCaptor.forClass(Usuario.class);
        verify(usuarioRepositorio).save(captor.capture());
        assertThat(captor.getValue().getContrasena()).isEqualTo("hash-encriptado");
    }

    @Test
    void registrar_conCorreoDuplicado_lanzaNegocioExceptionYNoHaceNadaMas() {
        RegistroRequestDto dto = registroDto();
        when(usuarioRepositorio.existsByEmail(dto.getEmail())).thenReturn(true);

        assertThatThrownBy(() -> servicio.registrar(dto))
                .isInstanceOf(NegocioException.class)
                .hasMessage("Este correo ya tiene una cuenta registrada");

        verify(usuarioRepositorio, never()).save(any());
        verifyNoInteractions(passwordEncoder, jwtProveedor, authenticationManager);
    }

    @Test
    void login_conCredencialesCorrectas_devuelveElTokenGenerado() {
        LoginRequestDto dto = new LoginRequestDto();
        dto.setEmail("carlos@agrosig.co");
        dto.setContrasena("ClaveSegura1");

        Usuario usuario = Usuario.builder().id(5L).nombre("Carlos Martínez").email("carlos@agrosig.co")
                .contrasena("hash-encriptado").nombreNegocio("Agropecuaria Don Carlos").build();

        when(authenticationManager.authenticate(any(UsernamePasswordAuthenticationToken.class))).thenReturn(authentication);
        when(usuarioRepositorio.findByEmail("carlos@agrosig.co")).thenReturn(Optional.of(usuario));
        when(jwtProveedor.generarToken(authentication)).thenReturn("token-login");

        AuthRespuestaDto resultado = servicio.login(dto);

        assertThat(resultado.getToken()).isEqualTo("token-login");
        assertThat(resultado.getId()).isEqualTo(5L);
    }

    @Test
    void login_conCredencialesInvalidas_propagaLaExcepcionSinAtraparla() {
        LoginRequestDto dto = new LoginRequestDto();
        dto.setEmail("carlos@agrosig.co");
        dto.setContrasena("clave-incorrecta");

        when(authenticationManager.authenticate(any(UsernamePasswordAuthenticationToken.class)))
                .thenThrow(new BadCredentialsException("Bad credentials"));

        assertThatThrownBy(() -> servicio.login(dto))
                .isInstanceOf(BadCredentialsException.class);

        verifyNoInteractions(usuarioRepositorio, jwtProveedor);
    }
}
