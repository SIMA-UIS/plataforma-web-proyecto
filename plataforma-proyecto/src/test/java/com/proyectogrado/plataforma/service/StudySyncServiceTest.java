package com.proyectogrado.plataforma.service;

import com.proyectogrado.plataforma.EmbedMongoConfig;
import com.proyectogrado.plataforma.course.Model.Course;
import com.proyectogrado.plataforma.dashboard.Dto.SyncReportDTO;
import com.proyectogrado.plataforma.dashboard.Dto.SyncRequest;
import com.proyectogrado.plataforma.dashboard.Model.RubricBlocks;
import com.proyectogrado.plataforma.dashboard.Model.RubricScore;
import com.proyectogrado.plataforma.dashboard.Model.StudyParticipant;
import com.proyectogrado.plataforma.dashboard.Model.TestScore;
import com.proyectogrado.plataforma.dashboard.Repository.StudyParticipantRepository;
import com.proyectogrado.plataforma.dashboard.Service.StudySyncService;
import com.proyectogrado.plataforma.simulation.Model.StudyGroup;
import org.bson.Document;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;

import java.util.List;

@SpringBootTest
@Import(EmbedMongoConfig.class)
class StudySyncServiceTest {

    private static final String COURSE = "curso-sync-test";

    @Autowired
    private StudySyncService syncService;

    @Autowired
    private StudyParticipantRepository repository;

    @Autowired
    private MongoTemplate mongoTemplate;

    @BeforeEach
    void seedSima() {
        cleanup();
        // Cuenta marcada en SIMA como CONTROL aunque Drive diga EXPERIMENTAL
        mongoTemplate.insert(new Document("username", "ana.sync@sima.com").append("firstname", "Ana")
                .append("lastname", "Sync").append("codigo", "9000001").append("role", "STUDENT")
                .append("grupoEstudio", "CONTROL"), "user");
        // Cuenta sin campo codigo: se vincula por nombre
        mongoTemplate.insert(new Document("username", "beto.prueba@sima.com").append("firstname", "Beto Luis")
                .append("lastname", "Prueba Gomez").append("role", "STUDENT"), "user");
        // Cuenta duplicada sin dominio (caso real): no debe impedir la vinculacion
        mongoTemplate.insert(new Document("username", "beto.prueba").append("firstname", "beto")
                .append("lastname", "prueba").append("role", "STUDENT"), "user");
        // Evaluacion de aula invertida respondida dentro de SIMA
        mongoTemplate.insert(new Document("studentId", "ana.sync@sima.com").append("courseId", COURSE)
                .append("aulaInvertida", new Document("grade", "2.5")), "grades");
    }

    @AfterEach
    void cleanup() {
        mongoTemplate.remove(Query.query(Criteria.where("courseId").is(COURSE)), StudyParticipant.class);
        mongoTemplate.remove(Query.query(Criteria.where("username").in("ana.sync@sima.com", "beto.prueba@sima.com", "beto.prueba")), "user");
        mongoTemplate.remove(Query.query(Criteria.where("courseId").is(COURSE)), "grades");
    }

    private Course course() {
        Course course = new Course();
        course.setCourseId(COURSE);
        course.setStudentIds(List.of("ana.sync@sima.com", "beto.prueba@sima.com"));
        return course;
    }

    private StudyParticipant participant(String code, String name, String codigo, StudyGroup group, Integer pre, Integer post) {
        StudyParticipant p = new StudyParticipant();
        p.setParticipantCode(code);
        p.setNombre(name);
        p.setCodigo(codigo);
        p.setStudyGroup(group);
        p.setFechaIntervencion("2026-08-24");
        if (pre != null) {
            p.setPretest(new TestScore(pre, 12, "2026-08-21T07:45:56", codigo, "codigo", null));
        }
        if (post != null) {
            p.setPostest(new TestScore(post, 12, "2026-08-24T16:19:27", codigo, "codigo", null));
        }
        p.setRubrica(new RubricScore(60.0, 75.0, 4.0, new RubricBlocks(0.79, 0.82, 0.75, 0.83), 9, 13));
        return p;
    }

    private SyncRequest batch() {
        SyncRequest request = new SyncRequest();
        request.setFuente("Drive (prueba)");
        request.setParticipantes(List.of(
                participant("P01", "Ana Maria Sync", "9000001", StudyGroup.EXPERIMENTAL, 9, 11),
                participant("P02", "Beto Luis Prueba Gomez", "9000002", StudyGroup.EXPERIMENTAL, 7, 10),
                participant("P03", "Carla Sin Cuenta", "9000003", StudyGroup.CONTROL, null, 12)));
        return request;
    }

