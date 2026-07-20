"use client";

// Dashboard de Analítica Longitudinal (Docente / Investigador).
// Carga el dataset del curso, permite filtrar por grupo (Control vs Experimental),
// seleccionar un estudiante, y aloja los 4 componentes de la Fase 4.

import { useEffect, useMemo, useState } from "react";
import { getStudyDataset } from "../../api/analytics.service";
import type { StudyDatasetRow, StudyGroup } from "../../types/analytics";
import HakeGainCard from "../../components/analytics/HakeGainCard";
import LongitudinalPanel from "../../components/analytics/LongitudinalPanel";
import ImmersiveTelemetryWidget from "../../components/analytics/ImmersiveTelemetryWidget";
import PersistGradeButton from "../../components/analytics/PersistGradeButton";

type GroupFilter = "TODOS" | StudyGroup;

interface AnaliticaPageProps {
  params: { courseId: string };
}

const GROUP_FILTERS: { value: GroupFilter; label: string }[] = [
  { value: "TODOS", label: "Todos" },
  { value: "EXPERIMENTAL", label: "Experimental (XR)" },
  { value: "CONTROL", label: "Control" },
];

const AnaliticaPage = ({ params }: AnaliticaPageProps) => {
  const { courseId } = params;

  const [rows, setRows] = useState<StudyDatasetRow[]>([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState<string | null>(null);
  const [groupFilter, setGroupFilter] = useState<GroupFilter>("TODOS");
  const [selectedStudentId, setSelectedStudentId] = useState<string | null>(null);

  useEffect(() => {
    let active = true;
    setLoading(true);
    getStudyDataset(courseId)
      .then((data) => {
        if (!active) return;
        setRows(data);
        setError(null);
      })
      .catch(() => {
        if (active) setError("No se pudo cargar el dataset del curso.");
      })
      .finally(() => {
        if (active) setLoading(false);
      });
    return () => {
      active = false;
    };
  }, [courseId]);

  const filteredRows = useMemo(
    () => (groupFilter === "TODOS" ? rows : rows.filter((r) => r.studyGroup === groupFilter)),
    [rows, groupFilter],
  );

  const selectedRow = useMemo(
    () =>
      filteredRows.find((r) => r.studentId === selectedStudentId) ?? filteredRows[0] ?? null,
    [filteredRows, selectedStudentId],
  );

  return (
    <main className="mx-auto max-w-6xl px-6 py-8">
      <header className="mb-6">
        <h1 className="text-2xl font-bold text-gray-900">Analítica Longitudinal</h1>
        <p className="text-sm text-gray-500">
          Curso <span className="font-mono">{courseId}</span> · Evaluación cuasiexperimental (Fase 4)
        </p>
      </header>

      {/* Controles: filtro de grupo + selector de estudiante */}
      <div className="mb-6 flex flex-wrap items-center gap-4">
        <div className="inline-flex rounded-lg border border-gray-200 bg-white p-1">
          {GROUP_FILTERS.map(({ value, label }) => (
            <button
              key={value}
              type="button"
              onClick={() => setGroupFilter(value)}
              className={`rounded-md px-3 py-1.5 text-sm font-medium transition ${
                groupFilter === value
                  ? "bg-blue-600 text-white"
                  : "text-gray-600 hover:bg-gray-100"
              }`}
            >
              {label}
            </button>
          ))}
        </div>

        <select
          value={selectedRow?.studentId ?? ""}
          onChange={(e) => setSelectedStudentId(e.target.value)}
          disabled={filteredRows.length === 0}
          className="rounded-lg border border-gray-300 bg-white px-3 py-2 text-sm text-gray-700 disabled:opacity-50"
        >
          {filteredRows.length === 0 ? (
            <option value="">Sin estudiantes</option>
          ) : (
            filteredRows.map((r) => (
              <option key={r.studentId} value={r.studentId}>
                {r.studentId} · {r.studyGroup}
              </option>
            ))
          )}
        </select>
      </div>

      {loading && <p className="text-sm text-gray-500">Cargando dataset…</p>}
      {error && (
        <p className="rounded-lg bg-red-50 px-4 py-3 text-sm text-red-700 ring-1 ring-inset ring-red-600/20">
          {error}
        </p>
      )}

      {!loading && !error && rows.length === 0 && (
        <p className="text-sm text-gray-500">
          Este curso aún no tiene evaluaciones registradas.
        </p>
      )}

      {!loading && !error && rows.length > 0 && (
        <div className="grid grid-cols-1 gap-5 lg:grid-cols-2">
          {selectedRow && (
            <>
              <HakeGainCard
                pretestScore={selectedRow.pretestScore}
                immediatePosttestScore={selectedRow.immediatePosttestScore}
              />
              <ImmersiveTelemetryWidget row={selectedRow} />
            </>
          )}

          <div className="lg:col-span-2">
            <LongitudinalPanel rows={filteredRows} />
          </div>

          {selectedRow && (
            <div className="lg:col-span-2">
              <PersistGradeButton studentId={selectedRow.studentId} courseId={courseId} />
            </div>
          )}
        </div>
      )}
    </main>
  );
};

export default AnaliticaPage;
