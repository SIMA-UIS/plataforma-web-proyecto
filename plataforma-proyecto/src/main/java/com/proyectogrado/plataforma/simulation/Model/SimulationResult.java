package com.proyectogrado.plataforma.simulation.Model;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;
import com.fasterxml.jackson.databind.PropertyNamingStrategies;
import com.fasterxml.jackson.databind.annotation.JsonNaming;
import lombok.Data;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;

import java.util.List;
import java.util.Map;

@Data
@Document(collection = "simulation_results")
@JsonIgnoreProperties(ignoreUnknown = true)
@JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
public class SimulationResult {

    @Id
    @JsonProperty("_id")
    private String id;

    private String idEstudiante;
    private String idSesion;
    private String fechaSimulacion;
    private String horaInicio;
    private String nombreCurso;

    private Double tiempoTotal;

    // Tiempo invertido en cada uno de los 16 momentos clinicos del protocolo HPP
    private List<Double> momentos;

    // Comandos de voz interpretados via NLP (Wit.ai)
    private List<String> decisionesMedicas;

    private List<Map<String, Object>> gazeTimeline;

    // Fijaciones de mirada por area de interes, ej. {"signos_vitales": 6.05}
    private Map<String, Double> gazeDwell;

    private List<Map<String, Object>> handContact;

    private HandContactSummary handContactSummary;

    // Grabaciones de la sesion alojadas en SeaweedFS
    private List<String> urlVideos;
}
