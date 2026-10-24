package com.agrosig.creditos.programacion;

import com.agrosig.creditos.servicio.CreditoServicio;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/**
 * Disparador diario del marcado de créditos vencidos. La lógica vive en
 * CreditoServicio.marcarVencidos(); aquí solo se programa. El cron se puede
 * cambiar con la propiedad agrosig.creditos.job-vencidos.cron (útil para verificarlo).
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class CreditosVencidosJob {

    private final CreditoServicio creditoServicio;

    @Scheduled(cron = "${agrosig.creditos.job-vencidos.cron:0 0 7 * * *}", zone = "America/Bogota")
    public void ejecutar() {
        try {
            int marcados = creditoServicio.marcarVencidos();
            log.info("Job de creditos vencidos: {} credito(s) marcado(s) como VENCIDO", marcados);
        } catch (RuntimeException e) {
            log.error("Job de creditos vencidos fallo; se reintenta en el proximo disparo", e);
        }
    }
}
