package com.proyectogrado.plataforma.dashboard.Model;

import com.proyectogrado.plataforma.simulation.Model.StudyGroup;
import lombok.Data;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.CompoundIndex;
import org.springframework.data.mongodb.core.mapping.Document;

import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.Map;

// Participante del estudio cuasiexperimental en un curso: grupo asignado,
// pretest, postest y rubrica de desempeno clinico. Es la fuente unica del
// dashboard de ganancia; los datos que faltaban en SIMA se migran desde Drive
@Data
@Document(collection = "study_participants")
@CompoundIndex(name = "course_participant_idx", def = "{'courseId': 1, 'participantCode': 1}", unique = true)
public class StudyParticipant {

    @Id
    private String id;

    private String courseId;

    // Identificador anonimo del estudio (P01..P40)
    private String participantCode;

    // username de la cuenta SIMA (coleccion user), si se pudo vincular
    private String studentId;

    private String nombre;
    private String codigo;

    private StudyGroup studyGroup;

    // Fecha de la sesion de simulacion (yyyy-MM-dd)
    private String fechaIntervencion;

    private TestScore pretest;
    private TestScore postest;
    private RubricScore rubrica;

    // Nota (0.0 a 5.0) de la evaluacion de aula invertida respondida dentro de
    // SIMA (coleccion grades). Es un instrumento distinto del pretest/postest de
    // Google Forms, por eso se guarda aparte y no reemplaza ninguno de los dos
    private Double notaPlataforma;

    // Origen de cada bloque de datos: SIMA_USER, SIMA_GRADES, DRIVE
    private Map<String, String> fuentes = new LinkedHashMap<>();

    private Instant sincronizadoEn;
}
