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

/**
 * Controlador REST para la autenticación de usuarios.
 * Es el punto de entrada para el registro e inicio de sesión.
 * No aplica seguridad JWT — estos endpoints son públicos.
 * Base URL: /api/auth
 *
 * @author Alcides Damián Mejía Muñóz
 * @version 1.0
 *
 *          TODO - Mejoras Pendientes:
 *
 *          Obligatorias para correcto funcionamiento:
 *          - Aislamiento multi-tenant
 *          - Recuperación contraseña
 *
 *          Obligatorias para seguridad:
 *          - Límite de intentos de login
 *          - Unificar campo email → correo
 *
 *          Importantes para calidad:
 *          - Agregar rol en Usuario
 *          - Retornar plan en AuthRespuestaDto
 */
@RestController // Indica que esta clase maneja peticiones HTTP y retorna JSON automáticamente
@RequestMapping("/api/auth") // Prefijo base de todas las rutas de este controlador
@RequiredArgsConstructor // Lombok: genera constructor con los campos final — inyección de dependencias
public class AuthControlador {

    // ── Dependencias ──────────────────────────────────────────────────────────

    // Spring inyecta AuthServicioImpl automáticamente al arrancar
    // El controlador solo conoce la interfaz, no la implementación — bajo
    // acoplamiento
    private final AuthServicio authServicio;

    // ── Endpoints ─────────────────────────────────────────────────────────────

    /**
     * Registra un nuevo usuario en el sistema.
     * Endpoint público — no requiere token JWT.
     * Delega toda la lógica al servicio: validación de duplicados,
     * encriptación de contraseña y generación del token.
     *
     * @param dto datos del nuevo usuario (nombre, email, contraseña)
     * @return 201 Created con token JWT listo para usar
     */
    @PostMapping("/registro") // POST /api/auth/registro
    public ResponseEntity<ApiRespuesta<AuthRespuestaDto>> registrar(
            @Valid // Activa las validaciones del DTO: @NotBlank, @Email, @Size
            @RequestBody // Convierte el JSON del body en el objeto RegistroRequestDto
            RegistroRequestDto dto) {

        // Delega al servicio — el controlador no tiene lógica de negocio
        AuthRespuestaDto respuesta = authServicio.registrar(dto);

        // Retorna 201 Created envuelto en ApiRespuesta
        // ResponseEntity.status(CREATED) → HTTP 201
        // ApiRespuesta.exitoso() → { exito: true, mensaje: "...", datos: respuesta }
        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(ApiRespuesta.exitoso("Usuario registrado exitosamente", respuesta));
    }

    /**
     * Autentica un usuario existente y retorna un token JWT.
     * Endpoint público — no requiere token JWT.
     * Si las credenciales son incorrectas, el servicio lanza una excepción
     * que el GlobalExceptionHandler convierte en 401 Unauthorized.
     *
     * @param dto credenciales del usuario (email y contraseña)
     * @return 200 OK con token JWT listo para usar
     */
    @PostMapping("/login") // POST /api/auth/login
    public ResponseEntity<ApiRespuesta<AuthRespuestaDto>> login(
            @Valid // Activa validaciones: email con formato válido, contraseña no vacía
            @RequestBody // Convierte el JSON del body en LoginRequestDto
            LoginRequestDto dto) {

        // Delega al servicio — verifica credenciales y genera el token
        AuthRespuestaDto respuesta = authServicio.login(dto);

        // Retorna 200 OK
        // ResponseEntity.ok() es un atajo para ResponseEntity.status(HttpStatus.OK)
        return ResponseEntity.ok(ApiRespuesta.exitoso("Inicio de sesion exitoso", respuesta));
    }
}