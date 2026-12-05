"use client";
import React, { useEffect, useState } from "react";
import clsx from "clsx";
import { Estudiante, Integridad, ResumenCurso } from "../../types/dashboard";
import { getDashboard } from "./utils";
import ResumenGrupos from "./ResumenGrupos";
import ListaEstudiantes from "./ListaEstudiantes";
import DetalleEstudiante from "./DetalleEstudiante";

interface Props {
  course: { courseId: string; courseName?: string; studentIds?: string[] };
  onClose: () => void;
}

const TABS = ["Por grupo", "Por estudiante"] as const;
type Tab = (typeof TABS)[number];

// Vista del docente con los resultados del estudio (pretest, postest y rúbrica)
const ResultadosEstudio = ({ course, onClose }: Props) => {
  const [tab, setTab] = useState<Tab>("Por grupo");
  const [resumen, setResumen] = useState<ResumenCurso | null>(null);
  const [integridad, setIntegridad] = useState<Integridad | null>(null);
  const [estudiantes, setEstudiantes] = useState<Estudiante[]>([]);
  const [seleccionado, setSeleccionado] = useState<string | null>(null);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState<string | null>(null);

  useEffect(() => {
    const cargar = async () => {
      setLoading(true);
      setError(null);
      try {
        const base = `/courses/${course.courseId}`;
        const [r, est] = await Promise.all([
          getDashboard<ResumenCurso>(`${base}/summary`),
          getDashboard<Estudiante[]>(`${base}/students`),
        ]);
        setResumen(r);
        setEstudiantes(est);
        // la revisión de integridad es opcional, si falla no bloquea la vista
        getDashboard<Integridad>(`${base}/integrity`).then(setIntegridad).catch(() => setIntegridad(null));
      } catch (e: any) {
        setError(e.message || "No se pudieron cargar los resultados.");
      }
      setLoading(false);
    };
    cargar();
  }, [course.courseId]);

  // Matriculados en el curso de SIMA que no tienen registro en el estudio
  // (para que la vista muestre a todos los inscritos, aunque no tengan notas)
  const conDatos = new Set(estudiantes.map((e) => (e.studentId ?? "").toLowerCase()));
  const inscritosSinDatos = (course.studentIds ?? []).filter((id) => !conDatos.has(id.toLowerCase()));

  const sinDatos = resumen && resumen.participantesEstudio === 0 && inscritosSinDatos.length === 0;

  return (
    <div className="max-w-6xl mx-auto p-4 sm:p-6 bg-white">
      <button onClick={onClose} className="text-sm text-primary-40 hover:underline mb-4">
        ← Volver a los cursos
      </button>

      <h2 className="text-2xl font-bold text-gray-800">Resultados del estudio</h2>
      <p className="text-gray-600 mb-6">
        {resumen?.courseName || course.courseName} · comparación del grupo experimental (realidad mixta)
        con el grupo control (simulación tradicional).
      </p>

      <div className="grid grid-cols-2 mb-6 rounded-lg overflow-hidden border border-gray-200 max-w-md">
        {TABS.map((t) => (
          <button
            key={t}
            onClick={() => {
              setTab(t);
              setSeleccionado(null);
            }}
            className={clsx(
              "py-2.5 text-center text-sm md:text-base font-medium transition-colors",
              tab === t ? "bg-[#EDFAFA] text-[#096874]" : "bg-white text-gray-600 hover:bg-gray-100"
            )}
          >
            {t}
          </button>
        ))}
      </div>

      {loading ? (
        <p className="text-gray-500">Cargando resultados...</p>
      ) : error ? (
        <p className="text-red-500">{error}</p>
      ) : sinDatos || !resumen ? (
        <div className="w-full min-h-[120px] border border-dashed border-gray-300 rounded flex items-center justify-center px-4 py-6 text-center text-gray-500 text-sm">
          Este curso todavía no tiene participantes del estudio cargados.
        </div>
      ) : tab === "Por grupo" ? (
        <ResumenGrupos resumen={resumen} integridad={integridad} inscritosSinDatos={inscritosSinDatos} />
      ) : seleccionado ? (
        <DetalleEstudiante
          courseId={course.courseId}
          participantCode={seleccionado}
          resumen={resumen}
          onBack={() => setSeleccionado(null)}
        />
      ) : (
        <ListaEstudiantes estudiantes={estudiantes} inscritosSinDatos={inscritosSinDatos} onSeleccionar={setSeleccionado} />
      )}
    </div>
  );
};

export default ResultadosEstudio;
