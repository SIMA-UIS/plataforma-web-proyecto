package com.proyectogrado.plataforma.dashboard.Dto;

import lombok.Data;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

// Validacion de integridad de los datos del estudio en la base de datos
@Data
public class IntegrityReportDTO {

    private String courseId;
    private int totalParticipantes;
    private Map<String, Integer> porGrupo = new LinkedHashMap<>();

    private List<String> sinGrupo = new ArrayList<>();
    private List<String> sinPretest = new ArrayList<>();
    private List<String> sinPostest = new ArrayList<>();
    private List<String> sinRubrica = new ArrayList<>();
    private List<String> sinUsuarioSima = new ArrayList<>();
    private List<String> codigosDuplicados = new ArrayList<>();
    private List<String> valoresFueraDeRango = new ArrayList<>();
    private List<String> rubricaInconsistente = new ArrayList<>();

    // true si no hay errores (valores fuera de rango, duplicados, sin grupo);
    // los faltantes de pretest/postest se reportan pero no invalidan
    private boolean valido;
}
