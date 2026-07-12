package com.proyectogrado.plataforma.simulation.Model;

import lombok.Data;

// Fila plana del dataset de exportacion cientifica (Hito 4): cruza las notas
// manuales del estudio con la telemetria XR mas reciente del estudiante.
// Para el grupo CONTROL los campos de telemetria viajan como null, senalando
// al analisis en Python que ese dato no aplica (no es un cero medido)
@Data
public class StudyDatasetRowDTO {

    private String studentId;
    private StudyGroup studyGroup;

    private Double pretestScore;
    private Double immediatePosttestScore;
    private Double deferredPosttestScore;
    private Double rubricScoreDocente;

    private Double gananciaTotal;
    private Double precisionDecisiones;
    private Double eficienciaTemporal;
    private Double atencionVisual;
    private Double maniobraBimanual;
}
