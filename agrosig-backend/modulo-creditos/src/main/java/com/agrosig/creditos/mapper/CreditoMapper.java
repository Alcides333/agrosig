package com.agrosig.creditos.mapper;

import com.agrosig.creditos.modelo.dto.CreditoRequestDto;
import com.agrosig.creditos.modelo.dto.CreditoRespuestaDto;
import com.agrosig.creditos.modelo.entidad.Credito;
import java.math.BigDecimal;
import java.time.LocalDateTime;

public class CreditoMapper {

    public static Credito toEntidad(CreditoRequestDto dto, Long usuarioId, LocalDateTime ahora) {
        return Credito.builder()
                .nombreCliente(dto.getNombreCliente())
                .telefonoCliente(dto.getTelefonoCliente())
                .montoTotal(dto.getMontoTotal())
                .montoPagado(BigDecimal.ZERO)
                .fechaCredito(ahora)
                .fechaVencimiento(dto.getFechaVencimiento())
                .descripcion(dto.getDescripcion())
                .ventaId(dto.getVentaId())
                .usuarioId(usuarioId)
                .build();
    }

    public static CreditoRespuestaDto toDto(Credito c) {
        return CreditoRespuestaDto.builder()
                .id(c.getId())
                .nombreCliente(c.getNombreCliente())
                .telefonoCliente(c.getTelefonoCliente())
                .montoTotal(c.getMontoTotal())
                .montoPagado(c.getMontoPagado())
                .saldoPendiente(c.getSaldoPendiente())
                .fechaCredito(c.getFechaCredito())
                .fechaVencimiento(c.getFechaVencimiento())
                .descripcion(c.getDescripcion())
                .estado(c.getEstado().name())
                .ventaId(c.getVentaId())
                .clienteId(c.getClienteId())
                .build();
    }
}
