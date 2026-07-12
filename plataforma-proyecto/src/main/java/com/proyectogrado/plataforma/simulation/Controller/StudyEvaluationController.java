package com.proyectogrado.plataforma.simulation.Controller;

import com.proyectogrado.plataforma.simulation.Model.StudyEvaluation;
import com.proyectogrado.plataforma.simulation.Service.StudyEvaluationService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/study-evaluations")
public class StudyEvaluationController {

    @Autowired
    private StudyEvaluationService service;

    @GetMapping("/course/{courseId}")
    public List<StudyEvaluation> getByCourse(@PathVariable String courseId) {
        return service.findByCourseId(courseId);
    }

    // Asigna (o reasigna) el estudiante a un grupo del estudio. El cuerpo
    // requiere studentId, courseId y studyGroup (EXPERIMENTAL | CONTROL)
    @PostMapping("/assign")
    public ResponseEntity<StudyEvaluation> assignToGroup(@RequestBody StudyEvaluation request) {
        if (request.getStudentId() == null || request.getCourseId() == null || request.getStudyGroup() == null) {
            return ResponseEntity.badRequest().build();
        }
        return ResponseEntity.ok(
                service.assignToGroup(request.getStudentId(), request.getCourseId(), request.getStudyGroup()));
    }

    // Registra o actualiza notas del estudio. Solo se aplican los campos de nota
    // presentes en el cuerpo; el estudiante debe estar asignado previamente (404 si no)
    @PutMapping("/student/{studentId}/course/{courseId}/scores")
    public ResponseEntity<StudyEvaluation> updateScores(
            @PathVariable String studentId,
            @PathVariable String courseId,
            @RequestBody StudyEvaluation scores) {
        return service.updateScores(studentId, courseId, scores)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    // Notas fuera de la escala 0.0-5.0 responden 400 con el detalle del campo
    @ExceptionHandler(IllegalArgumentException.class)
    public ResponseEntity<Map<String, String>> handleInvalidScore(IllegalArgumentException exception) {
        return ResponseEntity.badRequest().body(Map.of("error", exception.getMessage()));
    }
}