    @Test
    void dryRunReportsWithoutWriting() {
        SyncReportDTO report = syncService.sync(course(), batch(), true);

        Assertions.assertTrue(report.isDryRun());
        Assertions.assertEquals(3, report.getCreados());
        Assertions.assertTrue(repository.findByCourseIdOrderByParticipantCodeAsc(COURSE).isEmpty());
    }

    @Test
    void simaDataTakesPrecedenceAndDriveFillsTheRest() {
        SyncReportDTO report = syncService.sync(course(), batch(), false);

        Assertions.assertEquals(3, report.getCreados());
        Assertions.assertEquals(2, report.getVinculadosUsuarioSima());
        Assertions.assertEquals(1, report.getGrupoDesdeSima());
        Assertions.assertEquals(1, report.getNotaPlataformaDesdeSima());

        StudyParticipant ana = repository.findByCourseIdAndParticipantCode(COURSE, "P01").orElseThrow();
        Assertions.assertEquals("ana.sync@sima.com", ana.getStudentId());
        Assertions.assertEquals(StudyGroup.CONTROL, ana.getStudyGroup());
        Assertions.assertEquals("SIMA_USER", ana.getFuentes().get("grupo"));
        // El pretest es el formulario de Drive; la nota de SIMA va en notaPlataforma
        Assertions.assertEquals(9, ana.getPretest().getPuntaje());
        Assertions.assertEquals("DRIVE", ana.getFuentes().get("pretest"));
        Assertions.assertEquals(2.5, ana.getNotaPlataforma());
        Assertions.assertEquals("SIMA_GRADES", ana.getFuentes().get("notaPlataforma"));
        Assertions.assertEquals("DRIVE", ana.getFuentes().get("postest"));
        Assertions.assertTrue(report.getAdvertencias().stream().anyMatch(w -> w.startsWith("P01: grupo en SIMA")));

        StudyParticipant beto = repository.findByCourseIdAndParticipantCode(COURSE, "P02").orElseThrow();
        Assertions.assertEquals("beto.prueba@sima.com", beto.getStudentId());
        Assertions.assertEquals(StudyGroup.EXPERIMENTAL, beto.getStudyGroup());
        Assertions.assertEquals("DRIVE", beto.getFuentes().get("grupo"));

        StudyParticipant carla = repository.findByCourseIdAndParticipantCode(COURSE, "P03").orElseThrow();
        Assertions.assertNull(carla.getStudentId());
        Assertions.assertNull(carla.getPretest());
        Assertions.assertTrue(report.getAdvertencias().stream().anyMatch(w -> w.startsWith("P03: sin cuenta SIMA")));
    }

    @Test
    void syncIsIdempotentAndNeverOverwrites() {
        syncService.sync(course(), batch(), false);

        SyncRequest changed = batch();
        changed.getParticipantes().get(1).getPostest().setPuntaje(3);
        SyncReportDTO second = syncService.sync(course(), changed, false);

        Assertions.assertEquals(0, second.getCreados());
        Assertions.assertEquals(0, second.getCompletados());
        Assertions.assertEquals(3, second.getSinCambios());
        Assertions.assertEquals(10, repository.findByCourseIdAndParticipantCode(COURSE, "P02").orElseThrow()
                .getPostest().getPuntaje());
        Assertions.assertEquals(3, repository.findByCourseIdOrderByParticipantCodeAsc(COURSE).size());
    }

    @Test
    void missingFieldsAreCompletedOnLaterSync() {
        SyncRequest first = batch();
        first.getParticipantes().get(1).setPostest(null);
        syncService.sync(course(), first, false);
        Assertions.assertNull(repository.findByCourseIdAndParticipantCode(COURSE, "P02").orElseThrow().getPostest());

        SyncReportDTO second = syncService.sync(course(), batch(), false);

        Assertions.assertEquals(1, second.getCompletados());
        Assertions.assertEquals(10, repository.findByCourseIdAndParticipantCode(COURSE, "P02").orElseThrow()
                .getPostest().getPuntaje());
    }

    @Test
    void invalidBatchIsRejectedBeforeWritingAnything() {
        SyncRequest request = batch();
        request.getParticipantes().get(2).getPostest().setPuntaje(13);

        Assertions.assertThrows(IllegalArgumentException.class, () -> syncService.sync(course(), request, false));
        Assertions.assertTrue(repository.findByCourseIdOrderByParticipantCodeAsc(COURSE).isEmpty());
    }
}
