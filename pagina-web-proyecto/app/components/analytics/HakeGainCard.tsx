// Tarjeta del Índice de Ganancia de Hake (g).
// Recibe pretest y postest inmediato, delega el cálculo en el helper puro
// computeHake y muestra g con su semáforo científico + manejo de casos límite.

import { computeHake, NOTA_MAXIMA } from "../../lib/hake";
import Semaphore from "../ui/Semaphore";

interface HakeGainCardProps {
  pretestScore: number | null;
  immediatePosttestScore: number | null;
  title?: string;
}

const HakeGainCard = ({
  pretestScore,
  immediatePosttestScore,
  title = "Ganancia de Hake (g)",
}: HakeGainCardProps) => {
  const { g, level } = computeHake(pretestScore, immediatePosttestScore);

  // Mensaje explicativo cuando g no es computable
  const warning =
    pretestScore == null || immediatePosttestScore == null
      ? "Datos de evaluación incompletos."
      : pretestScore >= NOTA_MAXIMA
        ? "Techo pedagógico: el pretest ya es 5.0, no hay margen de ganancia medible."
        : null;

  return (
    <div className="rounded-xl border border-gray-200 bg-white p-5 shadow-sm">
      <div className="flex items-center justify-between">
        <h3 className="text-sm font-semibold uppercase tracking-wide text-gray-500">
          {title}
        </h3>
        <Semaphore level={level} />
      </div>

      <div className="mt-3 flex items-baseline gap-2">
        <span className="text-4xl font-bold text-gray-900">
          {g == null ? "N/A" : g.toFixed(2)}
        </span>
        {g != null && (
          <span className="text-xs text-gray-400">g = (post − pre) / (5.0 − pre)</span>
        )}
      </div>

      <dl className="mt-4 grid grid-cols-2 gap-2 text-sm">
        <div className="flex justify-between rounded-md bg-gray-50 px-3 py-2">
          <dt className="text-gray-500">Pretest</dt>
          <dd className="font-medium text-gray-900">{pretestScore ?? "—"}</dd>
        </div>
        <div className="flex justify-between rounded-md bg-gray-50 px-3 py-2">
          <dt className="text-gray-500">Postest inm.</dt>
          <dd className="font-medium text-gray-900">{immediatePosttestScore ?? "—"}</dd>
        </div>
      </dl>

      {warning && <p className="mt-3 text-xs italic text-amber-600">⚠ {warning}</p>}
      {g != null && g < 0 && (
        <p className="mt-3 text-xs italic text-red-600">
          ⚠ Ganancia negativa: regresión respecto al pretest.
        </p>
      )}
    </div>
  );
};

export default HakeGainCard;
