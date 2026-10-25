package com.agrosig.dashboard.servicio;

import com.agrosig.dashboard.modelo.dto.ResumenDashboardDto;

public interface DashboardServicio {
    ResumenDashboardDto obtenerResumen(Long usuarioId);
}
