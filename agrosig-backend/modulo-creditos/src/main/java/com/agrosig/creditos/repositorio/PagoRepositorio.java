package com.agrosig.creditos.repositorio;

import com.agrosig.creditos.modelo.entidad.Pago;
import org.springframework.data.repository.Repository;

import java.util.List;

/**
 * Solo expone insertar y consultar: los pagos son inmutables, así que a propósito
 * no extiende JpaRepository (que traería delete/deleteAll/saveAll).
 */
public interface PagoRepositorio extends Repository<Pago, Long> {
    Pago save(Pago pago);

    List<Pago> findByCreditoIdOrderByFechaPagoAscIdAsc(Long creditoId);
}
