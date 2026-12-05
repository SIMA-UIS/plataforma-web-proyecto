package com.proyectogrado.plataforma.dashboard.Dto;

import com.proyectogrado.plataforma.dashboard.Model.StudyParticipant;
import lombok.Data;

import java.util.List;

// Lote de respaldo (exportado de los archivos de Drive) para completar en
// SIMA los datos del estudio que aun no estan en la base de datos
@Data
public class SyncRequest {
    private String fuente;
    private List<StudyParticipant> participantes;
}
