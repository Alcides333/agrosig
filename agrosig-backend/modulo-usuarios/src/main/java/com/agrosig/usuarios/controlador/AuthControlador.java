package com.agrosig.usuarios.controlador;

import com.agrosig.compartido.dto.ApiRespuesta;
import com.agrosig.usuarios.modelo.dto.AuthRespuestaDto;
import com.agrosig.usuarios.modelo.dto.LoginRequestDto;
import com.agrosig.usuarios.modelo.dto.RegistroRequestDto;
import com.agrosig.usuarios.servicio.AuthServicio;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
public class AuthControlador {

    private final AuthServicio authServicio;

    @PostMapping("/registro")
    public ResponseEntity<ApiRespuesta<AuthRespuestaDto>> registrar(@Valid @RequestBody RegistroRequestDto dto) {
        AuthRespuestaDto respuesta = authServicio.registrar(dto);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiRespuesta.exitoso("Usuario registrado exitosamente", respuesta));
    }

    @PostMapping("/login")
    public ResponseEntity<ApiRespuesta<AuthRespuestaDto>> login(@Valid @RequestBody LoginRequestDto dto) {
        AuthRespuestaDto respuesta = authServicio.login(dto);
        return ResponseEntity.ok(ApiRespuesta.exitoso("Inicio de sesion exitoso", respuesta));
    }
}
