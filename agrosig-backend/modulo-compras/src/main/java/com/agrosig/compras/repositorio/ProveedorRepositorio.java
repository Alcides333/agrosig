package com.agrosig.compras.repositorio;

import com.agrosig.compras.modelo.entidad.Proveedor;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface ProveedorRepositorio extends JpaRepository<Proveedor, Long> {
    Optional<Proveedor> findByIdAndUsuarioId(Long id, Long usuarioId);

    List<Proveedor> findByUsuarioIdAndActivoTrueOrderByNombre(Long usuarioId);
}
