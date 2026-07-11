package com.proyectogrado.plataforma.simulation.Model;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.databind.PropertyNamingStrategies;
import com.fasterxml.jackson.databind.annotation.JsonNaming;
import lombok.Data;

@Data
@JsonIgnoreProperties(ignoreUnknown = true)
@JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
public class HandContactSummary {

    private Double totalLeft;
    private Double totalRight;
    private Double totalAny;

    // Contacto simultaneo de ambas manos con el biomodelo, en segundos.
    // Valida el masaje bimanual (Momentos 5 y 11)
    private Double totalBoth;
}
