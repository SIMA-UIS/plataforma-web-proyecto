package com.proyectogrado.plataforma.dashboard.Dto;

import com.proyectogrado.plataforma.dashboard.Model.RubricBlocks;
import com.proyectogrado.plataforma.simulation.Model.StudyGroup;
import lombok.Data;

import java.util.Map;

// Vista individual: progreso de conocimientos (pretest -> postest) y
// desempeno clinico (rubrica) de un participante
@Data
public class StudentDashboardDTO {

    private String participantCode;
    private String studentId;
    private String nombre;
    private String codigo;
    private StudyGroup studyGroup;
    private String fechaIntervencion;

    private ScoreView pretest;
    private ScoreView postest;
    private GainView ganancia;
    private RubricView rubrica;

    // Evaluacion de aula invertida dentro de SIMA (0.0 a 5.0), si existe
    private Double notaPlataforma;

    private Completitud completitud;
    private Map<String, String> fuentes;

    // Solo se llena con incluirTelemetria=true y grupo EXPERIMENTAL
    private TelemetryView telemetria;

    @Data
    public static class ScoreView {
        private Integer puntaje;
        private Integer maximo;
        private Double porcentaje;
        private String fechaRespuesta;
    }

    @Data
    public static class GainView {
        // post - pre, en items
        private Integer bruta;
        // Ganancia normalizada de Hake: (post - pre) / (max - pre)
        private Double normalizada;
        // alta (>= 0.7), media (>= 0.3), baja (> 0), sin ganancia (<= 0)
        private String nivel;
        private boolean calculable;
        private String motivo;
    }

    @Data
    public static class RubricView {
        private Double nota;
        private Double porcentaje;
        private Double puntajeBruto;
        private Double puntajeMaximoAplicable;
        // superior (>= 4.5), alto (>= 4.0), basico (>= 3.0), bajo (< 3.0)
        private String nivelDesempeno;
        private RubricBlocks bloques;
        private Integer hitosCumplidos;
        private Integer hitosTotales;
    }

    @Data
    public static class Completitud {
        private boolean pretest;
        private boolean postest;
        private boolean rubrica;
        private boolean usuarioSima;
    }

    @Data
    public static class TelemetryView {
        private boolean disponible;
        private Integer sesiones;
        private String ultimaSesion;
        private Double tiempoTotalSegundos;
        private Integer decisionesMedicas;
        private Double gananciaSimulador;
        private String error;
    }
}
