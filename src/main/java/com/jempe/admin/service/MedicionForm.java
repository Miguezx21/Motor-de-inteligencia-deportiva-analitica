package com.jempe.admin.service;

import com.jempe.admin.entity.MedicionBiometrica;
import jakarta.validation.constraints.*;
import lombok.Getter;
import lombok.Setter;
import org.springframework.format.annotation.DateTimeFormat;

import java.time.LocalDate;

/** Medicion que registra el ENTRENADOR en Seguimiento. */
@Getter @Setter
public class MedicionForm {

    @NotNull(message = "La fecha es obligatoria")
    @PastOrPresent(message = "La fecha no puede ser futura")
    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
    private LocalDate fecha = LocalDate.now();

    @NotNull(message = "Indica el método")
    private MedicionBiometrica.Metodo metodo;

    @DecimalMin(value = "100", message = "Entre 100 y 230 cm")
    @DecimalMax(value = "230", message = "Entre 100 y 230 cm")
    private Double tallaCm;

    @DecimalMin(value = "20", message = "Entre 20 y 200 kg")
    @DecimalMax(value = "200", message = "Entre 20 y 200 kg")
    private Double pesoKg;

    @DecimalMin(value = "100", message = "Entre 100 y 250 cm")
    @DecimalMax(value = "250", message = "Entre 100 y 250 cm")
    private Double envergaduraCm;

    @DecimalMin(value = "5", message = "Entre 5 y 120 kg")
    @DecimalMax(value = "120", message = "Entre 5 y 120 kg")
    private Double masaMuscularKg;

    @DecimalMin(value = "2", message = "Entre 2 y 60 %")
    @DecimalMax(value = "60", message = "Entre 2 y 60 %")
    private Double grasaPct;

    @Size(max = 300, message = "Máximo 300 caracteres")
    private String notas;

    @AssertTrue(message = "Registra al menos un valor")
    public boolean isAlgunValor() {
        return tallaCm != null || pesoKg != null || envergaduraCm != null
                || masaMuscularKg != null || grasaPct != null;
    }
}
