package com.proyectogrado.plataforma.controller;

import com.proyectogrado.plataforma.EmbedMongoConfig;
import com.proyectogrado.plataforma.course.Model.Course;
import com.proyectogrado.plataforma.course.Repository.CourseRepository;
import com.proyectogrado.plataforma.dashboard.Model.RubricBlocks;
import com.proyectogrado.plataforma.dashboard.Model.RubricScore;
import com.proyectogrado.plataforma.dashboard.Model.StudyParticipant;
import com.proyectogrado.plataforma.dashboard.Model.TestScore;
import com.proyectogrado.plataforma.dashboard.Repository.StudyParticipantRepository;
import com.proyectogrado.plataforma.simulation.Model.StudyGroup;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;

import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

// Prueba de integracion completa: seguridad real (roles), controlador,
// servicio y MongoDB. Los usuarios se simulan con @WithMockUser
@SpringBootTest
@AutoConfigureMockMvc
@Import(EmbedMongoConfig.class)
class StudyDashboardControllerTest {

    private static final String COURSE_ID = "curso-dashboard-test";
    private static final String BASE = "/api/study-dashboard/courses/" + COURSE_ID;

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private CourseRepository courseRepository;

    @Autowired
    private StudyParticipantRepository repository;

    @BeforeEach
    void seed() {
        cleanup();
        Course course = new Course();
        course.setCourseId(COURSE_ID);
        course.setCourseName("Hemorragia postparto (prueba)");
        course.setProfessorIds(List.of("docente.hpp@sima.com"));
        course.setStudentIds(List.of("e1@sima.com", "e2@sima.com", "c1@sima.com", "c2@sima.com", "otro@sima.com"));
        courseRepository.save(course);

        // Experimental: g = 0.75 y 0.8333 ; Control: g = 0.25 y 0.5
        repository.saveAll(List.of(
                participant("P01", "e1@sima.com", StudyGroup.EXPERIMENTAL, 8, 11, 4.3, 64, 75, 10),
                participant("P02", "e2@sima.com", StudyGroup.EXPERIMENTAL, 6, 11, 4.5, 69, 77, 13),
                participant("P03", "c1@sima.com", StudyGroup.CONTROL, 8, 9, 3.9, 60, 77, 10),
                participant("P04", "c2@sima.com", StudyGroup.CONTROL, 10, 11, 4.0, 60, 75, 9),
                participant("P05", null, StudyGroup.CONTROL, null, 12, 4.2, 63, 75, 11)));
    }

    @AfterEach
    void cleanup() {
        repository.deleteAll(repository.findByCourseIdOrderByParticipantCodeAsc(COURSE_ID));
        courseRepository.deleteById(COURSE_ID);
    }

    private StudyParticipant participant(String code, String studentId, StudyGroup group, Integer pre, Integer post,
                                         double nota, double bruto, double max, int hitos) {
        StudyParticipant p = new StudyParticipant();
        p.setCourseId(COURSE_ID);
        p.setParticipantCode(code);
        p.setStudentId(studentId);
        p.setNombre("Participante " + code);
        p.setCodigo("22000" + code.substring(1));
        p.setStudyGroup(group);
        p.setFechaIntervencion("2026-08-24");
        if (pre != null) {
            p.setPretest(new TestScore(pre, 12, null, null, "codigo", null));
        }
        p.setPostest(new TestScore(post, 12, null, null, "codigo", null));
        p.setRubrica(new RubricScore(bruto, max, nota, new RubricBlocks(0.8, 0.8, 0.8, 0.8), hitos, 13));
        return p;
    }

