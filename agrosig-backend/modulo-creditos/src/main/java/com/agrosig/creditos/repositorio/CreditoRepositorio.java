package com.agrosig.creditos.repositorio;

import com.agrosig.creditos.modelo.entidad.Credito;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface CreditoRepositorio extends JpaRepository<Credito, Long> {
    Optional<Credito> findByIdAndUsuarioId(Long id, Long usuarioId);

    /**
     * Con bloqueo: lo usa la anulación de venta. Así un abono simultáneo no se pierde
     * (o el abono confirma primero y la anulación ve montoPagado > 0, o la anulación va
     * primero y el abono ve ANULADO).
     */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT c FROM Credito c WHERE c.ventaId = :ventaId")
    Optional<Credito> findByVentaId(@Param("ventaId") Long ventaId);

    /** Bloquea la fila del crédito hasta el fin de la transacción: dos abonos simultáneos no leen el mismo saldo. */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT c FROM Credito c WHERE c.id = :id AND c.usuarioId = :usuarioId")
    Optional<Credito> findParaPagoByIdAndUsuarioId(@Param("id") Long id, @Param("usuarioId") Long usuarioId);

    @Query("SELECT c FROM Credito c WHERE c.usuarioId = :usuarioId AND c.estado IN :estados "
            + "AND (:clienteId IS NULL OR c.clienteId = :clienteId) "
            + "ORDER BY c.fechaCredito ASC, c.id ASC")
    List<Credito> buscar(@Param("usuarioId") Long usuarioId,
                         @Param("estados") Collection<Credito.EstadoCredito> estados,
                         @Param("clienteId") Long clienteId);

    @Query("SELECT COALESCE(SUM(c.montoTotal - c.montoPagado), 0) FROM Credito c "
            + "WHERE c.usuarioId = :usuarioId AND c.estado IN :estados "
            + "AND (:clienteId IS NULL OR c.clienteId = :clienteId)")
    BigDecimal sumarSaldoPendiente(@Param("usuarioId") Long usuarioId,
                                   @Param("estados") Collection<Credito.EstadoCredito> estados,
                                   @Param("clienteId") Long clienteId);

    /**
     * Regla 10: créditos VENCIDO, o PENDIENTE/PAGADO_PARCIAL que vencen en o antes de :limite
     * (hoy + 3 días). Incluye los ya vencidos que el job todavía no marcó.
     */
    @Query("SELECT COUNT(c) FROM Credito c WHERE c.usuarioId = :usuarioId AND ("
            + "c.estado = com.agrosig.creditos.modelo.entidad.Credito.EstadoCredito.VENCIDO "
            + "OR (c.estado IN (com.agrosig.creditos.modelo.entidad.Credito.EstadoCredito.PENDIENTE, "
            + "com.agrosig.creditos.modelo.entidad.Credito.EstadoCredito.PAGADO_PARCIAL) "
            + "AND c.fechaVencimiento IS NOT NULL AND c.fechaVencimiento <= :limite))")
    long contarAlertas(@Param("usuarioId") Long usuarioId, @Param("limite") LocalDate limite);

    /**
     * Marca VENCIDO, en una sola sentencia, todo crédito PENDIENTE o PAGADO_PARCIAL cuya fecha
     * límite ya pasó (estrictamente antes de hoy). Solo escribe la columna estado, así que no
     * pisa un abono registrado al mismo tiempo. Idempotente: una segunda corrida no encuentra filas.
     */
    @Modifying
    @Query("UPDATE Credito c SET c.estado = com.agrosig.creditos.modelo.entidad.Credito.EstadoCredito.VENCIDO "
            + "WHERE c.estado IN (com.agrosig.creditos.modelo.entidad.Credito.EstadoCredito.PENDIENTE, "
            + "com.agrosig.creditos.modelo.entidad.Credito.EstadoCredito.PAGADO_PARCIAL) "
            + "AND c.fechaVencimiento IS NOT NULL AND c.fechaVencimiento < :hoy")
    int marcarVencidos(@Param("hoy") LocalDate hoy);
}
