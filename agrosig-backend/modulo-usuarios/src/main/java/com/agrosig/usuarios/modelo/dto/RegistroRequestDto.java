package com.agrosig.usuarios.modelo.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
public class RegistroRequestDto {
    // nombre
    @NotBlank(message = "El nombre es obligatorio")
    private String nombre;

    // email
    @NotBlank(message = "El email es obligatorio")
    @Email(message = "Formato de email invalido")
    private String email;

    // contrasena
    @NotBlank(message = "La contrasena es obligatoria")
    @Size(min = 8, message = "La contrasena debe tener al menos 8 caracteres")
    private String contrasena;

    /// nombre del negocio
    private String nombreNegocio;

    // numero telefono
    private String telefono;
}
