package com.proyectogrado.plataforma.simulation.Model;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.databind.PropertyNamingStrategies;
import com.fasterxml.jackson.databind.annotation.JsonNaming;
import lombok.Data;

import java.util.List;

@Data
@JsonIgnoreProperties(ignoreUnknown = true)
@JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
public class HandContactSummary {

    // Segmentos de contacto simultaneo de ambas manos con el biomodelo,
    // usados para validar el masaje bimanual (Momentos 5 y 11)
    private List<Double> totalBoth;

    private Double totalLeft;
    private Double totalRight;
}
