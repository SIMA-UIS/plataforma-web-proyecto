package com.proyectogrado.plataforma.dashboard.Dto;

import com.proyectogrado.plataforma.simulation.Model.StudyGroup;
import lombok.Data;

import java.time.Instant;
import java.util.List;
import java.util.Map;

// Vista grupal / por curso: todos los participantes segmentados por grupo
@Data
public class CourseDashboardDTO {

    private String courseId;
    private String courseName;

    // Estudiantes inscritos en el curso de SIMA (course.studentIds)
    private int inscritosEnCurso;
    private int participantesEstudio;
    // Participantes cuya cuenta SIMA esta inscrita en el curso
    private int participantesInscritosEnCurso;

    private Map<StudyGroup, GroupSummaryDTO> grupos;
    private List<ComparisonDTO> comparaciones;

    private Instant generadoEn;
}
