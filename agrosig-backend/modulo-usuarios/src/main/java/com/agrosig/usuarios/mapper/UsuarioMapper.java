package com.agrosig.usuarios.mapper;

import com.agrosig.usuarios.modelo.dto.AuthRespuestaDto;
import com.agrosig.usuarios.modelo.dto.RegistroRequestDto;
import com.agrosig.usuarios.modelo.entidad.Usuario;

public class UsuarioMapper {

    public static Usuario toEntidad(RegistroRequestDto dto, String contrasenaEncriptada) {
        return Usuario.builder()
                .nombre(dto.getNombre())
                .email(dto.getEmail())
                .contrasena(contrasenaEncriptada)
                .nombreNegocio(dto.getNombreNegocio())
                .telefono(dto.getTelefono())
                .build();
    }

    public static AuthRespuestaDto toAuthRespuesta(Usuario usuario, String token) {
        return AuthRespuestaDto.builder()
                .token(token)
                .tipo("Bearer")
                .id(usuario.getId())
                .nombre(usuario.getNombre())
                .email(usuario.getEmail())
                .nombreNegocio(usuario.getNombreNegocio())
                .build();
    }
}
