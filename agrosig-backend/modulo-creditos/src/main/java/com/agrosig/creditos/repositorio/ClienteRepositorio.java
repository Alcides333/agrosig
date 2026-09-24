package com.agrosig.creditos.repositorio;

import com.agrosig.creditos.modelo.entidad.Cliente;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;

public interface ClienteRepositorio extends JpaRepository<Cliente, Long> {
    List<Cliente> findByUsuarioIdAndActivoTrueOrderByNombre(Long usuarioId);

    Optional<Cliente> findByIdAndUsuarioId(Long id, Long usuarioId);
}
