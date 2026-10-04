package com.agrosig.seguridad.excepcion;

import com.agrosig.compartido.dto.ApiRespuesta;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.AuthenticationException;

import static org.assertj.core.api.Assertions.assertThat;

class SeguridadExceptionHandlerTest {

    private final SeguridadExceptionHandler handler = new SeguridadExceptionHandler();

    @Test
    void manejarAutenticacion_devuelve401ConMensajeEnEspanol() {
        AuthenticationException excepcion = new AuthenticationException("credenciales invalidas") { };

        ResponseEntity<ApiRespuesta<Void>> respuesta = handler.manejarAutenticacion(excepcion);

        assertThat(respuesta.getStatusCode()).isEqualTo(HttpStatus.UNAUTHORIZED);
        assertThat(respuesta.getBody()).isNotNull();
        assertThat(respuesta.getBody().isExito()).isFalse();
        assertThat(respuesta.getBody().getMensaje()).isEqualTo("Correo o contraseña incorrectos");
    }
}
