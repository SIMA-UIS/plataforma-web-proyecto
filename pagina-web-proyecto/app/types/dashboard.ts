// Tipos de las respuestas de /api/study-dashboard (ver plataforma-proyecto/docs/dashboard-ganancia-api.md)

export type Grupo = "EXPERIMENTAL" | "CONTROL";

export interface Stats {
  n: number;
  media: number | null;
  desviacionEstandar: number | null;
  mediana: number | null;
  minimo: number | null;
  maximo: number | null;
}

export interface Bloques {
  faseInicial: number | null;
  farmacologica: number | null;
  estabilizacion: number | null;
  intervencionAvanzada: number | null;
}

export interface ResumenGrupo {
  studyGroup: Grupo;
  participantes: number;
  conPretest: number;
  conPostest: number;
  pareados: number;
  conRubrica: number;
  pretest: Stats;
  postest: Stats;
  gananciaBruta: Stats;
  gananciaNormalizada: Stats;
  gananciaNormalizadaDelGrupo: number | null;
  distribucionNivelGanancia: Record<string, number>;
  rubricaNota: Stats;
  rubricaPorcentaje: Stats;
  rubricaBloquesPromedio: Bloques | null;
  hitos: Stats;
  distribucionNivelDesempeno: Record<string, number>;
  notaPlataforma: Stats;
}

export interface Comparacion {
  metrica: string;
  mediaExperimental: number | null;
  mediaControl: number | null;
  diferencia: number | null;
  hedgesG: number | null;
  magnitud: string | null;
  nExperimental: number;
  nControl: number;
}

export interface ResumenCurso {
  courseId: string;
  courseName: string;
  inscritosEnCurso: number;
  participantesEstudio: number;
  participantesInscritosEnCurso: number;
  grupos: Record<Grupo, ResumenGrupo>;
  comparaciones: Comparacion[];
  generadoEn: string;
}

export interface Puntaje {
  puntaje: number;
  maximo: number;
  porcentaje: number;
  fechaRespuesta: string | null;
}

export interface Estudiante {
  participantCode: string;
  studentId: string | null;
  nombre: string;
  codigo: string | null;
  studyGroup: Grupo;
  fechaIntervencion: string | null;
  pretest: Puntaje | null;
  postest: Puntaje | null;
  ganancia: {
    bruta: number | null;
    normalizada: number | null;
    nivel: string | null;
    calculable: boolean;
    motivo: string | null;
  } | null;
  rubrica: {
    nota: number | null;
    porcentaje: number | null;
    puntajeBruto: number | null;
    puntajeMaximoAplicable: number | null;
    nivelDesempeno: string | null;
    bloques: Bloques | null;
    hitosCumplidos: number | null;
    hitosTotales: number | null;
  } | null;
  notaPlataforma: number | null;
  completitud: {
    pretest: boolean;
    postest: boolean;
    rubrica: boolean;
    usuarioSima: boolean;
  };
  fuentes: Record<string, string> | null;
  telemetria: {
    disponible: boolean;
    sesiones: number | null;
    ultimaSesion: string | null;
    tiempoTotalSegundos: number | null;
    decisionesMedicas: number | null;
    gananciaSimulador: number | null;
    error: string | null;
  } | null;
}

export interface Integridad {
  courseId: string;
  totalParticipantes: number;
  porGrupo: Record<string, number>;
  sinGrupo: string[];
  sinPretest: string[];
  sinPostest: string[];
  sinRubrica: string[];
  sinUsuarioSima: string[];
  codigosDuplicados: string[];
  valoresFueraDeRango: string[];
  rubricaInconsistente: string[];
  valido: boolean;
}
