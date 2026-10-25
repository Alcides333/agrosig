package com.agrosig.dashboard.controlador;

import com.agrosig.compartido.dto.ApiRespuesta;
import com.agrosig.dashboard.modelo.dto.ResumenDashboardDto;
import com.agrosig.dashboard.servicio.DashboardServicio;
import com.agrosig.seguridad.usuario.UsuarioAutenticado;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/dashboard")
@RequiredArgsConstructor
public class DashboardControlador {

    private final DashboardServicio dashboardServicio;
    private final UsuarioAutenticado usuarioAutenticado;

    @GetMapping("/resumen")
    public ResponseEntity<ApiRespuesta<ResumenDashboardDto>> resumen() {
        return ResponseEntity.ok(ApiRespuesta.exitoso("Resumen obtenido",
                dashboardServicio.obtenerResumen(usuarioAutenticado.obtenerId())));
    }
}
