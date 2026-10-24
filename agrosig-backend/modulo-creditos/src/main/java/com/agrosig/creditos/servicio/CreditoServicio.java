package com.agrosig.creditos.servicio;

import com.agrosig.creditos.modelo.dto.CarteraRespuestaDto;
import com.agrosig.creditos.modelo.dto.CreditoRequestDto;
import com.agrosig.creditos.modelo.dto.CreditoRespuestaDto;
import com.agrosig.creditos.modelo.dto.FiltroEstadoCredito;
import com.agrosig.creditos.modelo.dto.PagoRequestDto;
import com.agrosig.creditos.modelo.dto.PagoRespuestaDto;

import java.util.List;

public interface CreditoServicio {
    CreditoRespuestaDto crear(CreditoRequestDto dto, Long usuarioId);

    CarteraRespuestaDto listarCartera(FiltroEstadoCredito estado, Long clienteId, Long usuarioId);

    CreditoRespuestaDto obtener(Long creditoId, Long usuarioId);

    CreditoRespuestaDto registrarPago(Long creditoId, PagoRequestDto dto, Long usuarioId);

    List<PagoRespuestaDto> listarPagos(Long creditoId, Long usuarioId);

    /** Marca VENCIDO los créditos PENDIENTE/PAGADO_PARCIAL con fecha límite anterior a hoy. Devuelve cuántos cambió. */
    int marcarVencidos();
}
