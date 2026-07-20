"""Motor de Analisis Estadistico - Fase 4 / Hito 5 de la investigacion SIMA.

Consume el dataset tabular expuesto por el backend en
GET /api/analytics/export/dataset/{courseId} (exportado a CSV) y genera los
estadisticos formales del estudio cuasiexperimental para el libro de tesis:

    MODULO A: descriptiva (media, DE) y normalidad (Shapiro-Wilk)
    MODULO B: Ganancia Normalizada de Hake y significancia intra-grupo
              (t de Student pareada o Wilcoxon segun normalidad)
    MODULO C: comparacion inter-grupo EXPERIMENTAL vs CONTROL
              (t independiente o U de Mann-Whitney) + g de Hedges
    MODULO D: concordancia interevaluador algoritmo vs docente
              (Kappa de Cohen ponderado, correlacion de Pearson y RMSE)
    MODULO E: retencion longitudinal, postest diferido vs inmediato
              (t de Student pareada o Wilcoxon segun normalidad)

Uso:
    python analisis_estadistico_tesis.py                # dataset simulado (semilla fija)
    python analisis_estadistico_tesis.py dataset.csv    # dataset real exportado del backend

El CSV debe tener las columnas del DTO StudyDatasetRowDTO del backend:
studentId, studyGroup, pretestScore, immediatePosttestScore,
deferredPosttestScore, rubricScoreDocente, gananciaTotal, precisionDecisiones,
eficienciaTemporal, atencionVisual, maniobraBimanual
"""

from __future__ import annotations

import sys

import numpy as np
import pandas as pd
from scipy import stats
from sklearn.metrics import cohen_kappa_score, mean_squared_error

# Escala academica colombiana: nota maxima usada en la Ganancia de Hake
# y en el escalamiento de la telemetria (gananciaTotal esta en 0.0-1.0)
NOTA_MAXIMA: float = 5.0

# Umbral de significancia estadistica para todas las pruebas
ALFA: float = 0.05

# Cortes academicos para categorizar notas al calcular Kappa de Cohen
# (el Kappa requiere variables categoricas, no continuas)
CORTES_CATEGORIA: list[float] = [0.0, 3.0, 4.0, 5.0]
ETIQUETAS_CATEGORIA: list[str] = ["REPROBADO", "APROBADO", "SOBRESALIENTE"]

SEMILLA: int = 42
N_POR_GRUPO: int = 30


# ---------------------------------------------------------------------------
# Datos
# ---------------------------------------------------------------------------

