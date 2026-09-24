package com.agrosig.creditos.servicio;

import com.agrosig.creditos.modelo.dto.CreditoRequestDto;
import com.agrosig.creditos.modelo.dto.CreditoRespuestaDto;
import java.math.BigDecimal;
import java.util.List;

public interface CreditoServicio {
    CreditoRespuestaDto crear(CreditoRequestDto dto, Long usuarioId);
    List<CreditoRespuestaDto> listarPorUsuario(Long usuarioId);
    List<CreditoRespuestaDto> listarPendientes(Long usuarioId);
    CreditoRespuestaDto registrarPago(Long creditoId, BigDecimal montoPago, Long usuarioId);
}
