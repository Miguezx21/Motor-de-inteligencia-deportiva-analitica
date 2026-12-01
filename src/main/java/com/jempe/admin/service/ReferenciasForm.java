package com.jempe.admin.service;

import com.jempe.admin.entity.PerfilDeportista;
import lombok.Getter;
import lombok.Setter;

import java.util.ArrayList;
import java.util.List;

/** Tabla de perfiles de referencia de una rama (arquetipo x variable). */
@Getter @Setter
public class ReferenciasForm {

    private PerfilDeportista.Rama rama;
    private List<Celda> celdas = new ArrayList<>();

    @Getter @Setter
    public static class Celda {
        private Long arquetipoId;
        private String variable;
        private Double valorTipico;
        private Double tolerancia;
    }
}
