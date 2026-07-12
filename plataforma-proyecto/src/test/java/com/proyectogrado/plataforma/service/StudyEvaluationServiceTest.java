package com.proyectogrado.plataforma.service;

import com.proyectogrado.plataforma.EmbedMongoConfig;
import com.proyectogrado.plataforma.simulation.Model.StudyEvaluation;
import com.proyectogrado.plataforma.simulation.Model.StudyGroup;
import com.proyectogrado.plataforma.simulation.Repository.StudyEvaluationRepository;
import com.proyectogrado.plataforma.simulation.Service.StudyEvaluationService;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;

import java.util.Optional;

@SpringBootTest
@Import(EmbedMongoConfig.class)
class StudyEvaluationServiceTest {

    @Autowired
    private StudyEvaluationService service;

    @Autowired
    private StudyEvaluationRepository repository;

    @Test
    void assignToGroupCreatesRecordAndReassignPreservesScores() {
        StudyEvaluation created = service.assignToGroup(
                "student-a@gmail.com", "curso-f4-asignacion", StudyGroup.EXPERIMENTAL);

        Assertions.assertNotNull(created.getId());
        Assertions.assertEquals(StudyGroup.EXPERIMENTAL, created.getStudyGroup());

        StudyEvaluation scores = new StudyEvaluation();
        scores.setPretestScore(3.5);
        service.updateScores("student-a@gmail.com", "curso-f4-asignacion", scores);

        // Reasignar de grupo no debe borrar las notas ya capturadas
        StudyEvaluation reassigned = service.assignToGroup(
                "student-a@gmail.com", "curso-f4-asignacion", StudyGroup.CONTROL);

        Assertions.assertEquals(created.getId(), reassigned.getId());
        Assertions.assertEquals(StudyGroup.CONTROL, reassigned.getStudyGroup());
        Assertions.assertEquals(3.5, reassigned.getPretestScore());

        repository.deleteById(created.getId());
    }

    @Test
    void updateScoresAppliesPartialUpdates() {
        StudyEvaluation created = service.assignToGroup(
                "student-b@gmail.com", "curso-f4-notas", StudyGroup.EXPERIMENTAL);

        StudyEvaluation pretest = new StudyEvaluation();
        pretest.setPretestScore(2.8);
        service.updateScores("student-b@gmail.com", "curso-f4-notas", pretest);

        StudyEvaluation posttests = new StudyEvaluation();
        posttests.setImmediatePosttestScore(4.2);
        posttests.setDeferredPosttestScore(4.0);
        posttests.setRubricScoreDocente(4.5);
        Optional<StudyEvaluation> updated = service.updateScores(
                "student-b@gmail.com", "curso-f4-notas", posttests);

        Assertions.assertTrue(updated.isPresent());
        // El pretest capturado antes se conserva tras la actualizacion parcial
        Assertions.assertEquals(2.8, updated.get().getPretestScore());
        Assertions.assertEquals(4.2, updated.get().getImmediatePosttestScore());
        Assertions.assertEquals(4.0, updated.get().getDeferredPosttestScore());
        Assertions.assertEquals(4.5, updated.get().getRubricScoreDocente());

        repository.deleteById(created.getId());
    }

    @Test
    void updateScoresRejectsOutOfRangeValues() {
        StudyEvaluation created = service.assignToGroup(
                "student-c@gmail.com", "curso-f4-validacion", StudyGroup.CONTROL);

        StudyEvaluation invalid = new StudyEvaluation();
        invalid.setPretestScore(5.5);

        Assertions.assertThrows(IllegalArgumentException.class,
                () -> service.updateScores("student-c@gmail.com", "curso-f4-validacion", invalid));

        repository.deleteById(created.getId());
    }

    @Test
    void updateScoresReturnsEmptyWhenStudentNotAssigned() {
        StudyEvaluation scores = new StudyEvaluation();
        scores.setPretestScore(3.0);

        Optional<StudyEvaluation> result = service.updateScores(
                "no-asignado@gmail.com", "curso-f4-inexistente", scores);

        Assertions.assertTrue(result.isEmpty());
    }
}
