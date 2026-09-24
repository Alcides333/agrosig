package com.agrosig.inventario.repositorio;

import com.agrosig.inventario.modelo.entidad.Categoria;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;

public interface CategoriaRepositorio extends JpaRepository<Categoria, Long> {
    List<Categoria> findByUsuarioIdAndActivaTrueOrderByNombre(Long usuarioId);

    List<Categoria> findByUsuarioId(Long usuarioId);

    Optional<Categoria> findByIdAndUsuarioId(Long id, Long usuarioId);

    Optional<Categoria> findByUsuarioIdAndNombreIgnoreCase(Long usuarioId, String nombre);

    Optional<Categoria> findByUsuarioIdAndNombreIgnoreCaseAndIdNot(Long usuarioId, String nombre, Long id);
}
