import Cookies from "js-cookie";

// Colores de los dos grupos en las gráficas (revisados para daltonismo)
export const COLOR_EXP = "#008ba8";
export const COLOR_CTRL = "#d97706";

export const NOMBRE_GRUPO: Record<string, string> = {
  EXPERIMENTAL: "Experimental",
  CONTROL: "Control",
};

export const NOMBRE_BLOQUE: Record<string, string> = {
  faseInicial: "Fase inicial",
  farmacologica: "Farmacológica",
  estabilizacion: "Estabilización",
  intervencionAvanzada: "Intervención avanzada",
};

// GET a /api/study-dashboard/... con el token del usuario
export async function getDashboard<T>(ruta: string): Promise<T> {
  const token = Cookies.get("token");
  const res = await fetch(
    `${process.env.NEXT_PUBLIC_API_URL}/api/study-dashboard${ruta}`,
    { headers: { Authorization: `Bearer ${token}` } }
  );

  if (!res.ok) {
    let mensaje = `Error ${res.status}`;
    if (res.status === 401 || res.status === 403) {
      mensaje = "No tienes permiso para ver los resultados de este curso.";
    } else if (res.status === 404) {
      mensaje = "No se encontraron datos del estudio para este curso.";
    } else {
      try {
        const body = await res.json();
        if (body?.error) mensaje = body.error;
      } catch {
        // la respuesta no era JSON
      }
    }
    throw new Error(mensaje);
  }
  return res.json();
}

// Formatea un número o devuelve "—" si no hay dato
export function num(valor: number | null | undefined, decimales = 2): string {
  if (valor === null || valor === undefined || Number.isNaN(valor)) return "—";
  return valor.toFixed(decimales);
}

export function pct(valor: number | null | undefined, decimales = 0): string {
  if (valor === null || valor === undefined || Number.isNaN(valor)) return "—";
  return `${(valor * 100).toFixed(decimales)} %`;
}

// "media ± DE" para las tablas
export function mediaDE(media: number | null, de: number | null, decimales = 2): string {
  if (media === null || media === undefined) return "—";
  if (de === null || de === undefined) return num(media, decimales);
  return `${num(media, decimales)} ± ${num(de, decimales)}`;
}
