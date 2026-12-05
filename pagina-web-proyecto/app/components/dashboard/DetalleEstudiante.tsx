"use client";
import React, { useEffect, useState } from "react";
import { Estudiante, ResumenCurso } from "../../types/dashboard";
import { EtiquetaGrupo } from "./ListaEstudiantes";
import { COLOR_CTRL, COLOR_EXP, NOMBRE_BLOQUE, getDashboard, num, pct } from "./utils";

interface Props {
  courseId: string;
  participantCode: string;
  resumen: ResumenCurso | null;
  onBack: () => void;
}

// Barra horizontal simple con el valor al lado
const BarraSimple = ({ valor, color, promedio }: { valor: number | null; color: string; promedio?: number | null }) => (
  <div className="flex items-center gap-3">
    <div className="relative flex-1 h-3 bg-gray-100 rounded">
      {valor != null && (
        <div className="h-3 rounded" style={{ width: `${Math.min(valor, 1) * 100}%`, backgroundColor: color }} />
      )}
      {/* rayita con el promedio del grupo */}
      {promedio != null && (
        <div
          className="absolute -top-1 h-5 w-0.5 bg-gray-700"
          style={{ left: `${Math.min(promedio, 1) * 100}%` }}
          title={`Promedio del grupo: ${pct(promedio)}`}
        />
      )}
    </div>
    <span className="w-14 text-right text-sm tabular-nums">{pct(valor)}</span>
  </div>
);

const Dato = ({ etiqueta, children }: { etiqueta: string; children: React.ReactNode }) => (
  <div>
    <p className="text-xs text-gray-500">{etiqueta}</p>
    <p className="text-sm text-gray-800">{children}</p>
  </div>
);

const formatoFecha = (f: string | null | undefined) => {
  if (!f) return "—";
  // "2026-08-24" sin hora: se arma a mano para que no se corra un día por la zona horaria
  const soloFecha = /^(\d{4})-(\d{2})-(\d{2})$/.exec(f);
  if (soloFecha) return `${Number(soloFecha[3])}/${Number(soloFecha[2])}/${soloFecha[1]}`;
  const d = new Date(f);
  return Number.isNaN(d.getTime()) ? f : d.toLocaleDateString("es-CO");
};

