"use client";
import React, { useMemo, useState } from "react";
import { Estudiante } from "../../types/dashboard";
import { COLOR_CTRL, COLOR_EXP, NOMBRE_GRUPO, num } from "./utils";

interface Props {
  estudiantes: Estudiante[];
  inscritosSinDatos: string[];
  onSeleccionar: (participantCode: string) => void;
}

// Pequeño punto de color + nombre del grupo (el color nunca va solo)
export const EtiquetaGrupo = ({ grupo }: { grupo: string }) => (
  <span className="inline-flex items-center gap-1.5 text-gray-700">
    <span
      className="inline-block w-2.5 h-2.5 rounded-full"
      style={{ backgroundColor: grupo === "EXPERIMENTAL" ? COLOR_EXP : COLOR_CTRL }}
    />
    {NOMBRE_GRUPO[grupo] ?? grupo}
  </span>
);

const puntaje = (p: Estudiante["pretest"]) => (p ? `${p.puntaje}/${p.maximo}` : "—");

const ListaEstudiantes = ({ estudiantes, inscritosSinDatos, onSeleccionar }: Props) => {
  const [grupo, setGrupo] = useState<"TODOS" | "EXPERIMENTAL" | "CONTROL">("TODOS");
  const [busqueda, setBusqueda] = useState("");

  const filtrados = useMemo(() => {
    const texto = busqueda.trim().toLowerCase();
    return estudiantes.filter((e) => {
      if (grupo !== "TODOS" && e.studyGroup !== grupo) return false;
      if (!texto) return true;
      return (
        e.nombre?.toLowerCase().includes(texto) ||
        e.participantCode.toLowerCase().includes(texto) ||
        (e.codigo ?? "").includes(texto)
      );
    });
  }, [estudiantes, grupo, busqueda]);

  // Los matriculados sin datos solo salen con "Todos los grupos" (no tienen grupo)
  const sinDatosFiltrados =
    grupo !== "TODOS"
      ? []
      : inscritosSinDatos.filter((u) => u.toLowerCase().includes(busqueda.trim().toLowerCase()));
  const total = estudiantes.length + inscritosSinDatos.length;
  const mostrados = filtrados.length + sinDatosFiltrados.length;

  return (
    <div className="space-y-4">
      <div className="flex flex-col sm:flex-row gap-3 sm:items-center">
        <input
          type="text"
          placeholder="Buscar por nombre o código"
          value={busqueda}
          onChange={(e) => setBusqueda(e.target.value)}
          className="border rounded px-3 py-2 text-sm w-full sm:w-72"
        />
        <select
          value={grupo}
          onChange={(e) => setGrupo(e.target.value as any)}
          className="border rounded px-3 py-2 text-sm w-full sm:w-48"
        >
          <option value="TODOS">Todos los grupos</option>
          <option value="EXPERIMENTAL">Experimental</option>
          <option value="CONTROL">Control</option>
        </select>
        <span className="text-sm text-gray-500 sm:ml-auto">
          {mostrados} de {total} estudiantes
        </span>
      </div>

      {/* Tabla (pantallas medianas en adelante) */}
      <div className="overflow-x-auto border rounded hidden md:block">
        <table className="min-w-full text-sm">
          <thead className="bg-gray-50">
            <tr className="text-left text-gray-600 border-b">
              <th className="py-2 px-3">Código</th>
              <th className="py-2 px-3">Nombre</th>
              <th className="py-2 px-3">Grupo</th>
              <th className="py-2 px-3 text-right">Pretest</th>
              <th className="py-2 px-3 text-right">Postest</th>
              <th className="py-2 px-3 text-right">Ganancia (g)</th>
              <th className="py-2 px-3 text-right">Rúbrica</th>
              <th className="py-2 px-3"></th>
            </tr>
          </thead>
          <tbody>
            {mostrados === 0 && (
              <tr>
                <td colSpan={8} className="py-6 px-3 text-center text-gray-500">
                  No hay estudiantes que coincidan con la búsqueda.
                </td>
              </tr>
            )}
            {filtrados.map((e) => (
              <tr key={e.participantCode} className="border-b last:border-b-0 hover:bg-gray-50">
                <td className="py-2 px-3 font-medium">{e.participantCode}</td>
                <td className="py-2 px-3">
                  {e.nombre}
                  {!e.completitud?.usuarioSima && (
                    <span className="ml-2 text-xs text-gray-400">(sin cuenta SIMA)</span>
                  )}
                </td>
                <td className="py-2 px-3"><EtiquetaGrupo grupo={e.studyGroup} /></td>
                <td className="py-2 px-3 text-right tabular-nums">{puntaje(e.pretest)}</td>
                <td className="py-2 px-3 text-right tabular-nums">{puntaje(e.postest)}</td>
                <td className="py-2 px-3 text-right tabular-nums">
                  {e.ganancia?.normalizada != null ? (
                    <>
                      {num(e.ganancia.normalizada)}{" "}
                      <span className="text-xs text-gray-500">({e.ganancia.nivel})</span>
                    </>
                  ) : (
                    <span className="text-gray-400">—</span>
                  )}
                </td>
                <td className="py-2 px-3 text-right tabular-nums">{num(e.rubrica?.nota, 1)}</td>
                <td className="py-2 px-3 text-right">
                  <button
                    onClick={() => onSeleccionar(e.participantCode)}
                    className="px-3 py-1 rounded bg-primary-40 text-white hover:bg-primary-50 text-sm"
                  >
                    Ver
                  </button>
                </td>
              </tr>
            ))}
            {sinDatosFiltrados.map((u) => (
              <tr key={u} className="border-b last:border-b-0 text-gray-500">
                <td className="py-2 px-3">—</td>
                <td className="py-2 px-3">{u}</td>
                <td className="py-2 px-3" colSpan={6}>Matriculado en el curso, sin datos del estudio</td>
              </tr>
            ))}
          </tbody>
        </table>
      </div>

      {/* Tarjetas (celular) */}
      <div className="grid gap-3 md:hidden">
        {filtrados.map((e) => (
          <button
            key={e.participantCode}
            onClick={() => onSeleccionar(e.participantCode)}
            className="text-left border rounded-lg p-4 bg-white"
          >
            <p className="font-medium text-gray-800">
              {e.participantCode} · {e.nombre}
            </p>
            <div className="text-sm mt-1"><EtiquetaGrupo grupo={e.studyGroup} /></div>
            <p className="text-sm text-gray-600 mt-2">
              Pre {puntaje(e.pretest)} · Post {puntaje(e.postest)} · g {num(e.ganancia?.normalizada)} ·
              Rúbrica {num(e.rubrica?.nota, 1)}
            </p>
          </button>
        ))}
        {sinDatosFiltrados.map((u) => (
          <div key={u} className="border rounded-lg p-4 bg-white text-gray-500 text-sm">
            {u} · matriculado, sin datos del estudio
          </div>
        ))}
      </div>
    </div>
  );
};

export default ListaEstudiantes;
