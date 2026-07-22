// ============================================================================
// Servicio de Analítica Longitudinal (Fase 4) — consumo de los endpoints reales
// del backend de Jaider. Sin UI: solo peticiones tipadas + control de errores.
//
// RUTAS: espejan literalmente el @RequestMapping de cada controller de Java
// (/api/simulation, /api/analytics). Esto es intencional y funciona en ambos
// entornos porque nginx (location /api/ { proxy_pass http://server:8081/; })
// ELIMINA un prefijo /api/ al reenviar:
//   prod  : base ".../api" + "/api/simulation/..." = ".../api/api/simulation/..."
//           → nginx quita un /api/ → server:8081/api/simulation/...  → controller ✓
//   dev   : base "http://host:8081" + "/api/simulation/..."          → controller ✓
// (Es el mismo criterio con el que auth.ts alcanza el controller "/auth".)
// ============================================================================

import axios from "axios";
import { http } from "./http";
import type { Grade, LearningGain, StudyDatasetRow } from "../types/analytics";

const SIMULATION = "/api/simulation";
const ANALYTICS = "/api/analytics";

/**
 * Previsualiza la ganancia de aprendizaje del estudiante (recálculo en vivo,
 * sin efectos secundarios). GET /api/simulation/student/{studentId}/learning-gain
 *
 * @returns el LearningGain, o `null` si el estudiante aún no tiene simulaciones
 *          registradas en Code Red (404 esperado, no es una falla del sistema).
 */
export async function getLearningGain(
  studentId: string,
): Promise<LearningGain | null> {
  try {
    const { data } = await http.get<LearningGain>(
      `${SIMULATION}/student/${encodeURIComponent(studentId)}/learning-gain`,
    );
    return data;
  } catch (error) {
    if (isStatus(error, 404)) return null;
    throw error;
  }
}

/**
 * Persiste la calificación oficial: escribe la nota en Grade (idempotente) e
 * inserta el registro histórico en la colección learning_gains.
 * POST /api/simulation/student/{studentId}/course/{courseId}/apply-learning-gain
 *
 * @returns el Grade actualizado, o `null` si no hay ganancia que persistir (404).
 */
export async function applyLearningGain(
  studentId: string,
  courseId: string,
): Promise<Grade | null> {
  try {
    const { data } = await http.post<Grade>(
      `${SIMULATION}/student/${encodeURIComponent(studentId)}/course/${encodeURIComponent(courseId)}/apply-learning-gain`,
    );
    return data;
  } catch (error) {
    if (isStatus(error, 404)) return null;
    throw error;
  }
}

/**
 * Exporta el dataset tabular del estudio para un curso (una fila por estudiante).
 * GET /api/analytics/export/dataset/{courseId}
 *
 * @returns el arreglo de filas, o `[]` si el curso no tiene evaluaciones (404 esperado).
 */
export async function getStudyDataset(
  courseId: string,
): Promise<StudyDatasetRow[]> {
  try {
    const { data } = await http.get<StudyDatasetRow[]>(
      `${ANALYTICS}/export/dataset/${encodeURIComponent(courseId)}`,
    );
    return data;
  } catch (error) {
    if (isStatus(error, 404)) return [];
    throw error;
  }
}

/**
 * `true` si el error corresponde a Code Red (motor XR externo) no disponible.
 * El backend responde 502 Bad Gateway en ese caso; útil para diferenciar en la
 * UI de la Fase 3 ("motor XR no disponible") de otros errores.
 */
export function isCodeRedUnavailable(error: unknown): boolean {
  return isStatus(error, 502);
}

/** Comprueba si un error de Axios trae un código HTTP concreto. */
function isStatus(error: unknown, status: number): boolean {
  return axios.isAxiosError(error) && error.response?.status === status;
}
