# API del dashboard de ganancia de aprendizaje y desempeño clínico

Endpoints para que el docente vea, por curso, el progreso de conocimientos (pretest → postest) y el desempeño clínico (rúbrica HPP) de los participantes del estudio, comparando el **grupo experimental** (simulación de realidad mixta con Code Red / Meta Quest 3) con el **grupo control** (simulación tradicional).

> Los ejemplos usan datos ficticios. Este repositorio es público: no subas nombres, códigos ni notas reales de estudiantes.

## Rutas base

| Entorno | URL base |
|---|---|
| Backend directo (contenedor `platform_server`) | `http://localhost:8081/api/study-dashboard` |
| Producción vía NGINX (igual que el resto del frontend: `${NEXT_PUBLIC_API_URL}/api/...`) | `https://sima.uis.edu.co/api/api/study-dashboard` |

## Autenticación y permisos

Todas las rutas piden `Authorization: Bearer <JWT>` (el token de `POST /auth/login`).

| Rol | Acceso |
|---|---|
| `ADMIN` | Todos los cursos y todas las rutas, incluida la sincronización |
| `TEACHER` | Solo cursos donde su usuario está en `course.professorIds`. No puede sincronizar |
| `STUDENT` | Sin acceso (403): las notas de otros estudiantes son confidenciales según el consentimiento informado |

Errores: `401/403` sin token o sin permiso, `404` si el curso o el participante no existen, `400` con `{"error": "..."}` si un dato es inválido. Los cuerpos de error del dashboard son `{"error": "mensaje"}`.

## Resumen de endpoints

| Método | Ruta | Para qué |
|---|---|---|
| GET | `/courses/{courseId}/summary` | Consolidado del curso por grupo + contraste experimental vs control |
| GET | `/courses/{courseId}/students` | Lista de participantes con su progreso individual (`?group=EXPERIMENTAL\|CONTROL`) |
| GET | `/courses/{courseId}/students/{participantId}` | Detalle de un participante (código del estudio `P07` o username SIMA) |
| GET | `/courses/{courseId}/integrity` | Validación de integridad de los datos guardados |
| POST | `/courses/{courseId}/sync` | (ADMIN) Completa en SIMA los datos que falten a partir del respaldo de Drive |

El curso del estudio en producción es `6a823a9e92d0e7299c8f62ea` ("Hemorragia postparto 2026(2)").

## Definiciones de las métricas

| Métrica | Cálculo |
|---|---|
| `pretest` / `postest` | Puntaje sobre 12 ítems de los formularios de Google. `porcentaje = puntaje / maximo` |
| `ganancia.bruta` | `post − pre` (ítems) |
| `ganancia.normalizada` | Ganancia de Hake: `(post − pre) / (12 − pre)`. `null` si falta pre o post, o si el pretest ya era 12 (efecto techo; ver `motivo`) |
| `ganancia.nivel` | `alta` (≥ 0.7), `media` (≥ 0.3), `baja` (> 0), `sin ganancia` (≤ 0) |
| `gananciaNormalizadaDelGrupo` | ⟨g⟩ de Hake con promedios del grupo: `(media post − media pre) / (12 − media pre)`, solo participantes con pre y post |
| `rubrica.nota` | Nota 0.0–5.0 de la rúbrica de desempeño clínico (`5 × bruto / aplicable`; aplicable = 75 o 77) |
| `rubrica.porcentaje` | `puntajeBruto / puntajeMaximoAplicable` |
| `rubrica.bloques` | Logro 0–1 en cada bloque: fase inicial, farmacológica, estabilización, intervención avanzada |
| `rubrica.nivelDesempeno` | `superior` (≥ 4.5), `alto` (≥ 4.0), `basico` (≥ 3.0), `bajo` (< 3.0) |
| `notaPlataforma` | Nota 0–5 de la evaluación de aula invertida respondida **dentro de SIMA** (`grades`). Es otro instrumento: no reemplaza el pretest |
| `StatsDTO` | `n`, `media`, `desviacionEstandar` (muestral, n−1; `null` si n < 2), `mediana`, `minimo`, `maximo`. Con n = 0 todo es `null` |
| `comparaciones[].hedgesG` | g de Hedges (d de Cohen con corrección por muestra pequeña). Positivo favorece al experimental. `null` si algún grupo tiene n < 2. `magnitud`: trivial (< 0.2), pequeno (< 0.5), mediano (< 0.8), grande (≥ 0.8) |

Las comparaciones son descriptivas. Las pruebas de hipótesis (t, ANCOVA) se hacen en `scripts/analisis_estadistico_tesis.py`.

---

## GET `/courses/{courseId}/summary`

