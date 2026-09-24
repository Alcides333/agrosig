package com.agrosig.ventas.repositorio;

import com.agrosig.ventas.modelo.entidad.Venta;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;

public interface VentaRepositorio extends JpaRepository<Venta, Long> {
    List<Venta> findByUsuarioIdOrderByFechaVentaDesc(Long usuarioId);
    Optional<Venta> findByIdAndUsuarioId(Long id, Long usuarioId);
}
