package com.jempe.admin.service;

import jakarta.validation.constraints.*;
import lombok.Getter;
import lombok.Setter;

/** Lo que el atleta envia cada manana: cuatro estrellas (1 a 5) y una nota. */
@Getter @Setter
public class BienestarForm {

    @NotNull(message = "Marca cómo dormiste")
    @Min(1) @Max(5)
    private Integer sueno;

    @NotNull(message = "Marca tu energía")
    @Min(1) @Max(5)
    private Integer energia;

    @NotNull(message = "Marca cómo sientes tus músculos")
    @Min(1) @Max(5)
    private Integer musculos;

    @NotNull(message = "Marca tu ánimo")
    @Min(1) @Max(5)
    private Integer animo;

    @Size(max = 300, message = "Máximo 300 caracteres")
    private String nota;
}