Vista grupal. `grupos` siempre trae las dos claves `EXPERIMENTAL` y `CONTROL`. `comparaciones` trae siempre 7 métricas en este orden: `pretest_porcentaje`, `postest_porcentaje`, `ganancia_bruta`, `ganancia_normalizada`, `rubrica_nota`, `rubrica_porcentaje`, `rubrica_hitos`.

```http
GET /api/study-dashboard/courses/6a823a9e92d0e7299c8f62ea/summary
Authorization: Bearer <token>
```

```json
{
  "courseId": "6a823a9e92d0e7299c8f62ea",
  "courseName": "Hemorragia postparto 2026(2)",
  "inscritosEnCurso": 3,
  "participantesEstudio": 4,
  "participantesInscritosEnCurso": 3,
  "grupos": {
    "EXPERIMENTAL": { "...": "misma forma que CONTROL" },
    "CONTROL": {
      "studyGroup": "CONTROL",
      "participantes": 2,
      "conPretest": 1,
      "conPostest": 2,
      "pareados": 1,
      "conRubrica": 2,
      "pretest": {
        "n": 1,
        "media": 6.0,
        "desviacionEstandar": null,
        "mediana": 6.0,
        "minimo": 6.0,
        "maximo": 6.0
      },
      "postest": {
        "n": 2,
        "media": 10.5,
        "desviacionEstandar": 0.7071,
        "mediana": 10.5,
        "minimo": 10.0,
        "maximo": 11.0
      },
      "gananciaBruta": {
        "n": 1,
        "media": 5.0,
        "desviacionEstandar": null,
        "mediana": 5.0,
        "minimo": 5.0,
        "maximo": 5.0
      },
      "gananciaNormalizada": {
        "n": 1,
        "media": 0.8333,
        "desviacionEstandar": null,
        "mediana": 0.8333,
        "minimo": 0.8333,
        "maximo": 0.8333
      },
      "gananciaNormalizadaDelGrupo": 0.8333,
      "distribucionNivelGanancia": {
        "alta": 1,
        "media": 0,
        "baja": 0,
        "sin ganancia": 0
      },
      "rubricaNota": {
        "n": 2,
        "media": 3.8,
        "desviacionEstandar": 0.1414,
        "mediana": 3.8,
        "minimo": 3.7,
        "maximo": 3.9
      },
      "rubricaPorcentaje": {
        "n": 2,
        "media": 0.7563,
        "desviacionEstandar": 0.0325,
        "mediana": 0.7563,
        "minimo": 0.7333,
        "maximo": 0.7792
      },
      "rubricaBloquesPromedio": {
        "faseInicial": 0.8125,
        "farmacologica": 0.7353,
        "estabilizacion": 0.7188,
        "intervencionAvanzada": 0.7361
      },
      "hitos": {
        "n": 2,
        "media": 10.0,
        "desviacionEstandar": 0.0,
        "mediana": 10.0,
        "minimo": 10.0,
        "maximo": 10.0
      },
      "distribucionNivelDesempeno": {
        "superior": 0,
        "alto": 0,
        "basico": 2,
        "bajo": 0
      },
      "notaPlataforma": {
        "n": 0,
        "media": null,
        "desviacionEstandar": null,
        "mediana": null,
        "minimo": null,
        "maximo": null
      }
    }
  },
  "comparaciones": [
    {
      "metrica": "ganancia_normalizada",
      "mediaExperimental": 0.125,
      "mediaControl": 0.8333,
      "diferencia": -0.7083,
      "hedgesG": null,
      "magnitud": null,
      "nExperimental": 2,
      "nControl": 1
    },
    {
      "metrica": "rubrica_nota",
      "mediaExperimental": 4.35,
      "mediaControl": 3.8,
      "diferencia": 0.55,
      "hedgesG": 2.8111,
      "magnitud": "grande",
      "nExperimental": 2,
      "nControl": 2
    }
  ],
  "generadoEn": "2026-12-05T22:41:59.184358781Z"
}
```

## GET `/courses/{courseId}/students`

| Parámetro | Tipo | Obligatorio | Descripción |
|---|---|---|---|
| `group` | query `EXPERIMENTAL` \| `CONTROL` | No | Filtra por grupo. Sin él devuelve todos, ordenados por `participantCode` |

Devuelve un arreglo de objetos con la misma forma del detalle; en la lista `telemetria` siempre llega en `null`. Ejemplo de un elemento (sin ese campo):

