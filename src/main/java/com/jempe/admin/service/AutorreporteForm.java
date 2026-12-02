package com.jempe.admin.service;

import com.jempe.admin.entity.PerfilDeportista;
import jakarta.validation.constraints.*;
import lombok.Getter;
import lombok.Setter;

/** Formulario "Mi perfil" que llena el propio atleta al activar su cuenta y despues. */
@Getter @Setter
public class AutorreporteForm {

    @NotNull(message = "Indica tu rama")
    private PerfilDeportista.Rama rama;

    @NotNull(message = "Elige tu modalidad preferida")
    private PerfilDeportista.Modalidad modalidadPreferida;

    @NotNull(message = "Indica cómo estás hoy")
    private PerfilDeportista.Estado estadoActual;

    @Size(max = 300, message = "Máximo 300 caracteres")
    private String estadoNota;

    @Size(max = 300, message = "Máximo 300 caracteres")
    private String objetivoCorto;

    @Size(max = 300, message = "Máximo 300 caracteres")
    private String objetivoLargo;

    @Size(max = 150, message = "Máximo 150 caracteres")
    private String competenciaObjetivo;

    @Min(value = 0, message = "No puede ser negativo")
    @Max(value = 40, message = "Revisa el valor")
    private Integer aniosPracticando;

    @Min(value = 0, message = "No puede ser negativo")
    @Max(value = 60, message = "Revisa el valor")
    private Integer horasSemanales;
}
