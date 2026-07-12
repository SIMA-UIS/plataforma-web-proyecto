package com.proyectogrado.plataforma.simulation.Service;

import com.proyectogrado.plataforma.simulation.Model.StudyDatasetRowDTO;
import com.proyectogrado.plataforma.simulation.Model.StudyEvaluation;
import com.proyectogrado.plataforma.simulation.Model.StudyGroup;
import com.proyectogrado.plataforma.simulation.Repository.LearningGainRepository;
import com.proyectogrado.plataforma.simulation.Repository.StudyEvaluationRepository;
import lombok.AllArgsConstructor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
@AllArgsConstructor
public class AnalyticsExportService {

    @Autowired
    private StudyEvaluationRepository studyEvaluationRepository;

    @Autowired
    private LearningGainRepository learningGainRepository;

    // Consolida el dataset del estudio para el analisis estadistico en Python:
    // una fila por estudiante con sus notas manuales y, si pertenece al grupo
    // EXPERIMENTAL, la telemetria de su ganancia de aprendizaje mas reciente.
    // Los estudiantes CONTROL no usan el visor, por lo que sus campos de
    // telemetria quedan explicitamente en null (dato no aplicable)
    public List<StudyDatasetRowDTO> exportDataset(String courseId) {
        List<StudyEvaluation> evaluations = studyEvaluationRepository.findByCourseId(courseId);
        return evaluations.stream()
                .map(evaluation -> toRow(evaluation, courseId))
                .toList();
    }

    private StudyDatasetRowDTO toRow(StudyEvaluation evaluation, String courseId) {
        StudyDatasetRowDTO row = new StudyDatasetRowDTO();
        row.setStudentId(evaluation.getStudentId());
        row.setStudyGroup(evaluation.getStudyGroup());
        row.setPretestScore(evaluation.getPretestScore());
        row.setImmediatePosttestScore(evaluation.getImmediatePosttestScore());
        row.setDeferredPosttestScore(evaluation.getDeferredPosttestScore());
        row.setRubricScoreDocente(evaluation.getRubricScoreDocente());

        if (evaluation.getStudyGroup() == StudyGroup.EXPERIMENTAL) {
            learningGainRepository
                    .findTopByStudentIdAndCourseIdOrderByFechaCalculoDesc(evaluation.getStudentId(), courseId)
                    .ifPresent(gain -> {
                        row.setGananciaTotal(gain.getGananciaTotal());
                        row.setPrecisionDecisiones(gain.getPrecisionDecisiones());
                        row.setEficienciaTemporal(gain.getEficienciaTemporal());
                        row.setAtencionVisual(gain.getAtencionVisual());
                        row.setManiobraBimanual(gain.getManiobraBimanual());
                    });
        }
        return row;
    }
}
