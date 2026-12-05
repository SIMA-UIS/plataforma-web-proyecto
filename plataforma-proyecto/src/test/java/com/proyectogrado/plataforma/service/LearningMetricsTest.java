package com.proyectogrado.plataforma.service;

import com.proyectogrado.plataforma.dashboard.Dto.StatsDTO;
import com.proyectogrado.plataforma.dashboard.Service.LearningMetrics;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

import java.util.Arrays;
import java.util.List;

class LearningMetricsTest {

    @Test
    void hakeGainMatchesHandCalculatedValues() {
        // Casos verificados contra el analisis previo de la tesis
        Assertions.assertEquals(0.75, LearningMetrics.hakeGain(8, 11, 12));
        Assertions.assertEquals(1.0, LearningMetrics.hakeGain(11, 12, 12));
        Assertions.assertEquals(0.8333, LearningMetrics.hakeGain(6, 11, 12));
        Assertions.assertEquals(-0.5, LearningMetrics.hakeGain(10, 9, 12));
    }

    @Test
    void hakeGainIsUndefinedAtCeilingOrMissingData() {
        Assertions.assertNull(LearningMetrics.hakeGain(12, 12, 12));
        Assertions.assertNull(LearningMetrics.hakeGain(null, 10, 12));
        Assertions.assertNull(LearningMetrics.hakeGain(8, null, 12));
    }

    @Test
    void gainLevelsFollowHakeThresholds() {
        Assertions.assertEquals("alta", LearningMetrics.gainLevel(0.7));
        Assertions.assertEquals("media", LearningMetrics.gainLevel(0.3));
        Assertions.assertEquals("baja", LearningMetrics.gainLevel(0.25));
        Assertions.assertEquals("sin ganancia", LearningMetrics.gainLevel(0.0));
        Assertions.assertEquals("sin ganancia", LearningMetrics.gainLevel(-0.5));
        Assertions.assertNull(LearningMetrics.gainLevel(null));
    }

    @Test
    void performanceLevelsUseAcademicScale() {
        Assertions.assertEquals("superior", LearningMetrics.performanceLevel(4.5));
        Assertions.assertEquals("alto", LearningMetrics.performanceLevel(4.0));
        Assertions.assertEquals("basico", LearningMetrics.performanceLevel(3.2));
        Assertions.assertEquals("bajo", LearningMetrics.performanceLevel(2.9));
    }

    @Test
    void statsComputesSampleDescriptives() {
        StatsDTO stats = LearningMetrics.stats(Arrays.asList(2.0, 4.0, 4.0, 4.0, 5.0, 5.0, 7.0, 9.0, null));
        Assertions.assertEquals(8, stats.getN());
        Assertions.assertEquals(5.0, stats.getMedia());
        Assertions.assertEquals(4.5, stats.getMediana());
        Assertions.assertEquals(2.1381, stats.getDesviacionEstandar());
        Assertions.assertEquals(2.0, stats.getMinimo());
        Assertions.assertEquals(9.0, stats.getMaximo());
    }

    @Test
    void statsOfEmptyListHasNoValues() {
        StatsDTO stats = LearningMetrics.stats(List.of());
        Assertions.assertEquals(0, stats.getN());
        Assertions.assertNull(stats.getMedia());
        Assertions.assertNull(stats.getDesviacionEstandar());
    }

    @Test
    void hedgesGAppliesSmallSampleCorrection() {
        // m1=5, m2=3, sd combinada=sqrt(2.5) -> d=1.2649, J=1-3/(4*10-9)=0.9032
        List<Double> exp = List.of(3.0, 4.0, 5.0, 6.0, 7.0);
        List<Double> ctrl = List.of(1.0, 2.0, 3.0, 4.0, 5.0);
        Assertions.assertEquals(1.1425, LearningMetrics.hedgesG(exp, ctrl));
        Assertions.assertEquals("grande", LearningMetrics.effectMagnitude(1.1425));
        Assertions.assertNull(LearningMetrics.hedgesG(List.of(1.0), ctrl));
    }
}