def generar_dataset_simulado(n_por_grupo: int = N_POR_GRUPO, semilla: int = SEMILLA) -> pd.DataFrame:
    """Genera un dataset simulado con la estructura exacta de StudyDatasetRowDTO.

    El grupo EXPERIMENTAL se simula con mayor ganancia (efecto esperado de la
    experiencia XR) y con telemetria correlacionada con la nota del docente,
    para poder verificar que las formulas de los 4 modulos corren sin errores.
    """
    rng = np.random.default_rng(semilla)

    def _clip(valores: np.ndarray) -> np.ndarray:
        return np.clip(valores, 0.0, NOTA_MAXIMA)

    # Grupo EXPERIMENTAL: pretest ~2.6, mejora fuerte en el postest
    pre_exp = _clip(rng.normal(2.6, 0.5, n_por_grupo))
    post_exp = _clip(pre_exp + rng.normal(1.5, 0.4, n_por_grupo))
    post_dif_exp = _clip(post_exp - rng.normal(0.2, 0.15, n_por_grupo))

    # Telemetria: gananciaTotal 0-1 correlacionada con el desempeno del postest,
    # y nota del docente cercana a la telemetria escalada (concordancia alta)
    ganancia_total = np.clip(post_exp / NOTA_MAXIMA + rng.normal(0.0, 0.05, n_por_grupo), 0.0, 1.0)
    rubrica_docente = _clip(ganancia_total * NOTA_MAXIMA + rng.normal(0.0, 0.25, n_por_grupo))

    experimental = pd.DataFrame({
        "studentId": [f"exp-{i:02d}@uis.edu.co" for i in range(n_por_grupo)],
        "studyGroup": "EXPERIMENTAL",
        "pretestScore": pre_exp,
        "immediatePosttestScore": post_exp,
        "deferredPosttestScore": post_dif_exp,
        "rubricScoreDocente": rubrica_docente,
        "gananciaTotal": ganancia_total,
        "precisionDecisiones": np.clip(ganancia_total + rng.normal(0.0, 0.08, n_por_grupo), 0.0, 1.0),
        "eficienciaTemporal": rng.uniform(0.5, 1.0, n_por_grupo),
        "atencionVisual": rng.uniform(0.4, 1.0, n_por_grupo),
        "maniobraBimanual": rng.uniform(0.3, 1.0, n_por_grupo),
    })

    # Grupo CONTROL: pretest equivalente, mejora moderada (ensenanza tradicional),
    # telemetria en NaN porque no usa el visor (asi viaja el null del backend)
    pre_ctrl = _clip(rng.normal(2.6, 0.5, n_por_grupo))
    post_ctrl = _clip(pre_ctrl + rng.normal(0.9, 0.4, n_por_grupo))
    post_dif_ctrl = _clip(post_ctrl - rng.normal(0.3, 0.15, n_por_grupo))

    control = pd.DataFrame({
        "studentId": [f"ctrl-{i:02d}@uis.edu.co" for i in range(n_por_grupo)],
        "studyGroup": "CONTROL",
        "pretestScore": pre_ctrl,
        "immediatePosttestScore": post_ctrl,
        "deferredPosttestScore": post_dif_ctrl,
        "rubricScoreDocente": _clip(post_ctrl + rng.normal(0.0, 0.3, n_por_grupo)),
        "gananciaTotal": np.nan,
        "precisionDecisiones": np.nan,
        "eficienciaTemporal": np.nan,
        "atencionVisual": np.nan,
        "maniobraBimanual": np.nan,
    })

    return pd.concat([experimental, control], ignore_index=True)


def cargar_dataset(ruta_csv: str) -> pd.DataFrame:
    """Carga el CSV exportado del endpoint /api/analytics/export/dataset."""
    dataset = pd.read_csv(ruta_csv)
    columnas_requeridas = {"studyGroup", "pretestScore", "immediatePosttestScore"}
    faltantes = columnas_requeridas - set(dataset.columns)
    if faltantes:
        raise ValueError(f"El CSV no tiene las columnas requeridas: {sorted(faltantes)}")
    return dataset


# ---------------------------------------------------------------------------
# Utilidades estadisticas
# ---------------------------------------------------------------------------

def ganancia_hake(pretest: pd.Series, posttest: pd.Series) -> pd.Series:
    """Ganancia Normalizada de Hake: g = (post - pre) / (NOTA_MAXIMA - pre).

    Los estudiantes con pretest perfecto (denominador 0) quedan excluidos (NaN):
    no tienen margen de mejora medible.
    """
    denominador = NOTA_MAXIMA - pretest
    return (posttest - pretest) / denominador.replace(0.0, np.nan)


def hedges_g(muestra_a: pd.Series, muestra_b: pd.Series) -> float:
    """Tamano del efecto g de Hedges: d de Cohen con correccion de muestra pequena.

    Parte de la d de Cohen (medias sobre desviacion estandar combinada) y aplica
    el factor de correccion J = 1 - 3 / (4*(n_a + n_b) - 9), recomendado para
    muestras chicas (n < 50); con n grande J -> 1 y g converge a d. Con n=30 por
    subgrupo el sesgo positivo de d es apreciable, de ahi el ajuste.
    """
    n_a, n_b = len(muestra_a), len(muestra_b)
    var_a, var_b = muestra_a.var(ddof=1), muestra_b.var(ddof=1)
    sd_pooled = np.sqrt(((n_a - 1) * var_a + (n_b - 1) * var_b) / (n_a + n_b - 2))
    if sd_pooled == 0:
        return float("nan")
    d = (muestra_a.mean() - muestra_b.mean()) / sd_pooled
    factor_correccion = 1.0 - (3.0 / (4.0 * (n_a + n_b) - 9.0))
    return float(d * factor_correccion)


