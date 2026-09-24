package com.agrosig.seguridad.excepcion;

import com.agrosig.compartido.dto.ApiRespuesta;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.AuthenticationException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

@RestControllerAdvice
@Order(Ordered.HIGHEST_PRECEDENCE)
public class SeguridadExceptionHandler {

    @ExceptionHandler(AuthenticationException.class)
    public ResponseEntity<ApiRespuesta<Void>> manejarAutenticacion(AuthenticationException ex) {
        return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                .body(ApiRespuesta.error("Correo o contraseña incorrectos"));
    }
}
