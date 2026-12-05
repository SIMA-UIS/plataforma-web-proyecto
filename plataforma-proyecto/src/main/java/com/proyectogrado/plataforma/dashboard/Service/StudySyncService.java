package com.proyectogrado.plataforma.dashboard.Service;

import com.proyectogrado.plataforma.course.Model.Course;
import com.proyectogrado.plataforma.dashboard.Dto.SyncReportDTO;
import com.proyectogrado.plataforma.dashboard.Dto.SyncRequest;
import com.proyectogrado.plataforma.dashboard.Model.StudyParticipant;
import com.proyectogrado.plataforma.dashboard.Model.TestScore;
import com.proyectogrado.plataforma.dashboard.Repository.StudyParticipantRepository;
import com.proyectogrado.plataforma.simulation.Model.StudyGroup;
import lombok.RequiredArgsConstructor;
import org.bson.Document;
import org.springframework.data.domain.Sort;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.index.Index;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.stereotype.Service;

import java.text.Normalizer;
import java.time.Instant;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.Set;

// Sincroniza los datos del estudio hacia la coleccion study_participants.
// Prioridad de fuentes por cada dato:
//   1. Lo que ya esta en study_participants (nunca se sobreescribe)
//   2. La base de SIMA: user.grupoEstudio para el grupo, la cuenta del
//      estudiante y grades.aulaInvertida (evaluacion dentro de la plataforma)
//   3. El lote de respaldo exportado de Drive (grupo, pretest, postest y rubrica)
// El pretest y el postest son los formularios de Google: en SIMA no existen.
// La nota de aula invertida de SIMA se guarda aparte (notaPlataforma) porque
// es otro instrumento y sus valores no coinciden con los formularios
// Es idempotente: ejecutarla dos veces con el mismo lote no cambia nada
@Service
@RequiredArgsConstructor
public class StudySyncService {

    static final String FUENTE_SIMA_USER = "SIMA_USER";
    static final String FUENTE_SIMA_GRADES = "SIMA_GRADES";
    static final String FUENTE_DRIVE = "DRIVE";
    static final String FUENTE_EXISTENTE = "SIMA_STUDY";

    private static final double NOTA_MAXIMA = 5.0;

    private final StudyParticipantRepository repository;
    private final MongoTemplate mongoTemplate;

    public SyncReportDTO sync(Course course, SyncRequest request, boolean dryRun) {
        String courseId = course.getCourseId();
        List<String> enrolled = course.getStudentIds() == null ? List.of() : course.getStudentIds();
        SyncReportDTO report = new SyncReportDTO();
        report.setCourseId(courseId);
        report.setDryRun(dryRun);
        report.setFuente(request.getFuente());

        List<StudyParticipant> incoming = request.getParticipantes() == null ? List.of() : request.getParticipantes();
        report.setRecibidos(incoming.size());

        if (!dryRun) {
            mongoTemplate.indexOps(StudyParticipant.class).ensureIndex(
                    new Index().on("courseId", Sort.Direction.ASC).on("participantCode", Sort.Direction.ASC)
                            .unique().named("course_participant_idx"));
        }

        // Validacion completa antes de escribir: un lote invalido no deja datos a medias
        incoming.forEach(this::validateSource);

        Set<String> seen = new HashSet<>();
        for (StudyParticipant source : incoming) {
            if (source.getParticipantCode() == null || source.getParticipantCode().isBlank()) {
                report.getAdvertencias().add("Registro sin participantCode ignorado: " + source.getNombre());
                continue;
            }
            if (!seen.add(source.getParticipantCode())) {
                report.getAdvertencias().add(source.getParticipantCode() + ": duplicado en el lote, se ignora la repeticion");
                continue;
            }
            syncOne(courseId, enrolled, source, dryRun, report);
        }
        return report;
    }

