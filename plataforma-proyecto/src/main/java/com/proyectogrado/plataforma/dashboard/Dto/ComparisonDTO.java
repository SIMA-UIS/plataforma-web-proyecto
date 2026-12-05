package com.proyectogrado.plataforma.dashboard.Dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

// Contraste experimental vs control para una metrica. hedgesG > 0 favorece
// al grupo experimental. Es descriptivo: la inferencia (pruebas t, ANCOVA)
// se hace en el script de analisis estadistico
@Data
@NoArgsConstructor
@AllArgsConstructor
public class ComparisonDTO {
    private String metrica;
    @JsonProperty("nExperimental")
    private Integer nExperimental;
    @JsonProperty("nControl")
    private Integer nControl;
    private Double mediaExperimental;
    private Double mediaControl;
    private Double diferencia;
    private Double hedgesG;
    // trivial (< 0.2), pequeno (< 0.5), mediano (< 0.8), grande (>= 0.8)
    private String magnitud;
}
