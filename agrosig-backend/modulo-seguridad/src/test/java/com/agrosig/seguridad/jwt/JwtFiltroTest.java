package com.agrosig.seguridad.jwt;

import com.agrosig.seguridad.servicio.DetallesUsuarioServicio;
import jakarta.servlet.FilterChain;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.userdetails.UserDetails;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.*;

/**
 * SecurityContextHolder es ThreadLocal y Surefire corre las clases de este modulo
 * en un solo hilo: se limpia en @BeforeEach Y @AfterEach para no contaminar otras pruebas.
 */
@ExtendWith(MockitoExtension.class)
class JwtFiltroTest {

    @Mock
    private JwtProveedor jwtProveedor;
    @Mock
    private DetallesUsuarioServicio detallesUsuarioServicio;
    @Mock
    private HttpServletRequest request;
    @Mock
    private HttpServletResponse response;
    @Mock
    private FilterChain filterChain;

    private JwtFiltro filtro;

    @BeforeEach
    void configurar() {
        SecurityContextHolder.clearContext();
        filtro = new JwtFiltro(jwtProveedor, detallesUsuarioServicio);
    }

    @AfterEach
    void limpiar() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void sinHeaderAuthorization_continuaLaCadenaSinAutenticar() throws Exception {
        when(request.getHeader("Authorization")).thenReturn(null);

        filtro.doFilterInternal(request, response, filterChain);

        verifyNoInteractions(jwtProveedor, detallesUsuarioServicio);
        verify(filterChain).doFilter(request, response);
        assertThat(SecurityContextHolder.getContext().getAuthentication()).isNull();
    }

    @Test
    void conTokenInvalido_noAutenticaYContinuaLaCadena() throws Exception {
        when(request.getHeader("Authorization")).thenReturn("Bearer token-invalido");
        when(jwtProveedor.validarToken("token-invalido")).thenReturn(false);

        filtro.doFilterInternal(request, response, filterChain);

        verify(detallesUsuarioServicio, never()).loadUserByUsername(any());
        verify(filterChain).doFilter(request, response);
        assertThat(SecurityContextHolder.getContext().getAuthentication()).isNull();
    }

    @Test
    void conErrorAlCargarUsuario_limpiaElContextoYContinuaSinPropagar() throws Exception {
        when(request.getHeader("Authorization")).thenReturn("Bearer token-valido");
        when(jwtProveedor.validarToken("token-valido")).thenReturn(true);
        when(jwtProveedor.obtenerEmailDelToken("token-valido")).thenReturn("demo@agrosig.co");
        when(detallesUsuarioServicio.loadUserByUsername("demo@agrosig.co"))
                .thenThrow(new RuntimeException("usuario no encontrado"));

        filtro.doFilterInternal(request, response, filterChain);

        assertThat(SecurityContextHolder.getContext().getAuthentication()).isNull();
        verify(filterChain).doFilter(request, response);
    }

    @Test
    void conTokenValido_autenticaElContextoYContinuaLaCadena() throws Exception {
        when(request.getHeader("Authorization")).thenReturn("Bearer token-valido");
        when(jwtProveedor.validarToken("token-valido")).thenReturn(true);
        when(jwtProveedor.obtenerEmailDelToken("token-valido")).thenReturn("demo@agrosig.co");
        UserDetails detalles = mock(UserDetails.class);
        when(detalles.getAuthorities()).thenReturn(java.util.Collections.emptyList());
        when(detallesUsuarioServicio.loadUserByUsername("demo@agrosig.co")).thenReturn(detalles);

        filtro.doFilterInternal(request, response, filterChain);

        assertThat(SecurityContextHolder.getContext().getAuthentication()).isNotNull();
        assertThat(SecurityContextHolder.getContext().getAuthentication().getPrincipal()).isEqualTo(detalles);
        verify(filterChain).doFilter(request, response);
    }
}
