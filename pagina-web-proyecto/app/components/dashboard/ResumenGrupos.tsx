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
import { FaChartBar, FaBalanceScale, FaUsers, FaClipboardCheck, FaTable } from "react-icons/fa";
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


// Encabezado de sección con la misma franja que usan los contenidos del curso
const Titulo = ({ icono, children, nota }: { icono: React.ReactNode; children: React.ReactNode; nota?: string }) => (
  <div className="mb-4">
    <div className="flex items-center gap-3 bg-gray-100 border-l-4 border-primary-40 rounded-lg p-3">
      <span className="text-primary-40 text-lg ml-1">{icono}</span>
      <h3 className="text-lg font-semibold text-gray-800">{children}</h3>
    </div>
    {nota && <p className="text-sm text-gray-500 mt-2">{nota}</p>}
  </div>
);

// Tarjeta con los números principales de un grupo
const TarjetaGrupo = ({ g, titulo, subtitulo, color }: { g: ResumenGrupo; titulo: string; subtitulo: string; color: string }) => {
  const pre = g.pretest.media != null ? g.pretest.media / 12 : null;
  const post = g.postest.media != null ? g.postest.media / 12 : null;
  const cambio = pre != null && post != null ? (post - pre) * 100 : null;
  return (
    <div className="border border-gray-200 rounded-xl bg-white shadow-sm overflow-hidden">
      <div className="h-1.5" style={{ backgroundColor: color }} />
      <div className="p-5">
        <div className="flex items-start justify-between gap-3">
          <div>
            <h4 className="text-lg font-bold text-gray-800">{titulo}</h4>
            <p className="text-sm text-gray-500">{subtitulo}</p>
          </div>
          <span className="text-sm px-2 py-1 rounded text-gray-600 bg-gray-200 whitespace-nowrap">
            {g.participantes} estudiantes
          </span>
        </div>
        <hr className="border-t border-gray-200 my-4" />
        <div className="grid grid-cols-2 gap-y-5 gap-x-4">
          <div>
            <p className="text-xs font-semibold text-gray-500 uppercase">Pretest</p>
            <p className="text-2xl font-semibold text-gray-800 tabular-nums">{pct(pre)}</p>
            <p className="text-xs text-gray-500">{num(g.pretest.media, 1)} de 12 ítems</p>
          </div>
          <div>
            <p className="text-xs font-semibold text-gray-500 uppercase">Postest</p>
            <p className="text-2xl font-semibold text-gray-800 tabular-nums">{pct(post)}</p>
            <p className="text-xs text-gray-500">
              {num(g.postest.media, 1)} de 12 ítems
              {cambio != null && (
                <span className="ml-1 font-semibold" style={{ color: "#096874" }}>
                  ({cambio >= 0 ? "+" : ""}{cambio.toFixed(0)} pts)
                </span>
              )}
            </p>
          </div>
          <div>
            <p className="text-xs font-semibold text-gray-500 uppercase">Ganancia normalizada</p>
            <p className="text-2xl font-semibold text-gray-800 tabular-nums">{num(g.gananciaNormalizadaDelGrupo)}</p>
            <p className="text-xs text-gray-500">{g.pareados} con pretest y postest</p>
          </div>
          <div>
            <p className="text-xs font-semibold text-gray-500 uppercase">Nota rúbrica</p>
            <p className="text-2xl font-semibold text-gray-800 tabular-nums">
              {num(g.rubricaNota.media, 1)}
              <span className="text-base text-gray-400 font-normal"> / 5.0</span>
            </p>
            <p className="text-xs text-gray-500">{num(g.hitos.media, 1)} hitos de 13 en promedio</p>
          </div>
        </div>
      </div>
    </div>
  );
};

// Escala de un solo tono (de más oscuro = mejor a más claro)
const TONOS = ["#004F58", "#1b8892", "#6CB6C4", "#cfe9ee"];
const TEXTO_TONO = ["#ffffff", "#ffffff", "#0b3b41", "#0b3b41"];

