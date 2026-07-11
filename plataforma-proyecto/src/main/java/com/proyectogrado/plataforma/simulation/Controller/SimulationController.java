package com.proyectogrado.plataforma.simulation.Controller;

import com.proyectogrado.plataforma.grade.Model.Grade;
import com.proyectogrado.plataforma.simulation.Model.LearningGain;
import com.proyectogrado.plataforma.simulation.Service.SimulationService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.client.RestClientException;

@RestController
@RequestMapping("/api/simulation")
public class SimulationController {

    @Autowired
    private SimulationService service;

    @GetMapping("/student/{studentId}/learning-gain")
    public ResponseEntity<LearningGain> getLearningGain(@PathVariable String studentId) {
        return service.getLearningGainForStudent(studentId)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    @PostMapping("/student/{studentId}/course/{courseId}/apply-learning-gain")
    public ResponseEntity<Grade> applyLearningGain(
            @PathVariable String studentId,
            @PathVariable String courseId) {
        return service.applyLearningGainToGrade(studentId, courseId)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    // El API de Code Red es un servicio externo: si no responde, el cliente
    // recibe 502 en lugar de un 500 generico
    @ExceptionHandler(RestClientException.class)
    public ResponseEntity<Void> handleCodeRedUnavailable(RestClientException exception) {
        return ResponseEntity.status(HttpStatus.BAD_GATEWAY).build();
    }
}