```json
{
  "participantCode": "P01",
  "studentId": "ana.perez@sima.com",
  "nombre": "Ana Maria Perez Gil",
  "codigo": "2200001",
  "studyGroup": "EXPERIMENTAL",
  "fechaIntervencion": "2026-08-24",
  "pretest": {
    "puntaje": 8,
    "maximo": 12,
    "porcentaje": 0.6667,
    "fechaRespuesta": "2026-08-21T07:49:38"
  },
  "postest": {
    "puntaje": 11,
    "maximo": 12,
    "porcentaje": 0.9167,
    "fechaRespuesta": "2026-08-24T16:34:56"
  },
  "ganancia": {
    "bruta": 3,
    "normalizada": 0.75,
    "nivel": "alta",
    "calculable": true,
    "motivo": null
  },
  "rubrica": {
    "nota": 4.3,
    "porcentaje": 0.8533,
    "puntajeBruto": 64.0,
    "puntajeMaximoAplicable": 75.0,
    "nivelDesempeno": "alto",
    "bloques": {
      "faseInicial": 0.875,
      "farmacologica": 0.8235,
      "estabilizacion": 0.875,
      "intervencionAvanzada": 0.8333
    },
    "hitosCumplidos": 10,
    "hitosTotales": 13
  },
  "notaPlataforma": 3.8,
  "completitud": {
    "pretest": true,
    "postest": true,
    "rubrica": true,
    "usuarioSima": true
  },
  "fuentes": {
    "grupo": "DRIVE",
    "pretest": "DRIVE",
    "notaPlataforma": "SIMA_GRADES",
    "postest": "DRIVE",
    "rubrica": "DRIVE"
  }
}
```

## GET `/courses/{courseId}/students/{participantId}`

| Parámetro | Tipo | Obligatorio | Descripción |
|---|---|---|---|
| `participantId` | path | Sí | Código del estudio (`P01`) o username SIMA (`ana.perez@sima.com`) |
| `incluirTelemetria` | query boolean | No (def. `false`) | Solo para el grupo EXPERIMENTAL: consulta el API de Code Red y agrega un resumen de la última sesión en las gafas. Si el API no responde, `telemetria.disponible = false` y el resto del detalle llega igual |

`404` si no existe. Campos que pueden ser `null`: `studentId` (sin cuenta SIMA), `pretest`, `postest`, `rubrica`, `notaPlataforma`, `ganancia.bruta/normalizada/nivel` (ver `ganancia.motivo`). `completitud` resume qué datos tiene. `fuentes` dice de dónde vino cada dato (`DRIVE`, `SIMA_USER`, `SIMA_GRADES`).

```json
{
    "participantCode": "P01",
    "studentId": "ana.perez@sima.com",
    "nombre": "Ana Maria Perez Gil",
    "codigo": "2200001",
    "studyGroup": "EXPERIMENTAL",
    "fechaIntervencion": "2026-08-24",
    "pretest": {
        "puntaje": 8,
        "maximo": 12,
        "porcentaje": 0.6667,
        "fechaRespuesta": "2026-08-21T07:49:38"
    },
    "postest": {
        "puntaje": 11,
        "maximo": 12,
        "porcentaje": 0.9167,
        "fechaRespuesta": "2026-08-24T16:34:56"
    },
    "ganancia": {
        "bruta": 3,
        "normalizada": 0.75,
        "nivel": "alta",
        "calculable": true,
        "motivo": null
    },
    "rubrica": {
        "nota": 4.3,
        "porcentaje": 0.8533,
        "puntajeBruto": 64.0,
        "puntajeMaximoAplicable": 75.0,
        "nivelDesempeno": "alto",
        "bloques": {
            "faseInicial": 0.875,
            "farmacologica": 0.8235,
            "estabilizacion": 0.875,
            "intervencionAvanzada": 0.8333
        },
        "hitosCumplidos": 10,
        "hitosTotales": 13
    },
    "notaPlataforma": 3.8,
    "completitud": {
        "pretest": true,
        "postest": true,
        "rubrica": true,
        "usuarioSima": true
    },
    "fuentes": {
        "grupo": "DRIVE",
        "pretest": "DRIVE",
        "notaPlataforma": "SIMA_GRADES",
        "postest": "DRIVE",
        "rubrica": "DRIVE"
    },
    "telemetria": {
        "disponible": false,
        "sesiones": null,
        "ultimaSesion": null,
        "tiempoTotalSegundos": null,
        "decisionesMedicas": null,
        "gananciaSimulador": null,
        "error": "API de Code Red no disponible"
    }
}
```

## GET `/courses/{courseId}/integrity`

Reporte de validación. `valido = true` si no hay participantes sin grupo, códigos duplicados, puntajes fuera de rango ni notas de rúbrica que no cuadren con `5 × bruto / aplicable`. Los faltantes de pretest/postest/cuenta se listan pero no invalidan.

