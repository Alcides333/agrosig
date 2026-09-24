package com.agrosig.creditos.repositorio;

import com.agrosig.creditos.modelo.entidad.Credito;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;

public interface CreditoRepositorio extends JpaRepository<Credito, Long> {
    List<Credito> findByUsuarioIdOrderByFechaCreditoDesc(Long usuarioId);
    List<Credito> findByUsuarioIdAndEstadoNot(Long usuarioId, Credito.EstadoCredito estado);
    Optional<Credito> findByIdAndUsuarioId(Long id, Long usuarioId);

    Optional<Credito> findByVentaId(Long ventaId);
}
