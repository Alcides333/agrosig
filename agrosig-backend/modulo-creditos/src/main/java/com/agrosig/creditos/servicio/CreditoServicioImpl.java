package com.agrosig.creditos.servicio;

import com.agrosig.compartido.excepcion.NegocioException;
import com.agrosig.compartido.excepcion.RecursoNoEncontradoException;
import com.agrosig.creditos.mapper.CreditoMapper;
import com.agrosig.creditos.mapper.PagoMapper;
import com.agrosig.creditos.modelo.dto.CarteraRespuestaDto;
import com.agrosig.creditos.modelo.dto.CreditoRequestDto;
import com.agrosig.creditos.modelo.dto.CreditoRespuestaDto;
import com.agrosig.creditos.modelo.dto.FiltroEstadoCredito;
import com.agrosig.creditos.modelo.dto.PagoRequestDto;
import com.agrosig.creditos.modelo.dto.PagoRespuestaDto;
import com.agrosig.creditos.modelo.entidad.Credito;
import com.agrosig.creditos.repositorio.CreditoRepositorio;
import com.agrosig.creditos.repositorio.PagoRepositorio;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Locale;

@Service
@RequiredArgsConstructor
public class CreditoServicioImpl implements CreditoServicio {

    private final CreditoRepositorio creditoRepositorio;
    private final PagoRepositorio pagoRepositorio;
    private final Clock clock;

    @Override
    public CreditoRespuestaDto crear(CreditoRequestDto dto, Long usuarioId) {
        Credito credito = creditoRepositorio.save(
                CreditoMapper.toEntidad(dto, usuarioId, LocalDateTime.now(clock)));
        return CreditoMapper.toDto(credito);
    }

    @Override
    @Transactional(readOnly = true)
    public CarteraRespuestaDto listarCartera(FiltroEstadoCredito estado, Long clienteId, Long usuarioId) {
        List<CreditoRespuestaDto> creditos = creditoRepositorio
                .buscar(usuarioId, FiltroEstadoCredito.estados(estado), clienteId)
                .stream().map(CreditoMapper::toDto).toList();
        // El total siempre es de los activos (respeta el cliente, no el filtro de estado):
        // el consolidado de la cartera no cambia al filtrar la lista.
        BigDecimal total = creditoRepositorio
                .sumarSaldoPendiente(usuarioId, FiltroEstadoCredito.ACTIVOS, clienteId);
        return CarteraRespuestaDto.builder()
                .creditos(creditos)
                .totalCarteraPendiente(total)
                .build();
    }

    @Override
    public CreditoRespuestaDto obtener(Long creditoId, Long usuarioId) {
        return CreditoMapper.toDto(buscarDelUsuario(creditoId, usuarioId));
    }

    @Override
    @Transactional
    public CreditoRespuestaDto registrarPago(Long creditoId, PagoRequestDto dto, Long usuarioId) {
        Credito credito = creditoRepositorio.findParaPagoByIdAndUsuarioId(creditoId, usuarioId)
                .orElseThrow(() -> new RecursoNoEncontradoException("Credito", creditoId));

        if (credito.getEstado() == Credito.EstadoCredito.ANULADO) {
            throw new NegocioException("Este fiado fue anulado; no se le pueden registrar abonos");
        }
        if (credito.getEstado() == Credito.EstadoCredito.PAGADO_TOTAL) {
            throw new NegocioException("Este fiado ya está pagado por completo");
        }

        BigDecimal montoPago = dto.getMonto();
        BigDecimal nuevoMontoPagado = credito.getMontoPagado().add(montoPago);
        if (nuevoMontoPagado.compareTo(credito.getMontoTotal()) > 0) {
            throw new NegocioException("El abono es mayor a lo que le deben: "
                    + formatearPesos(credito.getSaldoPendiente()));
        }

        credito.setMontoPagado(nuevoMontoPagado);
        // Un crédito VENCIDO también sale de ese estado al recibir un abono (regla 9).
        if (nuevoMontoPagado.compareTo(credito.getMontoTotal()) == 0) {
            credito.setEstado(Credito.EstadoCredito.PAGADO_TOTAL);
        } else {
            credito.setEstado(Credito.EstadoCredito.PAGADO_PARCIAL);
        }
        Credito guardado = creditoRepositorio.save(credito);
        pagoRepositorio.save(PagoMapper.toEntidad(dto, guardado.getId(), LocalDateTime.now(clock)));
        return CreditoMapper.toDto(guardado);
    }

    @Override
    @Transactional(readOnly = true)
    public List<PagoRespuestaDto> listarPagos(Long creditoId, Long usuarioId) {
        Credito credito = buscarDelUsuario(creditoId, usuarioId);
        return pagoRepositorio.findByCreditoIdOrderByFechaPagoAscIdAsc(credito.getId())
                .stream().map(PagoMapper::toDto).toList();
    }

    @Override
    @Transactional
    public int marcarVencidos() {
        return creditoRepositorio.marcarVencidos(LocalDate.now(clock));
    }

    /** "$ 95.000" (separador de miles con punto; centavos solo si los hay: "$ 1.234,5"). */
    static String formatearPesos(BigDecimal monto) {
        DecimalFormatSymbols simbolos = new DecimalFormatSymbols(Locale.ROOT);
        simbolos.setGroupingSeparator('.');
        simbolos.setDecimalSeparator(',');
        return "$ " + new DecimalFormat("#,##0.##", simbolos).format(monto);
    }

    private Credito buscarDelUsuario(Long creditoId, Long usuarioId) {
        return creditoRepositorio.findByIdAndUsuarioId(creditoId, usuarioId)
                .orElseThrow(() -> new RecursoNoEncontradoException("Credito", creditoId));
    }
}
