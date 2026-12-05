package com.proyectogrado.plataforma.dashboard.Service;

import com.proyectogrado.plataforma.dashboard.Dto.StatsDTO;

import java.util.List;
import java.util.Objects;

// Calculos puros del dashboard (sin acceso a datos) para poder probarlos de forma aislada
public final class LearningMetrics {

    private LearningMetrics() {
    }

    // Ganancia normalizada de Hake (1998): fraccion de lo que el estudiante
    // podia mejorar que efectivamente mejoro. Indefinida si el pretest ya era maximo
    public static Double hakeGain(Integer pre, Integer post, Integer max) {
        if (pre == null || post == null || max == null || max <= pre) {
            return null;
        }
        return round((double) (post - pre) / (max - pre));
    }

    // Grupo: <g> = (media post - media pre) / (max - media pre)
    public static Double hakeGainOfMeans(Double meanPre, Double meanPost, double max) {
        if (meanPre == null || meanPost == null || max <= meanPre) {
            return null;
        }
        return round((meanPost - meanPre) / (max - meanPre));
    }

    public static String gainLevel(Double g) {
        if (g == null) {
            return null;
        }
        if (g <= 0) {
            return "sin ganancia";
        }
        if (g >= 0.7) {
            return "alta";
        }
        if (g >= 0.3) {
            return "media";
        }
        return "baja";
    }

    // Escala de valoracion academica 0-5 usada en la UIS
    public static String performanceLevel(Double nota) {
        if (nota == null) {
            return null;
        }
        if (nota >= 4.5) {
            return "superior";
        }
        if (nota >= 4.0) {
            return "alto";
        }
        if (nota >= 3.0) {
            return "basico";
        }
        return "bajo";
    }

    public static StatsDTO stats(List<Double> rawValues) {
        List<Double> values = rawValues.stream().filter(Objects::nonNull).sorted().toList();
        int n = values.size();
        if (n == 0) {
            return new StatsDTO(0, null, null, null, null, null);
        }
        double mean = values.stream().mapToDouble(Double::doubleValue).average().orElse(0);
        Double sd = n > 1 ? Math.sqrt(sampleVariance(values, mean)) : null;
        double median = n % 2 == 1
                ? values.get(n / 2)
                : (values.get(n / 2 - 1) + values.get(n / 2)) / 2.0;
        return new StatsDTO(n, round(mean), round(sd), round(median), values.get(0), values.get(n - 1));
    }

    // g de Hedges: d de Cohen con desviacion combinada y correccion por muestra pequena
    public static Double hedgesG(List<Double> experimental, List<Double> control) {
        List<Double> a = experimental.stream().filter(Objects::nonNull).toList();
        List<Double> b = control.stream().filter(Objects::nonNull).toList();
        int n1 = a.size();
        int n2 = b.size();
        if (n1 < 2 || n2 < 2) {
            return null;
        }
        double m1 = a.stream().mapToDouble(Double::doubleValue).average().orElse(0);
        double m2 = b.stream().mapToDouble(Double::doubleValue).average().orElse(0);
        double pooled = Math.sqrt(((n1 - 1) * sampleVariance(a, m1) + (n2 - 1) * sampleVariance(b, m2)) / (n1 + n2 - 2));
        if (pooled == 0) {
            return null;
        }
        double d = (m1 - m2) / pooled;
        double correction = 1 - 3.0 / (4.0 * (n1 + n2) - 9);
        return round(d * correction);
    }

    public static String effectMagnitude(Double g) {
        if (g == null) {
            return null;
        }
        double abs = Math.abs(g);
        if (abs < 0.2) {
            return "trivial";
        }
        if (abs < 0.5) {
            return "pequeno";
        }
        if (abs < 0.8) {
            return "mediano";
        }
        return "grande";
    }

    public static Double round(Double value) {
        if (value == null || value.isNaN() || value.isInfinite()) {
            return null;
        }
        return Math.round(value * 10000.0) / 10000.0;
    }

    private static double sampleVariance(List<Double> values, double mean) {
        return values.stream().mapToDouble(v -> (v - mean) * (v - mean)).sum() / (values.size() - 1);
    }
}