def interpretar_tamano_efecto(valor: float) -> str:
    """Umbrales de Cohen (compartidos por d y g): 0.2/0.5/0.8."""
    magnitud = abs(valor)
    if magnitud < 0.2:
        return "insignificante"
    if magnitud < 0.5:
        return "pequeno"
    if magnitud < 0.8:
        return "mediano"
    return "grande"


def interpretar_kappa(kappa: float) -> str:
    """Interpretacion de Landis y Koch (1977)."""
    if kappa < 0.0:
        return "pobre"
    if kappa <= 0.20:
        return "leve"
    if kappa <= 0.40:
        return "aceptable"
    if kappa <= 0.60:
        return "moderada"
    if kappa <= 0.80:
        return "considerable"
    return "casi perfecta"


def categorizar_notas(notas: pd.Series) -> pd.Series:
    """Convierte notas continuas 0-5 en categorias academicas para el Kappa."""
    return pd.cut(notas, bins=CORTES_CATEGORIA, labels=ETIQUETAS_CATEGORIA, include_lowest=True)


def _linea(caracter: str = "-", ancho: int = 74) -> str:
    return caracter * ancho


# ---------------------------------------------------------------------------
# MODULO A: descriptiva y normalidad
# ---------------------------------------------------------------------------

def modulo_a_descriptiva_normalidad(dataset: pd.DataFrame) -> dict[str, bool]:
    """Imprime medias/DE por grupo y evalua normalidad con Shapiro-Wilk.

    Devuelve, por cada grupo, si la distribucion de la ganancia de Hake es
    normal (insumo para elegir prueba parametrica o no parametrica en B y C).
    """
    print(_linea("="))
    print("MODULO A | ESTADISTICA DESCRIPTIVA Y PRUEBA DE NORMALIDAD")
    print(_linea("="))

    normalidad_hake: dict[str, bool] = {}
    for grupo in ("EXPERIMENTAL", "CONTROL"):
        filas = dataset[dataset["studyGroup"] == grupo]
        pre, post = filas["pretestScore"], filas["immediatePosttestScore"]
        hake = ganancia_hake(pre, post).dropna()

        print(f"\nGrupo {grupo} (n={len(filas)})")
        print(f"  Pretest          : media={pre.mean():.3f}  DE={pre.std(ddof=1):.3f}")
        print(f"  Postest inmediato: media={post.mean():.3f}  DE={post.std(ddof=1):.3f}")

        for nombre, serie in (("pretest", pre), ("postest", post), ("ganancia Hake", hake)):
            estadistico, p_valor = stats.shapiro(serie)
            veredicto = "normal" if p_valor > ALFA else "NO normal"
            print(f"  Shapiro-Wilk {nombre:<14}: W={estadistico:.4f}  p={p_valor:.4f}  -> {veredicto}")

        _, p_hake = stats.shapiro(hake)
        normalidad_hake[grupo] = p_hake > ALFA

    return normalidad_hake


# ---------------------------------------------------------------------------
# MODULO B: ganancia intra-grupo
# ---------------------------------------------------------------------------

def modulo_b_ganancia_intra_grupo(dataset: pd.DataFrame) -> pd.DataFrame:
    """Calcula la ganancia de Hake y valida la significancia del aprendizaje.

    Por cada grupo aplica t pareada si pre y post son normales; si no, Wilcoxon.
    Devuelve el dataset con la columna gananciaHake agregada.
    """
    print("\n" + _linea("="))
    print("MODULO B | GANANCIA DE APRENDIZAJE INTRA-GRUPO (HAKE)")
    print(_linea("="))

    dataset = dataset.copy()
    dataset["gananciaHake"] = ganancia_hake(
        dataset["pretestScore"], dataset["immediatePosttestScore"])

    for grupo in ("EXPERIMENTAL", "CONTROL"):
        filas = dataset[dataset["studyGroup"] == grupo]
        pre, post = filas["pretestScore"], filas["immediatePosttestScore"]
        hake = filas["gananciaHake"].dropna()

        _, p_pre = stats.shapiro(pre)
        _, p_post = stats.shapiro(post)
        parametrica = p_pre > ALFA and p_post > ALFA

        if parametrica:
            prueba = "t de Student pareada"
            estadistico, p_valor = stats.ttest_rel(post, pre)
        else:
            prueba = "Wilcoxon (rangos con signo)"
            estadistico, p_valor = stats.wilcoxon(post, pre)

        significativo = "SI es significativo" if p_valor < ALFA else "NO es significativo"
        print(f"\nGrupo {grupo}")
        print(f"  Ganancia de Hake : media={hake.mean():.3f}  DE={hake.std(ddof=1):.3f}")
        print(f"  Prueba aplicada  : {prueba} (pre vs post)")
        print(f"  Resultado        : estadistico={estadistico:.4f}  p={p_valor:.6f}")
        print(f"  Conclusion       : el aprendizaje {significativo} (alfa={ALFA})")

    return dataset


