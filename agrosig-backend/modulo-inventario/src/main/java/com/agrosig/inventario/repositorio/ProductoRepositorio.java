package com.agrosig.inventario.repositorio;

import com.agrosig.inventario.modelo.entidad.Producto;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import java.util.List;
import java.util.Optional;

public interface ProductoRepositorio extends JpaRepository<Producto, Long> {
    Optional<Producto> findByIdAndUsuarioId(Long id, Long usuarioId);

    List<Producto> findByActivoTrueAndUsuarioId(Long usuarioId);

    @Query("SELECT p FROM Producto p WHERE p.stockActual <= p.stockMinimo AND p.activo = true AND p.usuarioId = :usuarioId")
    List<Producto> findProductosConStockBajo(Long usuarioId);
}