const DetalleEstudiante = ({ courseId, participantCode, resumen, onBack }: Props) => {
  const [estudiante, setEstudiante] = useState<Estudiante | null>(null);
  const [error, setError] = useState<string | null>(null);
  const [cargandoGafas, setCargandoGafas] = useState(false);

  useEffect(() => {
    setEstudiante(null);
    setError(null);
    getDashboard<Estudiante>(`/courses/${courseId}/students/${encodeURIComponent(participantCode)}`)
      .then(setEstudiante)
      .catch((e) => setError(e.message));
  }, [courseId, participantCode]);

  const consultarGafas = async () => {
    setCargandoGafas(true);
    try {
      const data = await getDashboard<Estudiante>(
        `/courses/${courseId}/students/${encodeURIComponent(participantCode)}?incluirTelemetria=true`
      );
      setEstudiante(data);
    } catch (e: any) {
      setError(e.message);
    }
    setCargandoGafas(false);
  };

  if (error) {
    return (
      <div>
        <button onClick={onBack} className="text-sm text-primary-40 hover:underline mb-4">← Volver a la lista</button>
        <p className="text-red-500">{error}</p>
      </div>
    );
  }
  if (!estudiante) return <p className="text-gray-500">Cargando estudiante...</p>;

  const e = estudiante;
  const color = e.studyGroup === "EXPERIMENTAL" ? COLOR_EXP : COLOR_CTRL;
  const grupo = resumen?.grupos?.[e.studyGroup];
  const promedioPre = grupo?.pretest.media != null ? grupo.pretest.media / 12 : null;
  const promedioPost = grupo?.postest.media != null ? grupo.postest.media / 12 : null;

  return (
    <div className="space-y-6">
      <button onClick={onBack} className="text-sm text-primary-40 hover:underline">← Volver a la lista</button>

      <div>
        <h3 className="text-xl font-semibold text-gray-800">
          {e.participantCode} · {e.nombre}
        </h3>
        <div className="flex flex-wrap gap-x-8 gap-y-3 mt-3">
          <Dato etiqueta="Grupo"><EtiquetaGrupo grupo={e.studyGroup} /></Dato>
          <Dato etiqueta="Código">{e.codigo ?? "—"}</Dato>
          <Dato etiqueta="Fecha de la simulación">{formatoFecha(e.fechaIntervencion)}</Dato>
          <Dato etiqueta="Cuenta en SIMA">{e.studentId ?? "No tiene cuenta vinculada"}</Dato>
        </div>
      </div>

      <div className="grid grid-cols-1 md:grid-cols-2 gap-6">
        {/* Conocimientos */}
        <div className="border rounded p-4 space-y-4">
          <h4 className="font-semibold text-gray-800">Conocimientos (pretest y postest)</h4>

          <div>
            <div className="flex justify-between text-sm mb-1">
              <span>Pretest</span>
              <span className="text-gray-500">
                {e.pretest ? `${e.pretest.puntaje} de ${e.pretest.maximo} · ${formatoFecha(e.pretest.fechaRespuesta)}` : "No respondió"}
              </span>
            </div>
            <BarraSimple valor={e.pretest?.porcentaje ?? null} color={color} promedio={promedioPre} />
          </div>
          <div>
            <div className="flex justify-between text-sm mb-1">
              <span>Postest</span>
              <span className="text-gray-500">
                {e.postest ? `${e.postest.puntaje} de ${e.postest.maximo} · ${formatoFecha(e.postest.fechaRespuesta)}` : "No respondió"}
              </span>
            </div>
            <BarraSimple valor={e.postest?.porcentaje ?? null} color={color} promedio={promedioPost} />
          </div>
          {grupo && (
            <p className="text-xs text-gray-500">La línea oscura marca el promedio del grupo.</p>
          )}

          <div className="flex flex-wrap gap-x-8 gap-y-3 pt-2 border-t">
            <Dato etiqueta="Ganancia bruta">
              {e.ganancia?.bruta != null ? `${e.ganancia.bruta > 0 ? "+" : ""}${e.ganancia.bruta} ítems` : "—"}
            </Dato>
            <Dato etiqueta="Ganancia normalizada (g)">{num(e.ganancia?.normalizada)}</Dato>
            <Dato etiqueta="Nivel">{e.ganancia?.nivel ?? "—"}</Dato>
            <Dato etiqueta="Promedio g del grupo">{num(grupo?.gananciaNormalizadaDelGrupo)}</Dato>
          </div>
          {e.ganancia && !e.ganancia.calculable && e.ganancia.motivo && (
            <p className="text-xs text-gray-500">No se calcula la ganancia: {e.ganancia.motivo}.</p>
          )}
        </div>

        {/* Rúbrica */}
        <div className="border rounded p-4 space-y-4">
          <h4 className="font-semibold text-gray-800">Desempeño clínico (rúbrica)</h4>
          {e.rubrica ? (
            <>
              <div className="flex flex-wrap gap-x-8 gap-y-3">
                <Dato etiqueta="Nota">{num(e.rubrica.nota, 1)} / 5.0</Dato>
                <Dato etiqueta="Nivel">{e.rubrica.nivelDesempeno === "basico" ? "básico" : e.rubrica.nivelDesempeno ?? "—"}</Dato>
                <Dato etiqueta="Puntaje">
                  {num(e.rubrica.puntajeBruto, 0)} de {num(e.rubrica.puntajeMaximoAplicable, 0)}
                </Dato>
                <Dato etiqueta="Hitos">
                  {e.rubrica.hitosCumplidos ?? "—"} de {e.rubrica.hitosTotales ?? "—"}
                </Dato>
              </div>
              <div className="space-y-3">
                {Object.keys(NOMBRE_BLOQUE).map((k) => (
                  <div key={k}>
                    <p className="text-sm mb-1">{NOMBRE_BLOQUE[k]}</p>
                    <BarraSimple
                      valor={(e.rubrica?.bloques as any)?.[k] ?? null}
                      color={color}
                      promedio={(grupo?.rubricaBloquesPromedio as any)?.[k] ?? null}
                    />
                  </div>
                ))}
              </div>
            </>
          ) : (
            <p className="text-sm text-gray-500">Este estudiante no tiene rúbrica registrada.</p>
          )}
        </div>
      </div>

      <div className="border rounded p-4">
        <h4 className="font-semibold text-gray-800 mb-1">Evaluación de aula invertida en SIMA</h4>
        <p className="text-sm text-gray-700">
          {e.notaPlataforma != null ? `Nota: ${num(e.notaPlataforma, 1)} / 5.0` : "No ha presentado la evaluación en la plataforma."}
        </p>
        <p className="text-xs text-gray-500 mt-1">Es un instrumento distinto al pretest, por eso se muestra aparte.</p>
      </div>

      {e.studyGroup === "EXPERIMENTAL" && (
        <div className="border rounded p-4">
          <div className="flex items-center justify-between gap-4">
            <h4 className="font-semibold text-gray-800">Datos de las gafas (Code Red)</h4>
            <button
              onClick={consultarGafas}
              disabled={cargandoGafas}
              className="px-3 py-1.5 rounded border border-primary-40 text-primary-40 text-sm hover:bg-gray-50 disabled:opacity-50"
            >
              {cargandoGafas ? "Consultando..." : e.telemetria ? "Volver a consultar" : "Consultar"}
            </button>
          </div>
          {e.telemetria &&
            (e.telemetria.disponible ? (
              <div className="flex flex-wrap gap-x-8 gap-y-3 mt-3">
                <Dato etiqueta="Sesiones">{e.telemetria.sesiones ?? "—"}</Dato>
                <Dato etiqueta="Última sesión">{formatoFecha(e.telemetria.ultimaSesion)}</Dato>
                <Dato etiqueta="Tiempo total">
                  {e.telemetria.tiempoTotalSegundos != null
                    ? `${Math.round(e.telemetria.tiempoTotalSegundos / 60)} min`
                    : "—"}
                </Dato>
                <Dato etiqueta="Decisiones médicas">{e.telemetria.decisionesMedicas ?? "—"}</Dato>
                <Dato etiqueta="Ganancia en el simulador">{num(e.telemetria.gananciaSimulador)}</Dato>
              </div>
            ) : (
              <p className="text-sm text-gray-500 mt-2">
                No se pudo consultar: {e.telemetria.error ?? "sin respuesta del servidor de Code Red"}.
              </p>
            ))}
        </div>
      )}
    </div>
  );
};

export default DetalleEstudiante;