// Barra apilada al 100 % con el reparto de niveles de un grupo
const BarraNiveles = ({ etiqueta, conteos, niveles }: { etiqueta: string; conteos: Record<string, number>; niveles: string[] }) => {
  const total = niveles.reduce((t, n) => t + (conteos?.[n] ?? 0), 0);
  return (
    <div>
      <div className="flex justify-between text-sm mb-1">
        <span className="font-medium text-gray-700">{etiqueta}</span>
        <span className="text-gray-500">{total} estudiantes</span>
      </div>
      <div className="flex h-7 rounded overflow-hidden bg-gray-100 gap-0.5">
        {total > 0 &&
          niveles.map((n, i) => {
            const c = conteos?.[n] ?? 0;
            if (c === 0) return null;
            return (
              <div
                key={n}
                className="flex items-center justify-center text-xs font-semibold"
                style={{ width: `${(c / total) * 100}%`, backgroundColor: TONOS[i], color: TEXTO_TONO[i] }}
                title={`${capitalizar(n)}: ${c}`}
              >
                {c / total >= 0.08 ? c : ""}
              </div>
            );
          })}
      </div>
    </div>
  );
};

const Leyenda = ({ niveles }: { niveles: string[] }) => (
  <div className="flex flex-wrap gap-x-4 gap-y-1 mt-3 text-xs text-gray-600">
    {niveles.map((n, i) => (
      <span key={n} className="inline-flex items-center gap-1.5">
        <span className="inline-block w-3 h-3 rounded-sm" style={{ backgroundColor: TONOS[i] }} />
        {capitalizar(n === "basico" ? "básico" : n)}
      </span>
    ))}
  </div>
);

// Chip de la magnitud del efecto, más intenso mientras más grande
const ChipMagnitud = ({ magnitud }: { magnitud: string | null }) => {
  if (!magnitud) return <span className="text-gray-400">—</span>;
  const estilos: Record<string, string> = {
    trivial: "bg-gray-100 text-gray-600",
    pequeno: "bg-primary-60 text-primary-30",
    mediano: "bg-primary-80 text-primary-30",
    grande: "bg-primary-40 text-white",
  };
  return (
    <span className={`text-xs px-2 py-1 rounded font-medium ${estilos[magnitud] ?? "bg-gray-100 text-gray-600"}`}>
      {magnitud.replace("pequeno", "pequeño")}
    </span>
  );
};

