package com.agrosig.seguridad.usuario;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * SecurityContextHolder es ThreadLocal y Surefire corre las clases de este modulo
 * en un solo hilo: se limpia en @BeforeEach Y @AfterEach para no contaminar otras pruebas.
 */
class UsuarioAutenticadoTest {

    private final UsuarioAutenticado usuarioAutenticado = new UsuarioAutenticado();

    @BeforeEach
    void limpiarAntes() {
        SecurityContextHolder.clearContext();
    }

    @AfterEach
    void limpiarDespues() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void obtenerId_conUsuarioAutenticado_devuelveSuId() {
        UsuarioPrincipal principal = new UsuarioPrincipal(42L, "demo@agrosig.co", "hash");
        var auth = new UsernamePasswordAuthenticationToken(principal, null, principal.getAuthorities());
        SecurityContextHolder.getContext().setAuthentication(auth);

        assertThat(usuarioAutenticado.obtenerId()).isEqualTo(42L);
    }

    @Test
    void obtenerId_sinAutenticacion_lanzaIllegalStateException() {
        assertThatThrownBy(usuarioAutenticado::obtenerId)
                .isInstanceOf(IllegalStateException.class)
                .hasMessage("No hay un usuario autenticado en el contexto de seguridad");
    }
}
