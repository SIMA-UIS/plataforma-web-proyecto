"use client";
import React from "react";
import {
  BarChart,
  Bar,
  XAxis,
  YAxis,
  CartesianGrid,
  Tooltip,
  Legend,
  ResponsiveContainer,
  LabelList,
} from "recharts";
import { Comparacion, Integridad, ResumenCurso, ResumenGrupo } from "../../types/dashboard";
import { COLOR_CTRL, COLOR_EXP, NOMBRE_BLOQUE, mediaDE, num, pct } from "./utils";

interface Props {
  resumen: ResumenCurso;
  integridad: Integridad | null;
  inscritosSinDatos: string[];
}

const NOMBRE_METRICA: Record<string, string> = {
  pretest_porcentaje: "Pretest",
  postest_porcentaje: "Postest",
  ganancia_bruta: "Ganancia bruta (ítems)",
  ganancia_normalizada: "Ganancia normalizada",
  rubrica_nota: "Nota de la rúbrica (0 a 5)",
  rubrica_porcentaje: "Rúbrica (% del puntaje)",
  rubrica_hitos: "Hitos cumplidos",
};

const METRICAS_EN_PORCENTAJE = ["pretest_porcentaje", "postest_porcentaje", "rubrica_porcentaje"];

const formatoMetrica = (metrica: string, valor: number | null) =>
  METRICAS_EN_PORCENTAJE.includes(metrica) ? pct(valor, 1) : num(valor);

// La diferencia entre dos porcentajes va en puntos porcentuales
const formatoDiferencia = (metrica: string, valor: number | null) =>
  METRICAS_EN_PORCENTAJE.includes(metrica)
    ? valor == null ? "—" : `${(valor * 100).toFixed(1)} pts`
    : num(valor);

const capitalizar = (t: string) => t.charAt(0).toUpperCase() + t.slice(1);

// Que la leyenda salga siempre Experimental y luego Control
const ordenLeyenda = (item: any) => (item?.value === "Experimental" ? 0 : 1);

const buscar = (comparaciones: Comparacion[], metrica: string) =>
  comparaciones.find((c) => c.metrica === metrica);

// Para el tooltip y las etiquetas de las barras
const formatoPct = (v: any) => (typeof v === "number" ? `${v.toFixed(0)} %` : "—");

