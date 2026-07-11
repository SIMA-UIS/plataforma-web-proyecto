package com.proyectogrado.plataforma.simulation.Model;

import lombok.Data;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;

import java.time.Instant;

@Data
@Document(collection = "learning_gains")
public class LearningGain {

    @Id
    private String id;

    private String studentId;
    private String courseId;
    private String simulationId;

    // Indicadores segun la matriz de variables (fase Experiencia de Alta Fidelidad)
    private Double eficienciaTemporal;
    private Double precisionDecisiones;
    private Double atencionVisual;
    private Double maniobraBimanual;

    private Double gananciaTotal;

    private Instant fechaCalculo;
}
