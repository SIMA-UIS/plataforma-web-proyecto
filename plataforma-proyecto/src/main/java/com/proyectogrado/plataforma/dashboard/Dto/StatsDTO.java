package com.proyectogrado.plataforma.dashboard.Dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

// Estadistica descriptiva de una variable. La desviacion es muestral (n-1);
// con n = 0 todos los campos numericos viajan en null
@Data
@NoArgsConstructor
@AllArgsConstructor
public class StatsDTO {
    private int n;
    private Double media;
    private Double desviacionEstandar;
    private Double mediana;
    private Double minimo;
    private Double maximo;
}
