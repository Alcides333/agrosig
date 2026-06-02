package com.agrosig.usuarios.servicio;

import com.agrosig.usuarios.modelo.dto.AuthRespuestaDto;
import com.agrosig.usuarios.modelo.dto.LoginRequestDto;
import com.agrosig.usuarios.modelo.dto.RegistroRequestDto;

public interface AuthServicio {
    AuthRespuestaDto registrar(RegistroRequestDto dto);
    AuthRespuestaDto login(LoginRequestDto dto);
}
