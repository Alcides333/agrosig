package com.agrosig.ventas.repositorio;

import com.agrosig.ventas.modelo.entidad.Venta;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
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
}
