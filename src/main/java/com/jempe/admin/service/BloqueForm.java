package com.jempe.admin.service;

import com.jempe.admin.entity.BloqueBase;
import jakarta.validation.constraints.*;
import lombok.Getter;
import lombok.Setter;

/** Un bloque que el entrenador agrega a una sesion o a una plantilla. */
@Getter @Setter
public class BloqueForm {

    @NotNull(message = "Elige el tipo de bloque")
    private BloqueBase.Tipo tipo;

    @NotBlank(message = "Ponle un nombre al bloque")
    @Size(max = 200, message = "Máximo 200 caracteres")
    private String nombre;

    @Min(value = 1, message = "Mínimo 1") @Max(value = 99, message = "Revisa el valor")
    private Integer series;

    @Min(value = 1, message = "Mínimo 1") @Max(value = 999, message = "Revisa el valor")
    private Integer repeticiones;

    @Min(value = 1, message = "Mínimo 1")
    private Integer distanciaM;

    @Min(value = 1, message = "Mínimo 1")
    private Integer duracionMin;

    @Min(value = 0, message = "Entre 0 y 100") @Max(value = 100, message = "Entre 0 y 100")
    private Integer esfuerzoPct;

    @Size(max = 1000, message = "Máximo 1000 caracteres")
    private String descripcion;
}