const ResumenGrupos = ({ resumen, integridad, inscritosSinDatos }: Props) => {
  const exp = resumen.grupos.EXPERIMENTAL;
  const ctrl = resumen.grupos.CONTROL;

  // Filas de la tabla de resumen: [etiqueta, valor experimental, valor control]
  const filas: [string, (g: ResumenGrupo) => string][] = [
    ["Participantes", (g) => String(g.participantes)],
    ["Con pretest / con postest", (g) => `${g.conPretest} / ${g.conPostest}`],
    ["Con pretest y postest (pareados)", (g) => String(g.pareados)],
    ["Pretest, ítems de 12 (media ± DE)", (g) => mediaDE(g.pretest.media, g.pretest.desviacionEstandar)],
    ["Postest, ítems de 12 (media ± DE)", (g) => mediaDE(g.postest.media, g.postest.desviacionEstandar)],
    ["Ganancia bruta (media ± DE)", (g) => mediaDE(g.gananciaBruta.media, g.gananciaBruta.desviacionEstandar)],
    ["Ganancia normalizada individual (media)", (g) => num(g.gananciaNormalizada.media)],
    ["Ganancia normalizada del grupo ⟨g⟩", (g) => num(g.gananciaNormalizadaDelGrupo)],
    ["Con rúbrica", (g) => String(g.conRubrica)],
    ["Nota rúbrica (media ± DE)", (g) => mediaDE(g.rubricaNota.media, g.rubricaNota.desviacionEstandar)],
    ["Hitos cumplidos (media)", (g) => num(g.hitos.media, 1)],
  ];

  // Gráfica 1: pretest vs postest en % promedio
  const pre = buscar(resumen.comparaciones, "pretest_porcentaje");
  const post = buscar(resumen.comparaciones, "postest_porcentaje");
  const datosPrePost = [
    {
      nombre: "Pretest",
      Experimental: pre?.mediaExperimental != null ? pre.mediaExperimental * 100 : null,
      Control: pre?.mediaControl != null ? pre.mediaControl * 100 : null,
    },
    {
      nombre: "Postest",
      Experimental: post?.mediaExperimental != null ? post.mediaExperimental * 100 : null,
      Control: post?.mediaControl != null ? post.mediaControl * 100 : null,
    },
  ];

  // Gráfica 2: logro promedio por bloque de la rúbrica
  const datosBloques = Object.keys(NOMBRE_BLOQUE).map((k) => {
    const e = exp.rubricaBloquesPromedio?.[k as keyof typeof NOMBRE_BLOQUE];
    const c = ctrl.rubricaBloquesPromedio?.[k as keyof typeof NOMBRE_BLOQUE];
    return {
      nombre: NOMBRE_BLOQUE[k],
      Experimental: e != null ? e * 100 : null,
      Control: c != null ? c * 100 : null,
    };
  });

  const niveles = ["alta", "media", "baja", "sin ganancia"];
  const desempenos = ["superior", "alto", "basico", "bajo"];

  const faltantes = integridad
    ? [
        ["Sin pretest", integridad.sinPretest],
        ["Sin postest", integridad.sinPostest],
        ["Sin rúbrica", integridad.sinRubrica],
        ["Sin cuenta en SIMA", integridad.sinUsuarioSima],
        ["Sin grupo asignado", integridad.sinGrupo],
        ["Códigos duplicados", integridad.codigosDuplicados],
        ["Valores fuera de rango", integridad.valoresFueraDeRango],
        ["Rúbrica que no cuadra", integridad.rubricaInconsistente],
        ["Matriculados sin datos del estudio", inscritosSinDatos],
      ].filter(([, lista]) => (lista as string[]).length > 0)
    : [];

  return (
    <div className="space-y-8">
      <p className="text-sm text-gray-600">
        {resumen.participantesEstudio} participantes en el estudio ({exp.participantes} en el grupo
        experimental y {ctrl.participantes} en el grupo control). {resumen.participantesInscritosEnCurso} de
        ellos están inscritos en el curso dentro de SIMA.
        {inscritosSinDatos.length > 0 &&
          ` Además hay ${inscritosSinDatos.length} ${inscritosSinDatos.length === 1 ? "matriculado" : "matriculados"} en el curso sin datos del estudio; aparecen en la pestaña "Por estudiante" pero no entran en los cálculos.`}
      </p>

      {/* Tabla resumen */}
      <div>
        <h3 className="text-lg font-semibold text-gray-800 mb-3">Resumen por grupo</h3>
        <div className="overflow-x-auto border rounded">
          <table className="min-w-full text-sm">
            <thead className="bg-gray-50">
              <tr className="text-left text-gray-600 border-b">
                <th className="py-2 px-3">Indicador</th>
                <th className="py-2 px-3 text-right">Experimental</th>
                <th className="py-2 px-3 text-right">Control</th>
              </tr>
            </thead>
            <tbody>
              {filas.map(([etiqueta, valor]) => (
                <tr key={etiqueta} className="border-b last:border-b-0">
                  <td className="py-2 px-3 text-gray-700">{etiqueta}</td>
                  <td className="py-2 px-3 text-right tabular-nums">{valor(exp)}</td>
                  <td className="py-2 px-3 text-right tabular-nums">{valor(ctrl)}</td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      </div>

      {/* Gráficas */}
      <div className="grid grid-cols-1 lg:grid-cols-2 gap-6">
        <div className="border rounded p-4">
          <h3 className="font-semibold text-gray-800">Pretest y postest</h3>
          <p className="text-xs text-gray-500 mb-2">Porcentaje promedio de respuestas correctas</p>
          <ResponsiveContainer width="100%" height={260}>
            <BarChart data={datosPrePost} margin={{ top: 20, right: 10, left: 0, bottom: 0 }} barGap={2}>
              <CartesianGrid strokeDasharray="3 3" vertical={false} stroke="#e5e7eb" />
              <XAxis dataKey="nombre" tick={{ fontSize: 12 }} />
              <YAxis domain={[0, 100]} tickFormatter={(v) => `${v}`} tick={{ fontSize: 12 }} width={32} />
              <Tooltip formatter={formatoPct} cursor={{ fill: "#f3f4f6" }} />
              <Legend wrapperStyle={{ fontSize: 12 }} itemSorter={ordenLeyenda} />
              <Bar dataKey="Experimental" fill={COLOR_EXP} radius={[4, 4, 0, 0]} maxBarSize={40}>
                <LabelList dataKey="Experimental" position="top" formatter={formatoPct} fontSize={11} fill="#374151" />
              </Bar>
              <Bar dataKey="Control" fill={COLOR_CTRL} radius={[4, 4, 0, 0]} maxBarSize={40}>
                <LabelList dataKey="Control" position="top" formatter={formatoPct} fontSize={11} fill="#374151" />
              </Bar>
            </BarChart>
          </ResponsiveContainer>
        </div>

        <div className="border rounded p-4">
          <h3 className="font-semibold text-gray-800">Desempeño en la rúbrica por bloque</h3>
          <p className="text-xs text-gray-500 mb-2">Logro promedio de cada bloque (%)</p>
          <ResponsiveContainer width="100%" height={260}>
            <BarChart data={datosBloques} margin={{ top: 20, right: 10, left: 0, bottom: 0 }} barGap={2}>
              <CartesianGrid strokeDasharray="3 3" vertical={false} stroke="#e5e7eb" />
              <XAxis dataKey="nombre" tick={{ fontSize: 11 }} interval={0} />
              <YAxis domain={[0, 100]} tick={{ fontSize: 12 }} width={32} />
              <Tooltip formatter={formatoPct} cursor={{ fill: "#f3f4f6" }} />
              <Legend wrapperStyle={{ fontSize: 12 }} itemSorter={ordenLeyenda} />
              <Bar dataKey="Experimental" fill={COLOR_EXP} radius={[4, 4, 0, 0]} maxBarSize={28} />
              <Bar dataKey="Control" fill={COLOR_CTRL} radius={[4, 4, 0, 0]} maxBarSize={28} />
            </BarChart>
          </ResponsiveContainer>
        </div>
      </div>

      {/* Comparación */}
      <div>
        <h3 className="text-lg font-semibold text-gray-800 mb-1">Comparación experimental vs control</h3>
        <p className="text-sm text-gray-500 mb-3">
          La diferencia es experimental menos control. Un g de Hedges positivo favorece al grupo
          experimental. Son valores descriptivos; las pruebas de hipótesis se hacen aparte.
        </p>
        <div className="overflow-x-auto border rounded">
          <table className="min-w-full text-sm">
            <thead className="bg-gray-50">
              <tr className="text-left text-gray-600 border-b">
                <th className="py-2 px-3">Métrica</th>
                <th className="py-2 px-3 text-right">Experimental</th>
                <th className="py-2 px-3 text-right">Control</th>
                <th className="py-2 px-3 text-right">Diferencia</th>
                <th className="py-2 px-3 text-right">g de Hedges</th>
                <th className="py-2 px-3">Magnitud</th>
              </tr>
            </thead>
            <tbody>
              {resumen.comparaciones.map((c) => (
                <tr key={c.metrica} className="border-b last:border-b-0">
                  <td className="py-2 px-3 text-gray-700">{NOMBRE_METRICA[c.metrica] ?? c.metrica}</td>
                  <td className="py-2 px-3 text-right tabular-nums">
                    {formatoMetrica(c.metrica, c.mediaExperimental)}{" "}
                    <span className="text-gray-400 text-xs">(n={c.nExperimental})</span>
                  </td>
                  <td className="py-2 px-3 text-right tabular-nums">
                    {formatoMetrica(c.metrica, c.mediaControl)}{" "}
                    <span className="text-gray-400 text-xs">(n={c.nControl})</span>
                  </td>
                  <td className="py-2 px-3 text-right tabular-nums">{formatoDiferencia(c.metrica, c.diferencia)}</td>
                  <td className="py-2 px-3 text-right tabular-nums">{num(c.hedgesG)}</td>
                  <td className="py-2 px-3 text-gray-600">
                    {c.magnitud ? c.magnitud.replace("pequeno", "pequeño") : "—"}
                  </td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      </div>

      {/* Distribuciones */}
      <div className="grid grid-cols-1 md:grid-cols-2 gap-6">
        <div>
          <h3 className="font-semibold text-gray-800 mb-2">Nivel de ganancia (estudiantes)</h3>
          <table className="min-w-full text-sm border rounded">
            <thead className="bg-gray-50">
              <tr className="text-left text-gray-600 border-b">
                <th className="py-2 px-3">Nivel</th>
                <th className="py-2 px-3 text-right">Exp.</th>
                <th className="py-2 px-3 text-right">Control</th>
              </tr>
            </thead>
            <tbody>
              {niveles.map((n) => (
                <tr key={n} className="border-b last:border-b-0">
                  <td className="py-2 px-3">{capitalizar(n)}</td>
                  <td className="py-2 px-3 text-right">{exp.distribucionNivelGanancia?.[n] ?? 0}</td>
                  <td className="py-2 px-3 text-right">{ctrl.distribucionNivelGanancia?.[n] ?? 0}</td>
                </tr>
              ))}
            </tbody>
          </table>
          <p className="text-xs text-gray-500 mt-1">Alta ≥ 0.7, media ≥ 0.3, baja &gt; 0.</p>
        </div>
        <div>
          <h3 className="font-semibold text-gray-800 mb-2">Nivel de desempeño en la rúbrica</h3>
          <table className="min-w-full text-sm border rounded">
            <thead className="bg-gray-50">
              <tr className="text-left text-gray-600 border-b">
                <th className="py-2 px-3">Nivel</th>
                <th className="py-2 px-3 text-right">Exp.</th>
                <th className="py-2 px-3 text-right">Control</th>
              </tr>
            </thead>
            <tbody>
              {desempenos.map((n) => (
                <tr key={n} className="border-b last:border-b-0">
                  <td className="py-2 px-3">{capitalizar(n === "basico" ? "básico" : n)}</td>
                  <td className="py-2 px-3 text-right">{exp.distribucionNivelDesempeno?.[n] ?? 0}</td>
                  <td className="py-2 px-3 text-right">{ctrl.distribucionNivelDesempeno?.[n] ?? 0}</td>
                </tr>
              ))}
            </tbody>
          </table>
          <p className="text-xs text-gray-500 mt-1">Superior ≥ 4.5, alto ≥ 4.0, básico ≥ 3.0.</p>
        </div>
      </div>

      {/* Datos faltantes */}
      {integridad && (
        <div className="border rounded p-4 bg-gray-50">
          <h3 className="font-semibold text-gray-800 mb-2">Revisión de los datos</h3>
          {!integridad.valido && (
            <p className="text-sm text-red-600 mb-2">
              Hay datos con errores. Revísalos antes de usar estos resultados.
            </p>
          )}
          {faltantes.length === 0 ? (
            <p className="text-sm text-gray-600">Todos los participantes tienen sus datos completos.</p>
          ) : (
            <ul className="text-sm text-gray-700 space-y-1">
              {faltantes.map(([etiqueta, lista]) => (
                <li key={etiqueta as string}>
                  <span className="font-medium">{etiqueta as string}:</span>{" "}
                  {(lista as string[]).join(", ")}
                </li>
              ))}
            </ul>
          )}
        </div>
      )}

      <p className="text-xs text-gray-400">
        Datos calculados el {new Date(resumen.generadoEn).toLocaleString("es-CO")}.
      </p>
    </div>
  );
};

export default ResumenGrupos;
