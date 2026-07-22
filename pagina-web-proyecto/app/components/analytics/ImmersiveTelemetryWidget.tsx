// Widget de Telemetría Inmersiva (Code Red). Expone en cuadrícula las métricas
// cognitivo-motrices capturadas por el simulador XR contra el rubricScoreDocente.
// Las métricas son [0,1]; para el grupo CONTROL viajan como null (no usa visor).

import type { StudyDatasetRow } from "../../types/analytics";

interface ImmersiveTelemetryWidgetProps {
  row: StudyDatasetRow;
}

type MetricKey =
  | "precisionDecisiones"
  | "eficienciaTemporal"
  | "atencionVisual"
  | "maniobraBimanual";

const METRICS: { key: MetricKey; label: string }[] = [
  { key: "precisionDecisiones", label: "Precisión de decisiones" },
  { key: "eficienciaTemporal", label: "Eficiencia temporal" },
  { key: "atencionVisual", label: "Atención visual" },
  { key: "maniobraBimanual", label: "Maniobra bimanual" },
];

const ImmersiveTelemetryWidget = ({ row }: ImmersiveTelemetryWidgetProps) => {
  const isControl = row.studyGroup === "CONTROL";

  return (
    <div className="rounded-xl border border-gray-200 bg-white p-5 shadow-sm">
      <div className="mb-4 flex items-center justify-between">
        <h3 className="text-sm font-semibold uppercase tracking-wide text-gray-500">
          Telemetría inmersiva (Code Red)
        </h3>
        <span className="rounded-full bg-gray-100 px-2 py-0.5 text-xs font-medium text-gray-600">
          Rúbrica docente: {row.rubricScoreDocente ?? "—"}
        </span>
      </div>

      {isControl ? (
        <p className="text-sm italic text-gray-400">
          Grupo CONTROL: sin telemetría XR (no utiliza el visor).
        </p>
      ) : (
        <div className="grid grid-cols-2 gap-3">
          {METRICS.map(({ key, label }) => {
            const value = row[key];
            const pct = value == null ? null : Math.min(100, Math.max(0, value * 100));
            return (
              <div key={key} className="rounded-lg bg-gray-50 p-3">
                <p className="text-xs text-gray-500">{label}</p>
                <p className="mt-1 text-lg font-semibold text-gray-900">
                  {pct == null ? "N/A" : `${Math.round(pct)}%`}
                </p>
                {pct != null && (
                  <div className="mt-2 h-1.5 w-full rounded-full bg-gray-200">
                    <div
                      className="h-1.5 rounded-full bg-blue-600"
                      style={{ width: `${pct}%` }}
                    />
                  </div>
                )}
              </div>
            );
          })}
        </div>
      )}
    </div>
  );
};

export default ImmersiveTelemetryWidget;