    @Test
    void unauthenticatedRequestIsRejected() throws Exception {
        mockMvc.perform(get(BASE + "/summary")).andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser(username = "e1@sima.com", authorities = "STUDENT")
    void studentsCannotSeeTheDashboard() throws Exception {
        mockMvc.perform(get(BASE + "/students")).andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser(username = "otro.docente@sima.com", authorities = "TEACHER")
    void teacherOfAnotherCourseIsForbidden() throws Exception {
        mockMvc.perform(get(BASE + "/summary"))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.error").exists());
    }

    @Test
    @WithMockUser(username = "docente.hpp@sima.com", authorities = "TEACHER")
    void courseSummarySegmentsByGroup() throws Exception {
        mockMvc.perform(get(BASE + "/summary"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.courseName").value("Hemorragia postparto (prueba)"))
                .andExpect(jsonPath("$.inscritosEnCurso").value(5))
                .andExpect(jsonPath("$.participantesEstudio").value(5))
                .andExpect(jsonPath("$.participantesInscritosEnCurso").value(4))
                .andExpect(jsonPath("$.grupos.EXPERIMENTAL.participantes").value(2))
                .andExpect(jsonPath("$.grupos.EXPERIMENTAL.pareados").value(2))
                .andExpect(jsonPath("$.grupos.EXPERIMENTAL.gananciaNormalizada.media").value(0.7917))
                .andExpect(jsonPath("$.grupos.EXPERIMENTAL.gananciaNormalizadaDelGrupo").value(0.8))
                .andExpect(jsonPath("$.grupos.EXPERIMENTAL.distribucionNivelGanancia.alta").value(2))
                .andExpect(jsonPath("$.grupos.EXPERIMENTAL.rubricaNota.media").value(4.4))
                .andExpect(jsonPath("$.grupos.CONTROL.participantes").value(3))
                .andExpect(jsonPath("$.grupos.CONTROL.conPretest").value(2))
                .andExpect(jsonPath("$.grupos.CONTROL.pareados").value(2))
                .andExpect(jsonPath("$.grupos.CONTROL.gananciaNormalizada.media").value(0.375))
                .andExpect(jsonPath("$.grupos.CONTROL.postest.n").value(3))
                .andExpect(jsonPath("$.grupos.CONTROL.distribucionNivelGanancia.media").value(1))
                .andExpect(jsonPath("$.grupos.CONTROL.distribucionNivelGanancia.baja").value(1))
                .andExpect(jsonPath("$.comparaciones[?(@.metrica == 'ganancia_normalizada')].diferencia").value(0.4167))
                .andExpect(jsonPath("$.comparaciones[?(@.metrica == 'rubrica_nota')].nControl").value(3));
    }

    @Test
    @WithMockUser(username = "admin@sima.com", authorities = "ADMIN")
    void studentsListCanBeFilteredByGroup() throws Exception {
        mockMvc.perform(get(BASE + "/students").param("group", "EXPERIMENTAL"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(2)))
                .andExpect(jsonPath("$[0].participantCode").value("P01"))
                .andExpect(jsonPath("$[0].ganancia.normalizada").value(0.75))
                .andExpect(jsonPath("$[0].ganancia.nivel").value("alta"))
                .andExpect(jsonPath("$[0].rubrica.porcentaje").value(0.8533))
                .andExpect(jsonPath("$[0].rubrica.nivelDesempeno").value("alto"));
    }

    @Test
    @WithMockUser(username = "docente.hpp@sima.com", authorities = "TEACHER")
    void studentDetailWorksByCodeOrUsername() throws Exception {
        mockMvc.perform(get(BASE + "/students/P05"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.ganancia.calculable").value(false))
                .andExpect(jsonPath("$.ganancia.motivo").value("sin pretest"))
                .andExpect(jsonPath("$.completitud.usuarioSima").value(false));

        mockMvc.perform(get(BASE + "/students/c2@sima.com"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.participantCode").value("P04"))
                .andExpect(jsonPath("$.ganancia.bruta").value(1))
                .andExpect(jsonPath("$.ganancia.normalizada").value(0.5));

        mockMvc.perform(get(BASE + "/students/P99")).andExpect(status().isNotFound());
    }

    @Test
    @WithMockUser(username = "admin@sima.com", authorities = "ADMIN")
    void integrityReportListsMissingData() throws Exception {
        mockMvc.perform(get(BASE + "/integrity"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalParticipantes").value(5))
                .andExpect(jsonPath("$.porGrupo.EXPERIMENTAL").value(2))
                .andExpect(jsonPath("$.sinPretest[0]").value("P05"))
                .andExpect(jsonPath("$.sinUsuarioSima[0]").value("P05"))
                .andExpect(jsonPath("$.valido").value(true));
    }

    @Test
    @WithMockUser(username = "admin@sima.com", authorities = "ADMIN")
    void unknownCourseReturns404() throws Exception {
        mockMvc.perform(get("/api/study-dashboard/courses/no-existe/summary")).andExpect(status().isNotFound());
    }

    @Test
    @WithMockUser(username = "docente.hpp@sima.com", authorities = "TEACHER")
    void onlyAdminCanSync() throws Exception {
        mockMvc.perform(post(BASE + "/sync").contentType(MediaType.APPLICATION_JSON).content("{\"participantes\":[]}"))
                .andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser(username = "admin@sima.com", authorities = "ADMIN")
    void syncDefaultsToDryRunAndRejectsInvalidScores() throws Exception {
        String body = "{\"fuente\":\"test\",\"participantes\":[{\"participantCode\":\"P06\",\"nombre\":\"Nueva Persona\","
                + "\"studyGroup\":\"CONTROL\",\"postest\":{\"puntaje\":10,\"maximo\":12}}]}";
        mockMvc.perform(post(BASE + "/sync").contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.dryRun").value(true))
                .andExpect(jsonPath("$.creados").value(1));
        mockMvc.perform(get(BASE + "/students/P06")).andExpect(status().isNotFound());

        String invalid = body.replace("\"puntaje\":10", "\"puntaje\":15");
        mockMvc.perform(post(BASE + "/sync").param("dryRun", "false").contentType(MediaType.APPLICATION_JSON).content(invalid))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").exists());
    }
}