const tarjeta = "border border-gray-200 rounded-xl p-4 bg-white shadow-sm";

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
    <div className="space-y-10">
      <p className="text-sm text-gray-600">
        {resumen.participantesEstudio} participantes en el estudio ({exp.participantes} en el grupo
        experimental y {ctrl.participantes} en el grupo control). {resumen.participantesInscritosEnCurso} de
        ellos están inscritos en el curso dentro de SIMA.
        {inscritosSinDatos.length > 0 &&
          ` Además hay ${inscritosSinDatos.length} ${inscritosSinDatos.length === 1 ? "matriculado" : "matriculados"} en el curso sin datos del estudio; aparecen en la pestaña "Por estudiante" pero no entran en los cálculos.`}
      </p>

      {/* Tarjetas por grupo */}
      <section>
        <Titulo icono={<FaUsers />}>Cómo le fue a cada grupo</Titulo>
        <div className="grid grid-cols-1 md:grid-cols-2 gap-6">
          <TarjetaGrupo g={exp} titulo="Grupo experimental" subtitulo="Simulación con realidad mixta (Code Red)" color={COLOR_EXP} />
          <TarjetaGrupo g={ctrl} titulo="Grupo control" subtitulo="Simulación tradicional" color={COLOR_CTRL} />
        </div>
      </section>

      {/* Gráficas */}
      <section>
        <Titulo icono={<FaChartBar />}>Gráficas</Titulo>
        <div className="grid grid-cols-1 lg:grid-cols-2 gap-6">
          <div className={tarjeta}>
            <h4 className="font-semibold text-gray-800">Pretest y postest</h4>
            <p className="text-xs text-gray-500 mb-2">Porcentaje promedio de respuestas correctas</p>
            <ResponsiveContainer width="100%" height={260}>
              <BarChart data={datosPrePost} margin={{ top: 20, right: 10, left: 0, bottom: 0 }} barGap={2}>
                <CartesianGrid strokeDasharray="3 3" vertical={false} stroke="#e5e7eb" />
                <XAxis dataKey="nombre" tick={{ fontSize: 12 }} />
                <YAxis domain={[0, 100]} tick={{ fontSize: 12 }} width={32} />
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

          <div className={tarjeta}>
            <h4 className="font-semibold text-gray-800">Desempeño en la rúbrica por bloque</h4>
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

          <div className={tarjeta}>
            <h4 className="font-semibold text-gray-800">Nivel de ganancia</h4>
            <p className="text-xs text-gray-500 mb-4">Alta ≥ 0.7, media ≥ 0.3, baja &gt; 0</p>
            <div className="space-y-4">
              <BarraNiveles etiqueta="Experimental" conteos={exp.distribucionNivelGanancia} niveles={niveles} />
              <BarraNiveles etiqueta="Control" conteos={ctrl.distribucionNivelGanancia} niveles={niveles} />
            </div>
            <Leyenda niveles={niveles} />
          </div>

          <div className={tarjeta}>
            <h4 className="font-semibold text-gray-800">Nivel de desempeño en la rúbrica</h4>
            <p className="text-xs text-gray-500 mb-4">Superior ≥ 4.5, alto ≥ 4.0, básico ≥ 3.0</p>
            <div className="space-y-4">
              <BarraNiveles etiqueta="Experimental" conteos={exp.distribucionNivelDesempeno} niveles={desempenos} />
              <BarraNiveles etiqueta="Control" conteos={ctrl.distribucionNivelDesempeno} niveles={desempenos} />
            </div>
            <Leyenda niveles={desempenos} />
          </div>
        </div>
      </section>

      {/* Comparación */}
      <section>
        <Titulo
          icono={<FaBalanceScale />}
          nota="La diferencia es experimental menos control. Un g de Hedges positivo favorece al grupo experimental. Son valores descriptivos; las pruebas de hipótesis se hacen aparte."
        >
          Comparación experimental vs control
        </Titulo>
        <div className="overflow-x-auto border border-gray-200 rounded-xl shadow-sm bg-white">
          <table className="min-w-full text-sm">
            <thead className="bg-gray-50">
              <tr className="text-left text-gray-600 border-b">
                <th className="py-3 px-4">Métrica</th>
                <th className="py-3 px-4 text-right">Experimental</th>
                <th className="py-3 px-4 text-right">Control</th>
                <th className="py-3 px-4 text-right">Diferencia</th>
                <th className="py-3 px-4 text-right">g de Hedges</th>
                <th className="py-3 px-4">Magnitud</th>
              </tr>
            </thead>
            <tbody>
              {resumen.comparaciones.map((c) => (
                <tr key={c.metrica} className="border-b last:border-b-0 hover:bg-gray-50">
                  <td className="py-3 px-4 text-gray-700">{NOMBRE_METRICA[c.metrica] ?? c.metrica}</td>
                  <td className="py-3 px-4 text-right tabular-nums">
                    {formatoMetrica(c.metrica, c.mediaExperimental)}{" "}
                    <span className="text-gray-400 text-xs">(n={c.nExperimental})</span>
                  </td>
                  <td className="py-3 px-4 text-right tabular-nums">
                    {formatoMetrica(c.metrica, c.mediaControl)}{" "}
                    <span className="text-gray-400 text-xs">(n={c.nControl})</span>
                  </td>
                  <td className="py-3 px-4 text-right tabular-nums">{formatoDiferencia(c.metrica, c.diferencia)}</td>
                  <td className="py-3 px-4 text-right tabular-nums font-medium">{num(c.hedgesG)}</td>
                  <td className="py-3 px-4"><ChipMagnitud magnitud={c.magnitud} /></td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      </section>

      {/* Tabla resumen completa */}
      <section>
        <Titulo icono={<FaTable />}>Detalle por grupo</Titulo>
        <div className="overflow-x-auto border border-gray-200 rounded-xl shadow-sm bg-white">
          <table className="min-w-full text-sm">
            <thead className="bg-gray-50">
              <tr className="text-left text-gray-600 border-b">
                <th className="py-3 px-4">Indicador</th>
                <th className="py-3 px-4 text-right">Experimental</th>
                <th className="py-3 px-4 text-right">Control</th>
              </tr>
            </thead>
            <tbody>
              {filas.map(([etiqueta, valor]) => (
                <tr key={etiqueta} className="border-b last:border-b-0 hover:bg-gray-50">
                  <td className="py-2.5 px-4 text-gray-700">{etiqueta}</td>
                  <td className="py-2.5 px-4 text-right tabular-nums">{valor(exp)}</td>
                  <td className="py-2.5 px-4 text-right tabular-nums">{valor(ctrl)}</td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      </section>

      {/* Datos faltantes */}
      {integridad && (
        <section>
          <Titulo icono={<FaClipboardCheck />}>Revisión de los datos</Titulo>
          <div className="border border-gray-200 rounded-xl p-4 bg-gray-50">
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
        </section>
      )}

      <p className="text-xs text-gray-400">
        Datos calculados el {new Date(resumen.generadoEn).toLocaleString("es-CO")}.
      </p>
    </div>
  );
};

export default ResumenGrupos;
