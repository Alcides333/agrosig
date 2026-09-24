package com.agrosig.usuarios.servicio;

import com.agrosig.seguridad.servicio.DetallesUsuarioServicio;
import com.agrosig.seguridad.usuario.UsuarioPrincipal;
import com.agrosig.usuarios.modelo.entidad.Usuario;
import com.agrosig.usuarios.repositorio.UsuarioRepositorio;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class DetallesUsuarioServicioImpl implements DetallesUsuarioServicio {

    private final UsuarioRepositorio usuarioRepositorio;

    @Override
    public UserDetails loadUserByUsername(String email) throws UsernameNotFoundException {
        Usuario usuario = usuarioRepositorio.findByEmail(email)
                .orElseThrow(() -> new UsernameNotFoundException("Usuario no encontrado con email: " + email));
        return new UsuarioPrincipal(usuario.getId(), usuario.getEmail(), usuario.getContrasena());
    }
}