# ---------------------------------------------------------------------------
# MODULO C: comparacion inter-grupo
# ---------------------------------------------------------------------------

def modulo_c_comparacion_inter_grupo(dataset: pd.DataFrame, normalidad_hake: dict[str, bool]) -> None:
    """Compara la ganancia de Hake EXPERIMENTAL vs CONTROL y el tamano del efecto."""
    print("\n" + _linea("="))
    print("MODULO C | COMPARACION INTER-GRUPO: CODE RED (XR) VS TRADICIONAL")
    print(_linea("="))

    hake_exp = dataset.loc[dataset["studyGroup"] == "EXPERIMENTAL", "gananciaHake"].dropna()
    hake_ctrl = dataset.loc[dataset["studyGroup"] == "CONTROL", "gananciaHake"].dropna()

    if normalidad_hake.get("EXPERIMENTAL") and normalidad_hake.get("CONTROL"):
        prueba = "t de Student independiente (Welch)"
        estadistico, p_valor = stats.ttest_ind(hake_exp, hake_ctrl, equal_var=False)
    else:
        prueba = "U de Mann-Whitney"
        estadistico, p_valor = stats.mannwhitneyu(hake_exp, hake_ctrl, alternative="two-sided")

    g = hedges_g(hake_exp, hake_ctrl)
    diferencia = "SI hay diferencia significativa" if p_valor < ALFA else "NO hay diferencia significativa"

    print(f"\n  Hake EXPERIMENTAL: media={hake_exp.mean():.3f}  (n={len(hake_exp)})")
    print(f"  Hake CONTROL     : media={hake_ctrl.mean():.3f}  (n={len(hake_ctrl)})")
    print(f"  Prueba aplicada  : {prueba}")
    print(f"  Resultado        : estadistico={estadistico:.4f}  p={p_valor:.6f}")
    print(f"  Tamano del efecto: g de Hedges={g:.3f} ({interpretar_tamano_efecto(g)})")
    print(f"  Conclusion       : {diferencia} entre XR y tradicional (alfa={ALFA})")


# ---------------------------------------------------------------------------
# MODULO D: concordancia interevaluador
# ---------------------------------------------------------------------------

def modulo_d_concordancia_interevaluador(dataset: pd.DataFrame) -> None:
    """Concordancia entre la telemetria del algoritmo y la rubrica del docente.

    Compara gananciaTotal escalada a 0-5 contra rubricScoreDocente en el grupo
    EXPERIMENTAL: Kappa de Cohen ponderado (sobre categorias academicas),
    correlacion de Pearson y RMSE sobre las notas continuas.
    """
    print("\n" + _linea("="))
    print("MODULO D | CONCORDANCIA INTEREVALUADOR: ALGORITMO VS DOCENTE")
    print(_linea("="))

    experimental = dataset[dataset["studyGroup"] == "EXPERIMENTAL"]
    validos = experimental.dropna(subset=["gananciaTotal", "rubricScoreDocente"])
    if validos.empty:
        print("\n  Sin datos suficientes (se requieren gananciaTotal y rubricScoreDocente).")
        return

    nota_algoritmo = validos["gananciaTotal"] * NOTA_MAXIMA
    nota_docente = validos["rubricScoreDocente"]

    kappa = cohen_kappa_score(
        categorizar_notas(nota_algoritmo),
        categorizar_notas(nota_docente),
        labels=ETIQUETAS_CATEGORIA,
        weights="quadratic",
    )
    pearson_r, pearson_p = stats.pearsonr(nota_algoritmo, nota_docente)
    rmse = float(np.sqrt(mean_squared_error(nota_docente, nota_algoritmo)))

    print(f"\n  Pares evaluados  : n={len(validos)}")
    print(f"  Nota algoritmo   : media={nota_algoritmo.mean():.3f}  DE={nota_algoritmo.std(ddof=1):.3f}")
    print(f"  Nota docente     : media={nota_docente.mean():.3f}  DE={nota_docente.std(ddof=1):.3f}")
    print(f"  Kappa de Cohen   : k={kappa:.3f} ponderado cuadratico "
          f"-> concordancia {interpretar_kappa(kappa)}")
    print(f"  Pearson          : r={pearson_r:.3f}  p={pearson_p:.6f}")
    print(f"  RMSE             : {rmse:.3f} puntos (escala 0-{NOTA_MAXIMA:.0f})")


