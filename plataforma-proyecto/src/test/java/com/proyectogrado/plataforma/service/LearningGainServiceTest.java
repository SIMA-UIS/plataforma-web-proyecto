package com.proyectogrado.plataforma.service;

import com.proyectogrado.plataforma.simulation.Model.HandContactSummary;
import com.proyectogrado.plataforma.simulation.Model.LearningGain;
import com.proyectogrado.plataforma.simulation.Model.SimulationResult;
import com.proyectogrado.plataforma.simulation.Service.LearningGainService;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

// Prueba unitaria pura: LearningGainService no depende de repositorios,
// por lo que no requiere levantar el contexto de Spring ni MongoDB embebido
class LearningGainServiceTest {

    private final LearningGainService service = new LearningGainService();

    private SimulationResult buildSimulation() {
        HandContactSummary contact = new HandContactSummary();
        contact.setTotalLeft(80.0);
        contact.setTotalRight(75.0);
        contact.setTotalAny(120.0);
        contact.setTotalBoth(60.0);

        SimulationResult simulation = new SimulationResult();
        simulation.setId("sim-001");
        simulation.setIdEstudiante("student1@gmail.com");
        simulation.setIdSesion("sesion-001");
        simulation.setNombreCurso("HPP");
        simulation.setTiempoTotal(1200.0);
        simulation.setMomentos(List.of(30.0, 45.0, 60.0));
        simulation.setDecisionesMedicas(List.of(
                "Evaluar tono uterino",
                "Iniciar masaje uterino",
                "Ordenar primer uterotónico",
                "Ordenar segundo uterotónico",
                "Ordenar tercer uterotónico",
                "Iniciar masaje bimanual",
                "Solicitar ayuda"
        ));
        simulation.setGazeDwell(Map.of("signos_vitales", 6.05));
        simulation.setHandContactSummary(contact);
        return simulation;
    }

    @Test
    void calculateWithFullPerformanceReturnsMaxScores() {
        LearningGain gain = service.calculate(buildSimulation());

        Assertions.assertEquals("student1@gmail.com", gain.getStudentId());
        Assertions.assertEquals("sim-001", gain.getSimulationId());
        Assertions.assertEquals(1.0, gain.getEficienciaTemporal());
        Assertions.assertEquals(1.0, gain.getPrecisionDecisiones());
        Assertions.assertEquals(1.0, gain.getAtencionVisual());
        Assertions.assertEquals(1.0, gain.getManiobraBimanual());
        Assertions.assertEquals(1.0, gain.getGananciaTotal(), 0.0001);
        Assertions.assertNotNull(gain.getFechaCalculo());
    }

    @Test
    void calculatePenalizesExceededTime() {
        SimulationResult simulation = buildSimulation();
        simulation.setTiempoTotal(2400.0);

        LearningGain gain = service.calculate(simulation);

        Assertions.assertEquals(0.5, gain.getEficienciaTemporal(), 0.0001);
    }

    @Test
    void calculateMatchesDecisionsIgnoringAccentsAndCase() {
        SimulationResult simulation = buildSimulation();
        simulation.setDecisionesMedicas(List.of("ORDENAR TERCER UTEROTONICO"));

        LearningGain gain = service.calculate(simulation);

        // 1 de las 7 frases esperadas del protocolo
        Assertions.assertEquals(1.0 / 7.0, gain.getPrecisionDecisiones(), 0.0001);
    }

    @Test
    void calculatePenalizesInsufficientBimanualContact() {
        SimulationResult simulation = buildSimulation();
        simulation.getHandContactSummary().setTotalBoth(30.0);

        LearningGain gain = service.calculate(simulation);

        Assertions.assertEquals(0.5, gain.getManiobraBimanual(), 0.0001);
    }

    @Test
    void calculateWithEmptyTelemetryReturnsZeroScores() {
        SimulationResult simulation = new SimulationResult();
        simulation.setIdEstudiante("student2@gmail.com");

        LearningGain gain = service.calculate(simulation);

        Assertions.assertEquals(0.0, gain.getEficienciaTemporal());
        Assertions.assertEquals(0.0, gain.getPrecisionDecisiones());
        Assertions.assertEquals(0.0, gain.getAtencionVisual());
        Assertions.assertEquals(0.0, gain.getManiobraBimanual());
        Assertions.assertEquals(0.0, gain.getGananciaTotal());
    }
}
