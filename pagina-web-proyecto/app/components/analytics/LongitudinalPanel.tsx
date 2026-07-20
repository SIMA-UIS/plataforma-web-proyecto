"use client";

// Panel Longitudinal (retención en el tiempo). Traza con Chart.js la evolución
// de los tres momentos del estudio (Pretest → Postest Inmediato → Postest
// Diferido 16 sem) promediados por grupo (Experimental XR vs Control) y resalta
// la delta de retención Δ = deferredPosttestScore − immediatePosttestScore.

import { Line } from "react-chartjs-2";
import {
  Chart as ChartJS,
  CategoryScale,
  LinearScale,
  PointElement,
  LineElement,
  Title,
  Tooltip,
  Legend,
} from "chart.js";
import type { ChartData, ChartOptions } from "chart.js";
import type { StudyDatasetRow, StudyGroup } from "../../types/analytics";

ChartJS.register(CategoryScale, LinearScale, PointElement, LineElement, Title, Tooltip, Legend);

interface LongitudinalPanelProps {
  rows: StudyDatasetRow[];
}

const MOMENTS = ["Pretest", "Postest Inmediato", "Postest Diferido (16 sem)"];

/** Promedio de una lista ignorando nulos; null si no hay datos. */
function avg(values: (number | null)[]): number | null {
  const nums = values.filter((v): v is number => v != null);
  if (nums.length === 0) return null;
  return nums.reduce((a, b) => a + b, 0) / nums.length;
}

/** Serie [pretest, inmediato, diferido] promediada para un grupo. */
function groupSeries(rows: StudyDatasetRow[], group: StudyGroup): (number | null)[] {
  const g = rows.filter((r) => r.studyGroup === group);
  return [
    avg(g.map((r) => r.pretestScore)),
    avg(g.map((r) => r.immediatePosttestScore)),
    avg(g.map((r) => r.deferredPosttestScore)),
  ];
}

/** Δ de retención: diferido − inmediato (negativo = degradación en memoria a largo plazo). */
function retentionDelta(series: (number | null)[]): number | null {
  const immediate = series[1];
  const deferred = series[2];
  if (immediate == null || deferred == null) return null;
  return deferred - immediate;
}

const DeltaBadge = ({ label, delta }: { label: string; delta: number | null }) => {
  if (delta == null) {
    return (
      <div className="rounded-lg bg-gray-50 px-4 py-3">
        <p className="text-xs text-gray-500">{label}</p>
        <p className="mt-1 text-lg font-semibold text-gray-400">Δ N/A</p>
      </div>
    );
  }
  const degrada = delta < 0;
  return (
    <div className={`rounded-lg px-4 py-3 ${degrada ? "bg-red-50" : "bg-green-50"}`}>
      <p className="text-xs text-gray-500">{label}</p>
      <p className={`mt-1 text-lg font-semibold ${degrada ? "text-red-700" : "text-green-700"}`}>
        Δ {delta > 0 ? "+" : ""}
        {delta.toFixed(2)} {degrada ? "↓ degradación" : "↑ retiene"}
      </p>
    </div>
  );
};

const LongitudinalPanel = ({ rows }: LongitudinalPanelProps) => {
  const expSeries = groupSeries(rows, "EXPERIMENTAL");
  const ctrlSeries = groupSeries(rows, "CONTROL");

  const data: ChartData<"line"> = {
    labels: MOMENTS,
    datasets: [
      {
        label: "Experimental (XR)",
        data: expSeries,
        borderColor: "#2563eb",
        backgroundColor: "rgba(37,99,235,0.1)",
        tension: 0.3,
        spanGaps: true,
      },
      {
        label: "Control",
        data: ctrlSeries,
        borderColor: "#64748b",
        backgroundColor: "rgba(100,116,139,0.1)",
        borderDash: [6, 4],
        tension: 0.3,
        spanGaps: true,
      },
    ],
  };

  const options: ChartOptions<"line"> = {
    responsive: true,
    plugins: {
      legend: { position: "top" },
      tooltip: {
        callbacks: {
          label: (ctx) => `${ctx.dataset.label}: ${ctx.formattedValue}`,
        },
      },
    },
    scales: {
      y: { min: 0, max: 5, title: { display: true, text: "Nota (0–5)" } },
    },
  };

  return (
    <div className="rounded-xl border border-gray-200 bg-white p-5 shadow-sm">
      <h3 className="mb-4 text-sm font-semibold uppercase tracking-wide text-gray-500">
        Retención longitudinal
      </h3>
      <Line data={data} options={options} />
      <div className="mt-5 grid grid-cols-2 gap-3">
        <DeltaBadge label="Experimental (XR)" delta={retentionDelta(expSeries)} />
        <DeltaBadge label="Control" delta={retentionDelta(ctrlSeries)} />
      </div>
    </div>
  );
};

export default LongitudinalPanel;