    private void syncOne(String courseId, List<String> enrolled, StudyParticipant source, boolean dryRun, SyncReportDTO report) {
        String code = source.getParticipantCode();
        Optional<StudyParticipant> existing = repository.findByCourseIdAndParticipantCode(courseId, code);
        StudyParticipant target = existing.orElseGet(() -> {
            StudyParticipant created = new StudyParticipant();
            created.setCourseId(courseId);
            created.setParticipantCode(code);
            return created;
        });
        boolean isNew = existing.isEmpty();
        List<String> changes = new java.util.ArrayList<>();

        if (target.getNombre() == null && source.getNombre() != null) {
            target.setNombre(source.getNombre().trim());
            changes.add("nombre");
        }
        if (target.getCodigo() == null && source.getCodigo() != null) {
            target.setCodigo(source.getCodigo().trim());
            changes.add("codigo");
        }
        if (target.getFechaIntervencion() == null && source.getFechaIntervencion() != null) {
            target.setFechaIntervencion(source.getFechaIntervencion());
            changes.add("fechaIntervencion");
        }

        // Vinculo con la cuenta SIMA
        Optional<Document> simaUser = findSimaUser(target.getStudentId(), target.getCodigo(), target.getNombre(), enrolled);
        if (simaUser.isPresent()) {
            report.setVinculadosUsuarioSima(report.getVinculadosUsuarioSima() + 1);
            String username = simaUser.get().getString("username");
            if (target.getStudentId() == null) {
                target.setStudentId(username);
                changes.add("studentId");
            }
        } else {
            report.getAdvertencias().add(code + ": sin cuenta SIMA vinculada (codigo " + target.getCodigo() + ")");
        }

        // Grupo: SIMA primero, Drive como respaldo
        if (target.getStudyGroup() == null) {
            StudyGroup simaGroup = simaUser.map(u -> parseGroup(u.get("grupoEstudio"))).orElse(null);
            if (simaGroup != null) {
                target.setStudyGroup(simaGroup);
                target.getFuentes().put("grupo", FUENTE_SIMA_USER);
                report.setGrupoDesdeSima(report.getGrupoDesdeSima() + 1);
                if (source.getStudyGroup() != null && source.getStudyGroup() != simaGroup) {
                    report.getAdvertencias().add(code + ": grupo en SIMA (" + simaGroup + ") difiere de Drive ("
                            + source.getStudyGroup() + "); se conserva el de SIMA");
                }
                changes.add("grupo<-SIMA");
            } else if (source.getStudyGroup() != null) {
                target.setStudyGroup(source.getStudyGroup());
                target.getFuentes().put("grupo", FUENTE_DRIVE);
                changes.add("grupo<-Drive");
            }
        }

        if (target.getPretest() == null && source.getPretest() != null) {
            target.setPretest(source.getPretest());
            target.getFuentes().put("pretest", FUENTE_DRIVE);
            changes.add("pretest<-Drive");
        }

        // Evaluacion de aula invertida respondida dentro de SIMA
        if (target.getNotaPlataforma() == null && target.getStudentId() != null) {
            Double nota = findSimaPlatformGrade(target.getStudentId(), courseId);
            if (nota != null) {
                target.setNotaPlataforma(nota);
                target.getFuentes().put("notaPlataforma", FUENTE_SIMA_GRADES);
                report.setNotaPlataformaDesdeSima(report.getNotaPlataformaDesdeSima() + 1);
                changes.add("notaPlataforma<-SIMA");
            }
        }

        if (target.getPostest() == null && source.getPostest() != null) {
            validateTest(code, "postest", source.getPostest());
            target.setPostest(source.getPostest());
            target.getFuentes().put("postest", FUENTE_DRIVE);
            changes.add("postest<-Drive");
        }

        if (target.getRubrica() == null && source.getRubrica() != null) {
            if (source.getRubrica().getNota() != null
                    && (source.getRubrica().getNota() < 0 || source.getRubrica().getNota() > NOTA_MAXIMA)) {
                throw new IllegalArgumentException(code + ": nota de rubrica fuera de 0-5: " + source.getRubrica().getNota());
            }
            target.setRubrica(source.getRubrica());
            target.getFuentes().put("rubrica", FUENTE_DRIVE);
            changes.add("rubrica<-Drive");
        }

        if (changes.isEmpty()) {
            report.setSinCambios(report.getSinCambios() + 1);
            return;
        }
        if (isNew) {
            report.setCreados(report.getCreados() + 1);
        } else {
            report.setCompletados(report.getCompletados() + 1);
        }
        report.getAcciones().add(code + (isNew ? " creado: " : " completado: ") + String.join(", ", changes));
        if (!dryRun) {
            target.setSincronizadoEn(Instant.now());
            repository.save(target);
        }
    }

