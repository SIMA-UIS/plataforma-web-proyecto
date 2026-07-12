package com.proyectogrado.plataforma.simulation.Controller;

import com.proyectogrado.plataforma.simulation.Model.StudyDatasetRowDTO;
import com.proyectogrado.plataforma.simulation.Service.AnalyticsExportService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/analytics")
public class AnalyticsExportController {

    @Autowired
    private AnalyticsExportService service;

    // Dataset tabular del estudio cuasiexperimental, listo para consumirse
    // desde Python (pandas). 404 si el curso no tiene evaluaciones registradas
    @GetMapping("/export/dataset/{courseId}")
    public ResponseEntity<List<StudyDatasetRowDTO>> exportDataset(@PathVariable String courseId) {
        List<StudyDatasetRowDTO> dataset = service.exportDataset(courseId);
        if (dataset.isEmpty()) {
            return ResponseEntity.notFound().build();
        }
        return ResponseEntity.ok(dataset);
    }
}
