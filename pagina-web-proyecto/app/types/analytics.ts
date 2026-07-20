// ============================================================================
// Contrato de tipos de la Fase 4 (Evaluación Longitudinal / Ganancia de Aprendizaje)
//
// REGLA DE ORO: estas propiedades replican 1:1 la serialización camelCase que
// emite Jackson desde los DTOs de Java (Lombok @Data). NO renombrar, NO pasar a
// snake_case ni envolver en adaptadores de claves: los mismos nombres
// (pretestScore, gananciaTotal, precisionDecisiones, ...) son las COLUMNAS que
// el motor estadístico en Python (pandas) lee del dataset científico exportado.
// Un solo cambio de nombre rompe la exportación y la reproducibilidad del estudio.
//
// Fuente de verdad (backend de Jaider):
//   plataforma-proyecto/src/main/java/com/proyectogrado/plataforma/simulation/
//     Model/StudyDatasetRowDTO.java
//     Model/LearningGain.java
//     Model/StudyGroup.java
//   plataforma-proyecto/src/main/java/com/proyectogrado/plataforma/grade/
//     Model/Grade.java
//     Model/ClassMoment.java
// ============================================================================

/**
 * enum StudyGroup (Java) → Jackson lo serializa por su name().
 * EXPERIMENTAL = usa la experiencia XR (Meta Quest 3); CONTROL = metodología tradicional.
 */
export type StudyGroup = "EXPERIMENTAL" | "CONTROL";

/**
 * StudyDatasetRowDTO.java → GET /api/analytics/export/dataset/{courseId}
 *
 * Fila plana del dataset cuasiexperimental (una por estudiante). Los campos de
 * telemetría son Double (wrapper) en Java y viajan como `null` para el grupo
 * CONTROL: significa "dato no aplicable" (no usa visor), NO un cero medido.
 */
export interface StudyDatasetRow {
  studentId: string;
  studyGroup: StudyGroup;

  // Notas manuales del estudio (escala colombiana 0.0–5.0)
  pretestScore: number | null;
  immediatePosttestScore: number | null;
  deferredPosttestScore: number | null;
  rubricScoreDocente: number | null;

  // Telemetría XR de la ganancia más reciente (null para CONTROL)
  gananciaTotal: number | null;
  precisionDecisiones: number | null;
  eficienciaTemporal: number | null;
  atencionVisual: number | null;
  maniobraBimanual: number | null;
}

/**
 * LearningGain.java (@Document "learning_gains") → GET .../student/{id}/learning-gain
 *
 * Preview recalculado en vivo desde Code Red (sin efectos secundarios). En el
 * preview, `id` y `courseId` llegan `null` porque solo se asignan al persistir
 * (POST apply-learning-gain).
 */
export interface LearningGain {
  id: string | null;
  studentId: string;
  courseId: string | null;
  simulationId: string;

  // Indicadores primarios/secundarios de la matriz de variables (todos [0,1])
  eficienciaTemporal: number | null;
  precisionDecisiones: number | null;
  atencionVisual: number | null;
  maniobraBimanual: number | null;

  /** Compuesto ponderado en [0,1]. La nota oficial inyectada = gananciaTotal × 5.0 */
  gananciaTotal: number | null;

  /** java.time.Instant → ISO-8601 string (p.ej. "2026-07-20T15:04:05Z") */
  fechaCalculo: string;
}

/**
 * grade.Model.ClassMoment.java — momento de clase dentro de Grade.
 * `grade` es un String con la nota formateada a 1 decimal (Locale.US), p.ej. "4.2".
 */
export interface ClassMomentGrade {
  questions: unknown[] | null;
  grade: string | null;
}

/**
 * Grade.java (@Document "grades") → respuesta del POST apply-learning-gain.
 * La nota de la experiencia XR se escribe en `actividadExperiencial.grade`.
 */
export interface Grade {
  gradeId: string;
  studentId: string;
  courseId: string;
  aulaInvertida: ClassMomentGrade | null;
  tallerHabilidad: ClassMomentGrade | null;
  actividadExperiencial: ClassMomentGrade | null;
}