    // Busca la cuenta del estudiante en la coleccion user: por username, luego
    // por el campo codigo (agregado para la tesis) y por ultimo por nombre
    // (primer nombre + primer apellido). Por nombre solo se acepta una
    // coincidencia unica; si hay varias, se desempata por inscripcion al curso
    Optional<Document> findSimaUser(String username, String codigo, String nombre, List<String> enrolled) {
        if (username != null) {
            Document byUsername = mongoTemplate.findOne(Query.query(Criteria.where("username").is(username)), Document.class, "user");
            if (byUsername != null) {
                return Optional.of(byUsername);
            }
        }
        if (codigo != null && !codigo.isBlank()) {
            Document byCode = mongoTemplate.findOne(Query.query(Criteria.where("codigo").is(codigo.trim())), Document.class, "user");
            if (byCode != null) {
                return Optional.of(byCode);
            }
        }
        if (nombre == null) {
            return Optional.empty();
        }
        Set<String> nameTokens = new HashSet<>(Arrays.asList(normalize(nombre).split(" ")));
        List<Document> candidates = mongoTemplate.find(Query.query(Criteria.where("role").is("STUDENT")), Document.class, "user")
                .stream()
                .filter(u -> {
                    String first = firstToken(u.getString("firstname"));
                    String last = firstToken(u.getString("lastname"));
                    return first != null && last != null && nameTokens.contains(first) && nameTokens.contains(last);
                })
                .toList();
        if (candidates.size() > 1) {
            // Cuentas duplicadas (ej. con y sin dominio): se prefiere la inscrita en el curso
            candidates = candidates.stream().filter(u -> enrolled.contains(u.getString("username"))).toList();
        }
        return candidates.size() == 1 ? Optional.of(candidates.get(0)) : Optional.empty();
    }

    // Nota de aula invertida registrada en grades.aulaInvertida.grade (escala 0-5, texto)
    private Double findSimaPlatformGrade(String username, String courseId) {
        Document grade = mongoTemplate.findOne(
                Query.query(Criteria.where("studentId").is(username).and("courseId").is(courseId)), Document.class, "grades");
        if (grade == null || !(grade.get("aulaInvertida") instanceof Document aula) || aula.get("grade") == null) {
            return null;
        }
        try {
            double nota = Double.parseDouble(aula.get("grade").toString().replace(',', '.'));
            return nota < 0 || nota > NOTA_MAXIMA ? null : nota;
        } catch (NumberFormatException e) {
            return null;
        }
    }

    private void validateSource(StudyParticipant source) {
        String code = source.getParticipantCode();
        if (source.getPretest() != null) {
            validateTest(code, "pretest", source.getPretest());
        }
        if (source.getPostest() != null) {
            validateTest(code, "postest", source.getPostest());
        }
        if (source.getRubrica() != null && source.getRubrica().getNota() != null
                && (source.getRubrica().getNota() < 0 || source.getRubrica().getNota() > NOTA_MAXIMA)) {
            throw new IllegalArgumentException(code + ": nota de rubrica fuera de 0-5: " + source.getRubrica().getNota());
        }
    }

    private void validateTest(String code, String field, TestScore score) {
        if (score.getPuntaje() == null || score.getMaximo() == null
                || score.getPuntaje() < 0 || score.getMaximo() <= 0 || score.getPuntaje() > score.getMaximo()) {
            throw new IllegalArgumentException(code + ": " + field + " invalido (" + score.getPuntaje() + "/" + score.getMaximo() + ")");
        }
    }

    private StudyGroup parseGroup(Object raw) {
        if (raw == null) {
            return null;
        }
        try {
            return StudyGroup.valueOf(raw.toString().trim().toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException e) {
            return null;
        }
    }

    private String firstToken(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        return normalize(value).split(" ")[0];
    }

    static String normalize(String text) {
        return Normalizer.normalize(text, Normalizer.Form.NFD)
                .replaceAll("\\p{M}", "")
                .toLowerCase(Locale.ROOT)
                .replaceAll("[^a-z0-9 ]", " ")
                .replaceAll("\\s+", " ")
                .trim();
    }
}
