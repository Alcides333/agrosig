package com.agrosig.compras.repositorio;

import com.agrosig.compras.modelo.dto.CompraResumenProyeccion;
import com.agrosig.compras.modelo.entidad.Compra;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

public interface CompraRepositorio extends JpaRepository<Compra, Long> {

    @EntityGraph(attributePaths = {"items", "proveedor"})
    Optional<Compra> findByIdAndUsuarioId(Long id, Long usuarioId);

    // Fetch join de items y proveedor en una sola consulta: evita N+1 al mapear el listado
    @Query("SELECT DISTINCT c FROM Compra c LEFT JOIN FETCH c.items LEFT JOIN FETCH c.proveedor p "
            + "WHERE c.usuarioId = :usuarioId "
            + "AND (:desde IS NULL OR c.fechaCompra >= :desde) "
            + "AND (:hasta IS NULL OR c.fechaCompra < :hasta) "
            + "AND (:proveedorId IS NULL OR p.id = :proveedorId) "
            + "ORDER BY c.fechaCompra DESC")
    List<Compra> buscar(@Param("usuarioId") Long usuarioId, @Param("desde") LocalDateTime desde,
                        @Param("hasta") LocalDateTime hasta, @Param("proveedorId") Long proveedorId);

    /** Compras más recientes, sin cargar ítems. El límite lo da el Pageable. */
    @Query("SELECT new com.agrosig.compras.modelo.dto.CompraResumenProyeccion("
            + "c.id, c.fechaCompra, c.total, p.nombre) FROM Compra c LEFT JOIN c.proveedor p "
            + "WHERE c.usuarioId = :usuarioId ORDER BY c.fechaCompra DESC, c.id DESC")
    List<CompraResumenProyeccion> buscarUltimas(@Param("usuarioId") Long usuarioId, Pageable pageable);
}
