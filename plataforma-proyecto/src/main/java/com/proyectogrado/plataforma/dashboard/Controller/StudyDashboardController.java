package com.proyectogrado.plataforma.dashboard.Controller;

import com.proyectogrado.plataforma.course.Model.Course;
import com.proyectogrado.plataforma.dashboard.Dto.CourseDashboardDTO;
import com.proyectogrado.plataforma.dashboard.Dto.IntegrityReportDTO;
import com.proyectogrado.plataforma.dashboard.Dto.StudentDashboardDTO;
import com.proyectogrado.plataforma.dashboard.Dto.SyncReportDTO;
import com.proyectogrado.plataforma.dashboard.Dto.SyncRequest;
import com.proyectogrado.plataforma.dashboard.Service.StudyAccessService;
import com.proyectogrado.plataforma.dashboard.Service.StudyDashboardService;
import com.proyectogrado.plataforma.dashboard.Service.StudySyncService;
import com.proyectogrado.plataforma.simulation.Model.StudyGroup;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.Map;

// Dashboard de ganancia de aprendizaje y desempeno clinico del estudio
// cuasiexperimental (grupo experimental con Code Red vs grupo control)
@RestController
@RequestMapping("/api/study-dashboard")
@RequiredArgsConstructor
public class StudyDashboardController {

    private final StudyAccessService accessService;
    private final StudyDashboardService dashboardService;
    private final StudySyncService syncService;

    // Consolidado del curso segmentado por grupo, con contraste entre grupos
    @GetMapping("/courses/{courseId}/summary")
    public CourseDashboardDTO getCourseSummary(@PathVariable String courseId) {
        Course course = accessService.requireViewableCourse(courseId);
        return dashboardService.courseSummary(course);
    }

    // Lista de participantes con su progreso individual; ?group=EXPERIMENTAL|CONTROL filtra
    @GetMapping("/courses/{courseId}/students")
    public List<StudentDashboardDTO> getStudents(@PathVariable String courseId,
                                                 @RequestParam(required = false) StudyGroup group) {
        accessService.requireViewableCourse(courseId);
        return dashboardService.listStudents(courseId, group);
    }

    // Detalle de un participante por codigo del estudio (P07) o username de SIMA
    @GetMapping("/courses/{courseId}/students/{participantId}")
    public ResponseEntity<StudentDashboardDTO> getStudent(@PathVariable String courseId,
                                                          @PathVariable String participantId,
                                                          @RequestParam(defaultValue = "false") boolean incluirTelemetria) {
        accessService.requireViewableCourse(courseId);
        return dashboardService.getStudent(courseId, participantId, incluirTelemetria)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    // Validacion de integridad de los datos del estudio guardados en SIMA
    @GetMapping("/courses/{courseId}/integrity")
    public IntegrityReportDTO getIntegrity(@PathVariable String courseId) {
        accessService.requireViewableCourse(courseId);
        return dashboardService.integrity(courseId);
    }

    // Completa en SIMA los datos que falten a partir del lote de respaldo (Drive).
    // Por defecto es simulacion (dryRun=true): reporta lo que haria sin escribir
    @PostMapping("/courses/{courseId}/sync")
    public SyncReportDTO sync(@PathVariable String courseId,
                              @RequestParam(defaultValue = "true") boolean dryRun,
                              @RequestBody SyncRequest request) {
        Course course = accessService.requireAdminCourse(courseId);
        return syncService.sync(course, request, dryRun);
    }

    // Se maneja aqui porque el GlobalExceptionHandler convierte toda Exception en 500
    @ExceptionHandler(ResponseStatusException.class)
    public ResponseEntity<Map<String, String>> handleStatus(ResponseStatusException exception) {
        return ResponseEntity.status(exception.getStatusCode())
                .body(Map.of("error", exception.getReason() == null ? "" : exception.getReason()));
    }

    @ExceptionHandler(IllegalArgumentException.class)
    public ResponseEntity<Map<String, String>> handleInvalidData(IllegalArgumentException exception) {
        return ResponseEntity.badRequest().body(Map.of("error", exception.getMessage()));
    }
}