# ---------------------------------------------------------------------------
# MODULO E: retencion longitudinal
# ---------------------------------------------------------------------------

def modulo_e_retencion_longitudinal(dataset: pd.DataFrame) -> None:
    """Evalua la degradacion del aprendizaje entre el postest inmediato y el diferido.

    La metodologia de la Fase 4 es longitudinal (16 semanas): el postest diferido
    (deferredPosttestScore) se aplica semanas despues del inmediato
    (immediatePosttestScore).

    E.1 (intra-grupo): por cada grupo se contrasta diferido vs inmediato con una
    prueba pareada (t pareada si ambos son normales, Wilcoxon si no). Una caida
    significativa indica olvido; retencion es que NO baje significativamente.

    E.2 (inter-grupo): contrasta la delta individual (diferido - inmediato) entre
    EXPERIMENTAL y CONTROL para determinar si la menor degradacion del entorno XR
    es estadisticamente significativa, no solo numerica.
    """
    print("\n" + _linea("="))
    print("MODULO E | ANALISIS DE RETENCION LONGITUDINAL (POSTEST DIFERIDO)")
    print(_linea("="))
    print("\n--- E.1 | Degradacion intra-grupo (diferido vs inmediato) ---")

    deltas_por_grupo: dict[str, pd.Series] = {}
    for grupo in ("EXPERIMENTAL", "CONTROL"):
        filas = dataset[dataset["studyGroup"] == grupo]
        pares = filas.dropna(subset=["immediatePosttestScore", "deferredPosttestScore"])
        inmediato = pares["immediatePosttestScore"]
        diferido = pares["deferredPosttestScore"]

        if len(pares) < 3:
            print(f"\nGrupo {grupo}: datos insuficientes para la prueba pareada.")
            continue

        _, p_inm = stats.shapiro(inmediato)
        _, p_dif = stats.shapiro(diferido)
        diferencias = diferido - inmediato
        deltas_por_grupo[grupo] = diferencias
        parametrica = p_inm > ALFA and p_dif > ALFA

        if parametrica:
            prueba = "t de Student pareada"
            estadistico, p_valor = stats.ttest_rel(diferido, inmediato)
        else:
            prueba = "Wilcoxon (rangos con signo)"
            estadistico, p_valor = stats.wilcoxon(diferido, inmediato)

        delta_media = diferencias.mean()
        if p_valor < ALFA:
            veredicto = ("degradacion significativa (olvido)" if delta_media < 0
                         else "mejora significativa")
        else:
            veredicto = "retencion estable (sin cambio significativo)"

        print(f"\nGrupo {grupo} (n={len(pares)})")
        print(f"  Postest inmediato: media={inmediato.mean():.3f}  DE={inmediato.std(ddof=1):.3f}")
        print(f"  Postest diferido : media={diferido.mean():.3f}  DE={diferido.std(ddof=1):.3f}")
        print(f"  Delta media      : {delta_media:+.3f} puntos (diferido - inmediato)")
        print(f"  Prueba aplicada  : {prueba} (diferido vs inmediato)")
        print(f"  Resultado        : estadistico={estadistico:.4f}  p={p_valor:.6f}")
        print(f"  Conclusion       : {veredicto} (alfa={ALFA})")

    _submodulo_e2_contraste_deltas(deltas_por_grupo)


