package com.proyectogrado.plataforma.simulation.Service;

import com.proyectogrado.plataforma.simulation.Model.LearningGain;
import com.proyectogrado.plataforma.simulation.Model.SimulationResult;
import org.springframework.stereotype.Service;

import java.text.Normalizer;
import java.time.Instant;
import java.util.List;
import java.util.Map;

@Service
public class LearningGainService {

    // Umbrales de calibracion. Valores iniciales sujetos a validacion
    // con los docentes de medicina antes de la fase de evaluacion real.
    private static final double TIEMPO_ESPERADO_SEGUNDOS = 1200.0;
    private static final double DURACION_BIMANUAL_REQUERIDA_SEGUNDOS = 60.0;
    private static final double DWELL_MINIMO_SEGUNDOS = 5.0;

    // Frases clave del protocolo HPP esperadas en decisiones_medicas.
    // Lista parcial: debe completarse con las frases de los 16 momentos clinicos.
    private static final List<String> DECISIONES_ESPERADAS = List.of(
            "evaluar tono uterino",
            "iniciar masaje uterino",
            "ordenar primer uterotonico",
            "ordenar segundo uterotonico",
            "ordenar tercer uterotonico",
            "iniciar masaje bimanual",
            "solicitar ayuda"
    );

    // Areas de interes cuya atencion visual se considera critica (claves de gaze_dwell)
    private static final List<String> AREAS_CRITICAS = List.of("signos_vitales");

    // Ponderacion: los indicadores primarios de la matriz pesan mas que los secundarios
    private static final double PESO_EFICIENCIA = 0.25;
    private static final double PESO_PRECISION = 0.35;
    private static final double PESO_ATENCION = 0.20;
    private static final double PESO_MANIOBRA = 0.20;

    public LearningGain calculate(SimulationResult simulation) {
        LearningGain gain = new LearningGain();
        gain.setStudentId(simulation.getIdEstudiante());
        // courseId se asigna al integrar con Grade: nombre_curso es un nombre, no un id
        gain.setSimulationId(simulation.getId());

        double eficiencia = calcularEficienciaTemporal(simulation.getTiempoTotal());
        double precision = calcularPrecisionDecisiones(simulation.getDecisionesMedicas());
        double atencion = calcularAtencionVisual(simulation.getGazeDwell());
        double maniobra = calcularManiobraBimanual(simulation);

        gain.setEficienciaTemporal(eficiencia);
        gain.setPrecisionDecisiones(precision);
        gain.setAtencionVisual(atencion);
        gain.setManiobraBimanual(maniobra);

        gain.setGananciaTotal(
                eficiencia * PESO_EFICIENCIA
                        + precision * PESO_PRECISION
                        + atencion * PESO_ATENCION
                        + maniobra * PESO_MANIOBRA
        );
        gain.setFechaCalculo(Instant.now());
        return gain;
    }

    // Eficiencia = 1.0 si la sesion se completo dentro del tiempo esperado,
    // decrece proporcionalmente cuando lo excede
    private double calcularEficienciaTemporal(Double tiempoTotal) {
        if (tiempoTotal == null || tiempoTotal <= 0) {
            return 0.0;
        }
        return Math.min(1.0, TIEMPO_ESPERADO_SEGUNDOS / tiempoTotal);
    }

    // Fraccion de frases del protocolo encontradas entre los comandos de voz.
    // La comparacion normaliza acentos y mayusculas porque Wit.ai transcribe
    // con variaciones ("Ordenar tercer uterotónico" vs "ordenar tercer uterotonico")
    private double calcularPrecisionDecisiones(List<String> decisiones) {
        if (decisiones == null || decisiones.isEmpty()) {
            return 0.0;
        }
        List<String> normalizadas = decisiones.stream().map(this::normalizar).toList();
        long aciertos = DECISIONES_ESPERADAS.stream()
                .filter(esperada -> normalizadas.stream()
                        .anyMatch(decision -> decision.contains(normalizar(esperada))))
                .count();
        return (double) aciertos / DECISIONES_ESPERADAS.size();
    }

    // Promedio, sobre las areas criticas, de la fijacion alcanzada frente al minimo requerido
    private double calcularAtencionVisual(Map<String, Double> gazeDwell) {
        if (gazeDwell == null || gazeDwell.isEmpty()) {
            return 0.0;
        }
        return AREAS_CRITICAS.stream()
                .mapToDouble(area -> {
                    Double dwell = gazeDwell.get(area);
                    if (dwell == null || dwell <= 0) {
                        return 0.0;
                    }
                    return Math.min(1.0, dwell / DWELL_MINIMO_SEGUNDOS);
                })
                .average()
                .orElse(0.0);
    }

    // Contacto simultaneo de ambas manos (total_both) frente a la duracion clinica requerida
    private double calcularManiobraBimanual(SimulationResult simulation) {
        if (simulation.getHandContactSummary() == null
                || simulation.getHandContactSummary().getTotalBoth() == null) {
            return 0.0;
        }
        double totalBoth = simulation.getHandContactSummary().getTotalBoth();
        if (totalBoth <= 0) {
            return 0.0;
        }
        return Math.min(1.0, totalBoth / DURACION_BIMANUAL_REQUERIDA_SEGUNDOS);
    }

    private String normalizar(String texto) {
        return Normalizer.normalize(texto, Normalizer.Form.NFD)
                .replaceAll("\\p{M}", "")
                .toLowerCase()
                .trim();
    }
}
