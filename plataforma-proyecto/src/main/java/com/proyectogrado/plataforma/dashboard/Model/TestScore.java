package com.proyectogrado.plataforma.dashboard.Model;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

// Resultado de una prueba de conocimientos (pretest o postest) de 12 items
@Data
@NoArgsConstructor
@AllArgsConstructor
public class TestScore {

    private Integer puntaje;
    private Integer maximo;

    // Marca temporal de la respuesta (ISO-8601 local, ej. 2026-08-21T07:45:56)
    private String fechaRespuesta;

    // Codigo estudiantil tal como lo escribio el estudiante en el formulario;
    // puede diferir del codigo oficial (errores de digitacion)
    private String codigoReportado;

    // Como se emparejo la respuesta con el participante: "codigo" o "nombre"
    private String emparejadoPor;

    private String modalidadReportada;
}
