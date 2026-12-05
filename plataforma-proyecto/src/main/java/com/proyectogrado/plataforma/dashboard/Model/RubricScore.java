package com.proyectogrado.plataforma.dashboard.Model;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

// Evaluacion observacional del docente con la rubrica de desempeno clinico HPP.
// El puntaje maximo aplicable es 75 o 77 segun los items que apliquen al caso
@Data
@NoArgsConstructor
@AllArgsConstructor
public class RubricScore {

    private Double puntajeBruto;
    private Double puntajeMaximoAplicable;

    // Nota en escala 0.0 a 5.0 (5 x bruto / aplicable)
    private Double nota;

    private RubricBlocks bloques;

    private Integer hitosCumplidos;
    private Integer hitosTotales;
}
