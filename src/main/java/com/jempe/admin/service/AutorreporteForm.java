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

    @NotNull(message = "La talla es obligatoria")
    @DecimalMin(value = "100", message = "La talla va en centímetros (entre 100 y 230)")
    @DecimalMax(value = "230", message = "La talla va en centímetros (entre 100 y 230)")
    private Double tallaCm;

    @NotNull(message = "El peso es obligatorio")
    @DecimalMin(value = "20", message = "El peso va en kilogramos (entre 20 y 200)")
    @DecimalMax(value = "200", message = "El peso va en kilogramos (entre 20 y 200)")
    private Double pesoKg;

    @DecimalMin(value = "100", message = "La envergadura va en centímetros (entre 100 y 250)")
    @DecimalMax(value = "250", message = "La envergadura va en centímetros (entre 100 y 250)")
    private Double envergaduraCm;
}
