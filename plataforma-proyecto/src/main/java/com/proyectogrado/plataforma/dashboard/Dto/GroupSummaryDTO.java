package com.proyectogrado.plataforma.dashboard.Dto;

import com.proyectogrado.plataforma.simulation.Model.StudyGroup;
import lombok.Data;

import java.util.Map;

// Consolidado de un grupo del estudio dentro de un curso
@Data
public class GroupSummaryDTO {

    private StudyGroup studyGroup;

    private int participantes;
    private int conPretest;
    private int conPostest;
    // Con pretest y postest: base del calculo de ganancia
    private int pareados;
    private int conRubrica;

    private StatsDTO pretest;
    private StatsDTO postest;
    private StatsDTO gananciaBruta;
    private StatsDTO gananciaNormalizada;

    // <g> de Hake del grupo: (media post - media pre) / (max - media pre), solo pareados
    private Double gananciaNormalizadaDelGrupo;

    private Map<String, Integer> distribucionNivelGanancia;

    private StatsDTO rubricaNota;
    private StatsDTO rubricaPorcentaje;
    private Map<String, Double> rubricaBloquesPromedio;
    private StatsDTO hitos;
    private Map<String, Integer> distribucionNivelDesempeno;

    private StatsDTO notaPlataforma;
}
