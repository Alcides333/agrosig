package com.agrosig.inventario.repositorio;

import com.agrosig.inventario.modelo.entidad.Producto;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.util.List;
import java.util.Optional;

public interface ProductoRepositorio extends JpaRepository<Producto, Long> {
    Optional<Producto> findByIdAndUsuarioId(Long id, Long usuarioId);

    @Query("SELECT p FROM Producto p WHERE p.usuarioId = :usuarioId AND p.activo = true "
            + "AND (:search IS NULL OR LOWER(p.nombre) LIKE LOWER(CONCAT('%', :search, '%'))) "
            + "AND (:categoriaId IS NULL OR p.categoriaId = :categoriaId) "
            + "ORDER BY p.nombre")
    List<Producto> buscar(@Param("usuarioId") Long usuarioId, @Param("search") String search,
                           @Param("categoriaId") Long categoriaId);

    @Query("SELECT p FROM Producto p WHERE p.stockActual <= p.stockMinimo AND p.activo = true AND p.usuarioId = :usuarioId")
    List<Producto> findProductosConStockBajo(@Param("usuarioId") Long usuarioId);

    boolean existsByUsuarioIdAndNombreIgnoreCaseAndActivoTrue(Long usuarioId, String nombre);

    boolean existsByUsuarioIdAndNombreIgnoreCaseAndActivoTrueAndIdNot(Long usuarioId, String nombre, Long id);
}