```json
{
    "courseId": "6a823a9e92d0e7299c8f62ea",
    "totalParticipantes": 4,
    "porGrupo": {
        "EXPERIMENTAL": 2,
        "CONTROL": 2
    },
    "sinGrupo": [],
    "sinPretest": [
        "P03"
    ],
    "sinPostest": [],
    "sinRubrica": [],
    "sinUsuarioSima": [
        "P04"
    ],
    "codigosDuplicados": [],
    "valoresFueraDeRango": [],
    "rubricaInconsistente": [],
    "valido": true
}
```

## POST `/courses/{courseId}/sync` (solo ADMIN)

Completa la colección `study_participants` del curso. Reglas:

1. Nunca sobrescribe un dato que ya esté en `study_participants`: solo llena lo que falte. Es idempotente.
2. Vincula la cuenta SIMA por `username`, luego por `user.codigo` y por último por nombre (primer nombre + primer apellido, coincidencia única; si hay cuentas duplicadas gana la inscrita en el curso).
3. Grupo: `user.grupoEstudio` de SIMA si existe; si no, el del lote. Si difieren se conserva el de SIMA y se avisa.
4. `notaPlataforma` sale de `grades.aulaInvertida.grade` de SIMA.
5. Pretest, postest y rúbrica salen del lote (formularios y rúbrica de Drive).
6. El lote completo se valida antes de escribir: un puntaje inválido devuelve `400` y no se guarda nada.

| Parámetro | Tipo | Obligatorio | Descripción |
|---|---|---|---|
| `dryRun` | query boolean | No (def. `true`) | `true` solo reporta lo que haría. `false` escribe |
| cuerpo | JSON | Sí | `{"fuente": "...", "participantes": [StudyParticipant...]}` |

Ejemplo de cuerpo (un participante):

```json
{
  "fuente": "Google Drive: Pre test, Postest, Rubricas",
  "participantes": [
    {
      "participantCode": "P01", "nombre": "Ana Maria Perez Gil", "codigo": "2200001",
      "studyGroup": "EXPERIMENTAL", "fechaIntervencion": "2026-08-24",
      "pretest":  {"puntaje": 8,  "maximo": 12, "fechaRespuesta": "2026-08-21T07:49:38"},
      "postest":  {"puntaje": 11, "maximo": 12, "fechaRespuesta": "2026-08-24T16:34:56"},
      "rubrica":  {"puntajeBruto": 64, "puntajeMaximoAplicable": 75, "nota": 4.3,
                   "bloques": {"faseInicial": 0.875, "farmacologica": 0.8235, "estabilizacion": 0.875, "intervencionAvanzada": 0.8333},
                   "hitosCumplidos": 10, "hitosTotales": 13}
    }
  ]
}
```

Respuesta (`dryRun=true`, lote de 4):

```json
{
    "courseId": "6a823a9e92d0e7299c8f62ea",
    "dryRun": true,
    "fuente": "Google Drive: Pre test, Postest, Rubricas",
    "recibidos": 4,
    "creados": 4,
    "completados": 0,
    "sinCambios": 0,
    "vinculadosUsuarioSima": 3,
    "grupoDesdeSima": 0,
    "notaPlataformaDesdeSima": 1,
    "acciones": [
        "P01 creado: nombre, codigo, fechaIntervencion, studentId, grupo<-Drive, pretest<-Drive, notaPlataforma<-SIMA, postest<-Drive, rubrica<-Drive",
        "P02 creado: nombre, codigo, fechaIntervencion, studentId, grupo<-Drive, pretest<-Drive, postest<-Drive, rubrica<-Drive",
        "P03 creado: nombre, codigo, fechaIntervencion, studentId, grupo<-Drive, postest<-Drive, rubrica<-Drive",
        "P04 creado: nombre, codigo, fechaIntervencion, grupo<-Drive, pretest<-Drive, postest<-Drive, rubrica<-Drive"
    ],
    "advertencias": [
        "P04: sin cuenta SIMA vinculada (codigo 2200004)"
    ]
}
```

## Modelo en MongoDB: colección `study_participants`

Un documento por participante y curso; índice único `{courseId: 1, participantCode: 1}` (`course_participant_idx`). Campos: `courseId`, `participantCode`, `studentId`, `nombre`, `codigo`, `studyGroup`, `fechaIntervencion`, `pretest`, `postest`, `rubrica`, `notaPlataforma`, `fuentes`, `sincronizadoEn`. No modifica `user`, `grades` ni `courses`.

## Pruebas

```bash
# flapdoodle (Mongo embebido) no corre en Ubuntu 24.04; usar un Mongo en Docker
docker run -d --name testmongo -p 27017:27017 mongo:7
MONGODB_URI=mongodb://localhost:27017 ./mvnw test
```

Pruebas nuevas: `LearningMetricsTest` (cálculos), `StudySyncServiceTest` (prioridad de fuentes, idempotencia, validación) y `StudyDashboardControllerTest` (integración con seguridad real por rol).
