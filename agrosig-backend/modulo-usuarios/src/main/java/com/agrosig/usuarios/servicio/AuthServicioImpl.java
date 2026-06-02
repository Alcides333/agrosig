package com.agrosig.usuarios.servicio;

import com.agrosig.compartido.excepcion.NegocioException;
import com.agrosig.seguridad.jwt.JwtProveedor;
import com.agrosig.usuarios.mapper.UsuarioMapper;
import com.agrosig.usuarios.modelo.dto.AuthRespuestaDto;
import com.agrosig.usuarios.modelo.dto.LoginRequestDto;
import com.agrosig.usuarios.modelo.dto.RegistroRequestDto;
import com.agrosig.usuarios.modelo.entidad.Usuario;
import com.agrosig.usuarios.repositorio.UsuarioRepositorio;
import lombok.RequiredArgsConstructor;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class AuthServicioImpl implements AuthServicio {

    private final UsuarioRepositorio usuarioRepositorio;
    private final PasswordEncoder passwordEncoder;
    private final JwtProveedor jwtProveedor;
    private final AuthenticationManager authenticationManager;

    @Override
    public AuthRespuestaDto registrar(RegistroRequestDto dto) {
        if (usuarioRepositorio.existsByEmail(dto.getEmail())) {
            throw new NegocioException("Ya existe un usuario registrado con el email: " + dto.getEmail());
        }
        Usuario usuario = UsuarioMapper.toEntidad(dto, passwordEncoder.encode(dto.getContrasena()));
        usuarioRepositorio.save(usuario);
        Authentication auth = authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(dto.getEmail(), dto.getContrasena()));
        return UsuarioMapper.toAuthRespuesta(usuario, jwtProveedor.generarToken(auth));
    }

    @Override
    public AuthRespuestaDto login(LoginRequestDto dto) {
        Authentication auth = authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(dto.getEmail(), dto.getContrasena()));
        Usuario usuario = usuarioRepositorio.findByEmail(dto.getEmail())
                .orElseThrow(() -> new NegocioException("Usuario no encontrado"));
        return UsuarioMapper.toAuthRespuesta(usuario, jwtProveedor.generarToken(auth));
    }
}
