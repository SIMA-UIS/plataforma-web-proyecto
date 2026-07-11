package com.proyectogrado.plataforma.controller;

import com.proyectogrado.plataforma.auth.Jwt.JwtService;
import com.proyectogrado.plataforma.grade.Model.ClassMoment;
import com.proyectogrado.plataforma.grade.Model.Grade;
import com.proyectogrado.plataforma.simulation.Controller.SimulationController;
import com.proyectogrado.plataforma.simulation.Model.LearningGain;
import com.proyectogrado.plataforma.simulation.Service.SimulationService;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.web.client.RestClientException;

import java.time.Instant;
import java.util.Optional;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

// Slice test del controlador con el servicio mockeado; los filtros de seguridad
// se desactivan porque la autenticacion JWT se valida en los tests de integracion
@WebMvcTest(SimulationController.class)
@AutoConfigureMockMvc(addFilters = false)
class SimulationControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private SimulationService simulationService;

    // El slice de WebMvcTest registra JwtAuthenticationFilter (bean Filter);
    // se mockean sus dependencias para no levantar el modulo de seguridad completo
    @MockBean
    private JwtService jwtService;

    @MockBean
    private UserDetailsService userDetailsService;

    private LearningGain buildLearningGain() {
        LearningGain gain = new LearningGain();
        gain.setStudentId("student1@gmail.com");
        gain.setSimulationId("sim-001");
        gain.setEficienciaTemporal(1.0);
        gain.setPrecisionDecisiones(0.8);
        gain.setAtencionVisual(1.0);
        gain.setManiobraBimanual(0.5);
        gain.setGananciaTotal(0.83);
        gain.setFechaCalculo(Instant.now());
        return gain;
    }

    @Test
    void getLearningGainReturnsScores() throws Exception {
        Mockito.when(simulationService.getLearningGainForStudent("student1@gmail.com"))
                .thenReturn(Optional.of(buildLearningGain()));

        mockMvc.perform(get("/api/simulation/student/student1@gmail.com/learning-gain"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.studentId").value("student1@gmail.com"))
                .andExpect(jsonPath("$.simulationId").value("sim-001"))
                .andExpect(jsonPath("$.gananciaTotal").value(0.83));
    }

    @Test
    void getLearningGainReturnsNotFoundWhenStudentHasNoSimulations() throws Exception {
        Mockito.when(simulationService.getLearningGainForStudent("unknown@gmail.com"))
                .thenReturn(Optional.empty());

        mockMvc.perform(get("/api/simulation/student/unknown@gmail.com/learning-gain"))
                .andExpect(status().isNotFound());
    }

    @Test
    void getLearningGainReturnsBadGatewayWhenCodeRedIsUnavailable() throws Exception {
        Mockito.when(simulationService.getLearningGainForStudent("student1@gmail.com"))
                .thenThrow(new RestClientException("Code Red API no disponible"));

        mockMvc.perform(get("/api/simulation/student/student1@gmail.com/learning-gain"))
                .andExpect(status().isBadGateway());
    }

    @Test
    void applyLearningGainReturnsUpdatedGrade() throws Exception {
        ClassMoment actividadExperiencial = new ClassMoment();
        actividadExperiencial.setGrade("4.2");

        Grade grade = new Grade();
        grade.setGradeId("grade-001");
        grade.setStudentId("student1@gmail.com");
        grade.setCourseId("course-001");
        grade.setActividadExperiencial(actividadExperiencial);

        Mockito.when(simulationService.applyLearningGainToGrade("student1@gmail.com", "course-001"))
                .thenReturn(Optional.of(grade));

        mockMvc.perform(post("/api/simulation/student/student1@gmail.com/course/course-001/apply-learning-gain"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.gradeId").value("grade-001"))
                .andExpect(jsonPath("$.actividadExperiencial.grade").value("4.2"));
    }

    @Test
    void applyLearningGainReturnsNotFoundWhenStudentHasNoSimulations() throws Exception {
        Mockito.when(simulationService.applyLearningGainToGrade("unknown@gmail.com", "course-001"))
                .thenReturn(Optional.empty());

        mockMvc.perform(post("/api/simulation/student/unknown@gmail.com/course/course-001/apply-learning-gain"))
                .andExpect(status().isNotFound());
    }
}
