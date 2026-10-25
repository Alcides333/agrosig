package com.agrosig.creditos.repositorio;

import com.agrosig.creditos.modelo.dto.AbonoResumenProyeccion;
import com.agrosig.creditos.modelo.entidad.Pago;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;
import org.springframework.data.repository.query.Param;

import java.util.List;

/**
 * Solo expone insertar y consultar: los pagos son inmutables, así que a propósito
 * no extiende JpaRepository (que traería delete/deleteAll/saveAll).
 */
public interface PagoRepositorio extends Repository<Pago, Long> {
    Pago save(Pago pago);

    List<Pago> findByCreditoIdOrderByFechaPagoAscIdAsc(Long creditoId);

    /** Abonos más recientes del usuario (pagos_credito no tiene usuario_id: se filtra por el crédito). */
    @Query("SELECT new com.agrosig.creditos.modelo.dto.AbonoResumenProyeccion("
            + "p.id, p.fechaPago, p.monto, c.nombreCliente) FROM Pago p JOIN Credito c ON c.id = p.creditoId "
            + "WHERE c.usuarioId = :usuarioId ORDER BY p.fechaPago DESC, p.id DESC")
    List<AbonoResumenProyeccion> buscarUltimos(@Param("usuarioId") Long usuarioId, Pageable pageable);
}
