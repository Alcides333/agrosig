package com.agrosig.seguridad.excepcion;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.web.access.AccessDeniedHandler;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.time.Clock;
import java.time.Instant;

@Component
@RequiredArgsConstructor
public class AccesoDenegadoHandler implements AccessDeniedHandler {

    private final Clock clock;

    @Override
    public void handle(HttpServletRequest request, HttpServletResponse response,
                        AccessDeniedException accessDeniedException) throws IOException {
        response.setStatus(HttpServletResponse.SC_FORBIDDEN);
        response.setContentType("application/json;charset=UTF-8");
        response.getWriter().write(
                "{\"exito\":false,\"mensaje\":\"No tienes permiso para realizar esta acción.\","
                        + "\"datos\":null,\"timestamp\":\"" + Instant.now(clock) + "\"}"
        );
    }
}