def _submodulo_e2_contraste_deltas(deltas_por_grupo: dict[str, pd.Series]) -> None:
    """E.2: contraste inter-grupo de las deltas de retencion (XR vs tradicional)."""
    print("\n--- E.2 | Contraste inter-grupo de la tasa de degradacion ---")

    delta_exp = deltas_por_grupo.get("EXPERIMENTAL")
    delta_ctrl = deltas_por_grupo.get("CONTROL")
    if delta_exp is None or delta_ctrl is None or len(delta_exp) < 3 or len(delta_ctrl) < 3:
        print("\n  Datos insuficientes en algun grupo para el contraste inter-grupo.")
        return

    _, p_norm_exp = stats.shapiro(delta_exp)
    _, p_norm_ctrl = stats.shapiro(delta_ctrl)
    parametrica = p_norm_exp > ALFA and p_norm_ctrl > ALFA

    if parametrica:
        prueba = "t de Student independiente (Welch)"
        estadistico, p_valor = stats.ttest_ind(delta_exp, delta_ctrl, equal_var=False)
    else:
        prueba = "U de Mann-Whitney"
        estadistico, p_valor = stats.mannwhitneyu(delta_exp, delta_ctrl, alternative="two-sided")

    g = hedges_g(delta_exp, delta_ctrl)
    # Delta menos negativa = menor perdida = mejor retencion
    xr_retiene_mas = delta_exp.mean() > delta_ctrl.mean()

    if p_valor < ALFA:
        if xr_retiene_mas:
            conclusion = ("la menor degradacion del entorno XR ES estadisticamente "
                          "significativa a favor de Code Red")
        else:
            conclusion = ("la diferencia ES significativa, pero a favor del grupo CONTROL "
                          "(el entorno XR degrada mas)")
    else:
        conclusion = ("NO hay diferencia significativa en la tasa de degradacion "
                      "entre XR y tradicional")

    print(f"\n  Shapiro deltas EXPERIMENTAL: p={p_norm_exp:.4f}  "
          f"({'normal' if p_norm_exp > ALFA else 'NO normal'})")
    print(f"  Shapiro deltas CONTROL     : p={p_norm_ctrl:.4f}  "
          f"({'normal' if p_norm_ctrl > ALFA else 'NO normal'})")
    print(f"  Delta media EXPERIMENTAL   : {delta_exp.mean():+.3f}  (n={len(delta_exp)})")
    print(f"  Delta media CONTROL        : {delta_ctrl.mean():+.3f}  (n={len(delta_ctrl)})")
    print(f"  Prueba aplicada            : {prueba} (deltas de retencion)")
    print(f"  Resultado                  : estadistico={estadistico:.4f}  p={p_valor:.6f}")
    print(f"  Tamano del efecto          : g de Hedges={g:.3f} ({interpretar_tamano_efecto(g)})")
    print(f"  Conclusion                 : {conclusion} (alfa={ALFA})")


# ---------------------------------------------------------------------------
# Programa principal
# ---------------------------------------------------------------------------

def main() -> None:
    if len(sys.argv) > 1:
        origen = f"CSV real: {sys.argv[1]}"
        dataset = cargar_dataset(sys.argv[1])
    else:
        origen = f"dataset SIMULADO ({N_POR_GRUPO} EXPERIMENTAL + {N_POR_GRUPO} CONTROL, semilla={SEMILLA})"
        dataset = generar_dataset_simulado()

    print(_linea("#"))
    print("REPORTE ESTADISTICO - ESTUDIO CUASIEXPERIMENTAL SIMA / CODE RED")
    print(f"Fuente de datos: {origen}")
    print(_linea("#"))

    normalidad_hake = modulo_a_descriptiva_normalidad(dataset)
    dataset = modulo_b_ganancia_intra_grupo(dataset)
    modulo_c_comparacion_inter_grupo(dataset, normalidad_hake)
    modulo_d_concordancia_interevaluador(dataset)
    modulo_e_retencion_longitudinal(dataset)

    print("\n" + _linea("#"))
    print("FIN DEL REPORTE")
    print(_linea("#"))


if __name__ == "__main__":
    main()
