package com.agrosig.ventas.repositorio;

import com.agrosig.ventas.modelo.entidad.ItemVenta;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public interface ItemVentaRepositorio extends JpaRepository<ItemVenta, Long> {

    /**
     * Regla 12: SUM((precio_unitario - precio_compra) * cantidad) de ventas ACTIVAS en [desde, hasta).
     * Excluye los ítems sin costo histórico (precio_compra NULL, ventas anteriores a V6).
     */
    @Query("SELECT COALESCE(SUM((i.precioUnitario - i.precioCompra) * i.cantidad), 0) FROM ItemVenta i "
            + "JOIN i.venta v WHERE v.usuarioId = :usuarioId "
            + "AND v.estado = com.agrosig.ventas.modelo.entidad.Venta.EstadoVenta.ACTIVA "
            + "AND v.fechaVenta >= :desde AND v.fechaVenta < :hasta "
            + "AND i.precioCompra IS NOT NULL")
    BigDecimal sumarGananciaEntre(@Param("usuarioId") Long usuarioId, @Param("desde") LocalDateTime desde,
                                  @Param("hasta") LocalDateTime hasta);

    /** Cuántas ventas ACTIVAS en [desde, hasta) tienen al menos un ítem sin costo histórico. */
    @Query("SELECT COUNT(DISTINCT v.id) FROM ItemVenta i JOIN i.venta v WHERE v.usuarioId = :usuarioId "
            + "AND v.estado = com.agrosig.ventas.modelo.entidad.Venta.EstadoVenta.ACTIVA "
            + "AND v.fechaVenta >= :desde AND v.fechaVenta < :hasta "
            + "AND i.precioCompra IS NULL")
    long contarVentasSinCostoEntre(@Param("usuarioId") Long usuarioId, @Param("desde") LocalDateTime desde,
                                   @Param("hasta") LocalDateTime hasta);
}
