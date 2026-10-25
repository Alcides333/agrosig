package com.agrosig.ventas.repositorio;

import com.agrosig.ventas.modelo.dto.TotalDiaProyeccion;
import com.agrosig.ventas.modelo.dto.VentaResumenProyeccion;
import com.agrosig.ventas.modelo.entidad.Venta;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

public interface VentaRepositorio extends JpaRepository<Venta, Long> {
    List<Venta> findByUsuarioIdOrderByFechaVentaDesc(Long usuarioId);

    Optional<Venta> findByIdAndUsuarioId(Long id, Long usuarioId);

    @Query("SELECT v FROM Venta v WHERE v.usuarioId = :usuarioId "
            + "AND (:desde IS NULL OR v.fechaVenta >= :desde) "
            + "ORDER BY v.fechaVenta DESC")
    List<Venta> buscarPorUsuarioDesde(@Param("usuarioId") Long usuarioId, @Param("desde") LocalDateTime desde);

    /** Total vendido (solo ventas ACTIVAS) en [desde, hasta). */
    @Query("SELECT COALESCE(SUM(v.totalVenta), 0) FROM Venta v WHERE v.usuarioId = :usuarioId "
            + "AND v.estado = com.agrosig.ventas.modelo.entidad.Venta.EstadoVenta.ACTIVA "
            + "AND v.fechaVenta >= :desde AND v.fechaVenta < :hasta")
    BigDecimal sumarTotalActivasEntre(@Param("usuarioId") Long usuarioId, @Param("desde") LocalDateTime desde,
                                      @Param("hasta") LocalDateTime hasta);

    /** Ventas ACTIVAS más recientes, sin cargar ítems. El límite lo da el Pageable. */
    @Query("SELECT new com.agrosig.ventas.modelo.dto.VentaResumenProyeccion("
            + "v.id, v.fechaVenta, v.totalVenta, v.tipoPago, v.nombreCliente) FROM Venta v "
            + "WHERE v.usuarioId = :usuarioId "
            + "AND v.estado = com.agrosig.ventas.modelo.entidad.Venta.EstadoVenta.ACTIVA "
            + "ORDER BY v.fechaVenta DESC, v.id DESC")
    List<VentaResumenProyeccion> buscarUltimasActivas(@Param("usuarioId") Long usuarioId, Pageable pageable);

    /** Total por día calendario de las ventas ACTIVAS en [desde, hasta). Solo trae los días con ventas. */
    @Query("SELECT new com.agrosig.ventas.modelo.dto.TotalDiaProyeccion("
            + "CAST(v.fechaVenta AS LocalDate), SUM(v.totalVenta)) FROM Venta v "
            + "WHERE v.usuarioId = :usuarioId "
            + "AND v.estado = com.agrosig.ventas.modelo.entidad.Venta.EstadoVenta.ACTIVA "
            + "AND v.fechaVenta >= :desde AND v.fechaVenta < :hasta "
            + "GROUP BY CAST(v.fechaVenta AS LocalDate)")
    List<TotalDiaProyeccion> sumarTotalesPorDia(@Param("usuarioId") Long usuarioId, @Param("desde") LocalDateTime desde,
                                                @Param("hasta") LocalDateTime hasta);
}
