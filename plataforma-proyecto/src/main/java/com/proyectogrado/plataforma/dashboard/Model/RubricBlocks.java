package com.proyectogrado.plataforma.dashboard.Model;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

// Porcentaje de logro (0.0 a 1.0) en cada bloque de la rubrica de desempeno clinico HPP
@Data
@NoArgsConstructor
@AllArgsConstructor
public class RubricBlocks {

    private Double faseInicial;
    private Double farmacologica;
    private Double estabilizacion;
    private Double intervencionAvanzada;
}
