package com.proyectogrado.plataforma.simulation.Model;

import lombok.Data;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;

// Registro longitudinal del estudio cuasiexperimental (Fase 4): grupo asignado
// y notas manuales de pretest/postest en escala academica 0.0 a 5.0
@Data
@Document(collection = "study_evaluations")
public class StudyEvaluation {

    @Id
    private String id;

    private String studentId;
    private String courseId;
    private StudyGroup studyGroup;

    private Double pretestScore;
    private Double immediatePosttestScore;
    private Double deferredPosttestScore;

    // Nota observacional aplicada por el docente con la rubrica de desempeno clinico
    private Double rubricScoreDocente;
}
