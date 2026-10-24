package com.agrosig.creditos.mapper;

import com.agrosig.creditos.modelo.dto.PagoRequestDto;
import com.agrosig.creditos.modelo.dto.PagoRespuestaDto;
import com.agrosig.creditos.modelo.entidad.Pago;

import java.time.LocalDateTime;

public class PagoMapper {

    public static Pago toEntidad(PagoRequestDto dto, Long creditoId, LocalDateTime ahora) {
        String observaciones = dto.getObservaciones();
        if (observaciones != null && observaciones.isBlank()) {
            observaciones = null;
        }
        return Pago.builder()
                .creditoId(creditoId)
                .monto(dto.getMonto())
                .fechaPago(ahora)
                .observaciones(observaciones == null ? null : observaciones.trim())
                .build();
    }

    public static PagoRespuestaDto toDto(Pago p) {
        return PagoRespuestaDto.builder()
                .id(p.getId())
                .creditoId(p.getCreditoId())
                .monto(p.getMonto())
                .fechaPago(p.getFechaPago())
                .observaciones(p.getObservaciones())
                .build();
    }
}
