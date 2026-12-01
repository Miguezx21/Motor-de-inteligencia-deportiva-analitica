package com.jempe.admin.service;

import jakarta.validation.constraints.*;
import lombok.Getter;
import lombok.Setter;
import org.springframework.format.annotation.DateTimeFormat;

import java.time.LocalDate;

/** Resultado de una prueba fisica que registra el ENTRENADOR. */
@Getter @Setter
public class ResultadoForm {

    @NotNull(message = "Elige la prueba")
    private Long pruebaId;

    @NotNull(message = "La fecha es obligatoria")
    @PastOrPresent(message = "La fecha no puede ser futura")
    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
    private LocalDate fecha = LocalDate.now();

    @NotNull(message = "El resultado es obligatorio")
    @Positive(message = "Debe ser mayor que 0")
    private Double valor;

    @Min(value = 40, message = "Entre 40 y 230 lpm")
    @Max(value = 230, message = "Entre 40 y 230 lpm")
    private Integer fcMedia;

    @Min(value = 40, message = "Entre 40 y 240 lpm")
    @Max(value = 240, message = "Entre 40 y 240 lpm")
    private Integer fcMax;

    @Size(max = 300, message = "Máximo 300 caracteres")
    private String condiciones;
}
