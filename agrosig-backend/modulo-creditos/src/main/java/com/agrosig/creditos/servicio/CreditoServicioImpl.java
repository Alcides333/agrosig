package com.agrosig.creditos.servicio;

import com.agrosig.compartido.excepcion.NegocioException;
import com.agrosig.compartido.excepcion.RecursoNoEncontradoException;
import com.agrosig.creditos.mapper.CreditoMapper;
import com.agrosig.creditos.modelo.dto.CreditoRequestDto;
import com.agrosig.creditos.modelo.dto.CreditoRespuestaDto;
import com.agrosig.creditos.modelo.entidad.Credito;
import com.agrosig.creditos.repositorio.CreditoRepositorio;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDateTime;
import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class CreditoServicioImpl implements CreditoServicio {

    private final CreditoRepositorio creditoRepositorio;
    private final Clock clock;

    @Override
    public CreditoRespuestaDto crear(CreditoRequestDto dto, Long usuarioId) {
        Credito credito = creditoRepositorio.save(
                CreditoMapper.toEntidad(dto, usuarioId, LocalDateTime.now(clock)));
        return CreditoMapper.toDto(credito);
    }

    @Override
    public List<CreditoRespuestaDto> listarPorUsuario(Long usuarioId) {
        return creditoRepositorio.findByUsuarioIdOrderByFechaCreditoDesc(usuarioId)
                .stream().map(CreditoMapper::toDto).collect(Collectors.toList());
    }

    @Override
    public List<CreditoRespuestaDto> listarPendientes(Long usuarioId) {
        return creditoRepositorio.findByUsuarioIdAndEstadoNot(usuarioId, Credito.EstadoCredito.PAGADO_TOTAL)
                .stream().map(CreditoMapper::toDto).collect(Collectors.toList());
    }

    @Override
    @Transactional
    public CreditoRespuestaDto registrarPago(Long creditoId, BigDecimal montoPago, Long usuarioId) {
        Credito credito = creditoRepositorio.findByIdAndUsuarioId(creditoId, usuarioId)
                .orElseThrow(() -> new RecursoNoEncontradoException("Credito", creditoId));

        if (credito.getEstado() == Credito.EstadoCredito.PAGADO_TOTAL) {
            throw new NegocioException("Este credito ya se encuentra pagado en su totalidad");
        }

        BigDecimal nuevoMontoPagado = credito.getMontoPagado().add(montoPago);
        if (nuevoMontoPagado.compareTo(credito.getMontoTotal()) > 0) {
            throw new NegocioException("El pago supera el saldo pendiente de $" + credito.getSaldoPendiente());
        }

        credito.setMontoPagado(nuevoMontoPagado);
        if (nuevoMontoPagado.compareTo(credito.getMontoTotal()) == 0) {
            credito.setEstado(Credito.EstadoCredito.PAGADO_TOTAL);
        } else {
            credito.setEstado(Credito.EstadoCredito.PAGADO_PARCIAL);
        }
        return CreditoMapper.toDto(creditoRepositorio.save(credito));
    }
}
