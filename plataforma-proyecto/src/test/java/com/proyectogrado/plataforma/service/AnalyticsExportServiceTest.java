package com.proyectogrado.plataforma.service;

import com.proyectogrado.plataforma.EmbedMongoConfig;
import com.proyectogrado.plataforma.simulation.Model.LearningGain;
import com.proyectogrado.plataforma.simulation.Model.StudyDatasetRowDTO;
import com.proyectogrado.plataforma.simulation.Model.StudyEvaluation;
import com.proyectogrado.plataforma.simulation.Model.StudyGroup;
import com.proyectogrado.plataforma.simulation.Repository.LearningGainRepository;
import com.proyectogrado.plataforma.simulation.Repository.StudyEvaluationRepository;
import com.proyectogrado.plataforma.simulation.Service.AnalyticsExportService;
import com.proyectogrado.plataforma.simulation.Service.StudyEvaluationService;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;

@SpringBootTest
@Import(EmbedMongoConfig.class)
class AnalyticsExportServiceTest {

    private static final String COURSE_ID = "curso-f4-export";

    @Autowired
    private AnalyticsExportService exportService;

    @Autowired
    private StudyEvaluationService studyEvaluationService;

    @Autowired
    private StudyEvaluationRepository studyEvaluationRepository;

    @Autowired
    private LearningGainRepository learningGainRepository;

    private LearningGain buildGain(String studentId, double gananciaTotal, Instant fechaCalculo) {
        LearningGain gain = new LearningGain();
        gain.setStudentId(studentId);
        gain.setCourseId(COURSE_ID);
        gain.setSimulationId("sim-" + fechaCalculo.toEpochMilli());
        gain.setEficienciaTemporal(0.9);
        gain.setPrecisionDecisiones(0.8);
        gain.setAtencionVisual(0.7);
        gain.setManiobraBimanual(0.6);
        gain.setGananciaTotal(gananciaTotal);
        gain.setFechaCalculo(fechaCalculo);
        return gain;
    }

    @Test
    void exportJoinsLatestTelemetryForExperimentalAndLeavesControlNull() {
        StudyEvaluation experimental = studyEvaluationService.assignToGroup(
                "exp@gmail.com", COURSE_ID, StudyGroup.EXPERIMENTAL);
        StudyEvaluation control = studyEvaluationService.assignToGroup(
                "ctrl@gmail.com", COURSE_ID, StudyGroup.CONTROL);

        StudyEvaluation scores = new StudyEvaluation();
        scores.setPretestScore(2.5);
        scores.setImmediatePosttestScore(4.0);
        studyEvaluationService.updateScores("exp@gmail.com", COURSE_ID, scores);

        // Dos ganancias para el mismo estudiante: la exportacion debe tomar la mas reciente
        LearningGain oldGain = learningGainRepository.save(
                buildGain("exp@gmail.com", 0.50, Instant.now().minus(1, ChronoUnit.HOURS)));
        LearningGain newGain = learningGainRepository.save(
                buildGain("exp@gmail.com", 0.90, Instant.now()));

        List<StudyDatasetRowDTO> dataset = exportService.exportDataset(COURSE_ID);

        Assertions.assertEquals(2, dataset.size());

        StudyDatasetRowDTO expRow = dataset.stream()
                .filter(row -> row.getStudentId().equals("exp@gmail.com"))
                .findFirst().orElseThrow();
        Assertions.assertEquals(StudyGroup.EXPERIMENTAL, expRow.getStudyGroup());
        Assertions.assertEquals(2.5, expRow.getPretestScore());
        Assertions.assertEquals(4.0, expRow.getImmediatePosttestScore());
        Assertions.assertEquals(0.90, expRow.getGananciaTotal());
        Assertions.assertEquals(0.8, expRow.getPrecisionDecisiones());
        Assertions.assertEquals(0.9, expRow.getEficienciaTemporal());
        Assertions.assertEquals(0.7, expRow.getAtencionVisual());
        Assertions.assertEquals(0.6, expRow.getManiobraBimanual());

        StudyDatasetRowDTO ctrlRow = dataset.stream()
                .filter(row -> row.getStudentId().equals("ctrl@gmail.com"))
                .findFirst().orElseThrow();
        Assertions.assertEquals(StudyGroup.CONTROL, ctrlRow.getStudyGroup());
        // El grupo CONTROL no usa el visor: la telemetria viaja como null
        Assertions.assertNull(ctrlRow.getGananciaTotal());
        Assertions.assertNull(ctrlRow.getPrecisionDecisiones());
        Assertions.assertNull(ctrlRow.getEficienciaTemporal());
        Assertions.assertNull(ctrlRow.getAtencionVisual());
        Assertions.assertNull(ctrlRow.getManiobraBimanual());

        studyEvaluationRepository.deleteById(experimental.getId());
        studyEvaluationRepository.deleteById(control.getId());
        learningGainRepository.deleteById(oldGain.getId());
        learningGainRepository.deleteById(newGain.getId());
    }

    @Test
    void exportExperimentalWithoutTelemetryLeavesGainFieldsNull() {
        StudyEvaluation experimental = studyEvaluationService.assignToGroup(
                "exp-sin-sim@gmail.com", "curso-f4-sin-telemetria", StudyGroup.EXPERIMENTAL);

        List<StudyDatasetRowDTO> dataset = exportService.exportDataset("curso-f4-sin-telemetria");

        Assertions.assertEquals(1, dataset.size());
        // Estudiante experimental que aun no realiza la simulacion: dato faltante, no cero
        Assertions.assertNull(dataset.get(0).getGananciaTotal());

        studyEvaluationRepository.deleteById(experimental.getId());
    }

    @Test
    void exportReturnsEmptyListWhenCourseHasNoEvaluations() {
        Assertions.assertTrue(exportService.exportDataset("curso-sin-evaluaciones").isEmpty());
    }
}
