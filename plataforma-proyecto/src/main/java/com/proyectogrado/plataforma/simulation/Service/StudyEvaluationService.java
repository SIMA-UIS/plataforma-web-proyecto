package com.proyectogrado.plataforma.simulation.Service;

import com.proyectogrado.plataforma.simulation.Model.StudyEvaluation;
import com.proyectogrado.plataforma.simulation.Model.StudyGroup;
import com.proyectogrado.plataforma.simulation.Repository.StudyEvaluationRepository;
import lombok.AllArgsConstructor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Optional;

@Service
@AllArgsConstructor
public class StudyEvaluationService {

    private static final double NOTA_MINIMA = 0.0;
    private static final double NOTA_MAXIMA = 5.0;

    @Autowired
    private StudyEvaluationRepository repository;

    public List<StudyEvaluation> findByCourseId(String courseId) {
        return repository.findByCourseId(courseId);
    }

    // Asigna el estudiante a un grupo del estudio. Si ya tiene registro en el
    // curso, actualiza el grupo preservando las notas ya capturadas
    public StudyEvaluation assignToGroup(String studentId, String courseId, StudyGroup studyGroup) {
        StudyEvaluation evaluation = repository.findByStudentIdAndCourseId(studentId, courseId)
                .orElseGet(() -> {
                    StudyEvaluation newEvaluation = new StudyEvaluation();
                    newEvaluation.setStudentId(studentId);
                    newEvaluation.setCourseId(courseId);
                    return newEvaluation;
                });
        evaluation.setStudyGroup(studyGroup);
        return repository.save(evaluation);
    }

    // Actualizacion parcial de notas: solo sobreescribe los campos que llegan
    // con valor, para que cada momento del estudio (pretest, postest inmediato,
    // postest diferido, rubrica) pueda registrarse en fechas distintas
    public Optional<StudyEvaluation> updateScores(String studentId, String courseId, StudyEvaluation scores) {
        return repository.findByStudentIdAndCourseId(studentId, courseId)
                .map(evaluation -> {
                    if (scores.getPretestScore() != null) {
                        validateScore("pretestScore", scores.getPretestScore());
                        evaluation.setPretestScore(scores.getPretestScore());
                    }
                    if (scores.getImmediatePosttestScore() != null) {
                        validateScore("immediatePosttestScore", scores.getImmediatePosttestScore());
                        evaluation.setImmediatePosttestScore(scores.getImmediatePosttestScore());
                    }
                    if (scores.getDeferredPosttestScore() != null) {
                        validateScore("deferredPosttestScore", scores.getDeferredPosttestScore());
                        evaluation.setDeferredPosttestScore(scores.getDeferredPosttestScore());
                    }
                    if (scores.getRubricScoreDocente() != null) {
                        validateScore("rubricScoreDocente", scores.getRubricScoreDocente());
                        evaluation.setRubricScoreDocente(scores.getRubricScoreDocente());
                    }
                    return repository.save(evaluation);
                });
    }

    private void validateScore(String field, double value) {
        if (value < NOTA_MINIMA || value > NOTA_MAXIMA) {
            throw new IllegalArgumentException(
                    field + " debe estar entre " + NOTA_MINIMA + " y " + NOTA_MAXIMA + ", recibido: " + value);
        }
    }
}
