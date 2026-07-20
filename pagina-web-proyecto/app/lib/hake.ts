// ============================================================================
// Índice de Ganancia de Hake (g) — lógica pura, 100% frontend.
//
// El backend NO expone este cálculo: `gananciaTotal` del LearningGain es un
// compuesto de telemetría XR, NO la g de Hake. La g se deriva aquí a partir de
// las notas del estudio (pretest / posttest) sobre la escala colombiana 0.0–5.0.
//
//        g = (post − pre) / (5.0 − pre)
//
// Clasificación científica (Hake, 1998):
//   🔴 BAJA  : g < 0.3
//   🟡 MEDIA : 0.3 ≤ g ≤ 0.7
//   🟢 ALTA  : g > 0.7
// ============================================================================

/** Nota máxima de la escala académica colombiana (techo del rango de mejora posible). */
export const NOTA_MAXIMA = 5.0;

export type HakeLevel = "BAJA" | "MEDIA" | "ALTA";

/** Resultado del cálculo. `g`/`level` son `null` cuando la g no es computable. */
export interface HakeResult {
  g: number | null;
  level: HakeLevel | null;
}

/**
 * Clasifica una g de Hake ya calculada en su franja de mejora.
 * Nota: una g negativa (regresión: post < pre) cae correctamente en "BAJA".
 */
export function classifyHake(g: number): HakeLevel {
  if (g < 0.3) return "BAJA";
  if (g <= 0.7) return "MEDIA";
  return "ALTA";
}

/**
 * Calcula la g de Hake con todas las guardas de seguridad:
 *  - `pre` o `post` nulos          → { g: null, level: null }  (sin dato)
 *  - `pre` >= NOTA_MAXIMA (techo)  → { g: null, level: null }  (evita división por 0
 *                                     y el caso en que no queda margen de mejora)
 *  - `post` < `pre` (regresión)    → g negativa, clasificada como "BAJA" (válido)
 *
 * @param pre  Puntaje pretest (0.0–5.0)
 * @param post Puntaje postest (inmediato para la tarjeta de Hake; diferido para retención)
 */
export function computeHake(
  pre: number | null | undefined,
  post: number | null | undefined,
): HakeResult {
  if (pre == null || post == null) {
    return { g: null, level: null };
  }
  if (pre >= NOTA_MAXIMA) {
    // Denominador <= 0: efecto techo, no hay margen de ganancia que medir.
    return { g: null, level: null };
  }

  const g = (post - pre) / (NOTA_MAXIMA - pre);
  return { g, level: classifyHake(g) };
}
