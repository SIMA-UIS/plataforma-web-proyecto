package com.proyectogrado.plataforma.dashboard.Dto;

import lombok.Data;

import java.util.ArrayList;
import java.util.List;

@Data
public class SyncReportDTO {

    private String courseId;
    private boolean dryRun;
    private String fuente;

    private int recibidos;
    private int creados;
    private int completados;
    private int sinCambios;
    private int vinculadosUsuarioSima;
    private int grupoDesdeSima;
    private int notaPlataformaDesdeSima;

    private List<String> acciones = new ArrayList<>();
    private List<String> advertencias = new ArrayList<>();
}
