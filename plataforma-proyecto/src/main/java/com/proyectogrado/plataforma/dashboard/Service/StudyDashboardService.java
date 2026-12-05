package com.proyectogrado.plataforma.dashboard.Service;

import com.proyectogrado.plataforma.course.Model.Course;
import com.proyectogrado.plataforma.dashboard.Dto.ComparisonDTO;
import com.proyectogrado.plataforma.dashboard.Dto.CourseDashboardDTO;
import com.proyectogrado.plataforma.dashboard.Dto.GroupSummaryDTO;
import com.proyectogrado.plataforma.dashboard.Dto.IntegrityReportDTO;
import com.proyectogrado.plataforma.dashboard.Dto.StudentDashboardDTO;
import com.proyectogrado.plataforma.dashboard.Model.RubricBlocks;
import com.proyectogrado.plataforma.dashboard.Model.RubricScore;
import com.proyectogrado.plataforma.dashboard.Model.StudyParticipant;
import com.proyectogrado.plataforma.dashboard.Model.TestScore;
import com.proyectogrado.plataforma.dashboard.Repository.StudyParticipantRepository;
import com.proyectogrado.plataforma.simulation.Model.SimulationResult;
import com.proyectogrado.plataforma.simulation.Model.StudyGroup;
import com.proyectogrado.plataforma.simulation.Service.CodeRedClientService;
import com.proyectogrado.plataforma.simulation.Service.LearningGainService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Function;

import static com.proyectogrado.plataforma.dashboard.Service.LearningMetrics.round;

@Service
@RequiredArgsConstructor
public class StudyDashboardService {

    private static final double ITEMS_PRUEBA = 12.0;
    private static final List<String> NIVELES_GANANCIA = List.of("alta", "media", "baja", "sin ganancia");
    private static final List<String> NIVELES_DESEMPENO = List.of("superior", "alto", "basico", "bajo");

    private final StudyParticipantRepository repository;
    private final CodeRedClientService codeRedClientService;
    private final LearningGainService learningGainService;

    // ---------- Nivel individual ----------

    public List<StudentDashboardDTO> listStudents(String courseId, StudyGroup group) {
        List<StudyParticipant> participants = group == null
                ? repository.findByCourseIdOrderByParticipantCodeAsc(courseId)
                : repository.findByCourseIdAndStudyGroupOrderByParticipantCodeAsc(courseId, group);
        return participants.stream().map(p -> toStudentView(p, false)).toList();
    }

    // Acepta el codigo del estudio (P07) o el username de SIMA
    public Optional<StudentDashboardDTO> getStudent(String courseId, String participantOrStudentId, boolean includeTelemetry) {
        return repository.findByCourseIdAndParticipantCode(courseId, participantOrStudentId)
                .or(() -> repository.findByCourseIdAndStudentId(courseId, participantOrStudentId))
                .map(p -> toStudentView(p, includeTelemetry));
    }

    StudentDashboardDTO toStudentView(StudyParticipant p, boolean includeTelemetry) {
        StudentDashboardDTO dto = new StudentDashboardDTO();
        dto.setParticipantCode(p.getParticipantCode());
        dto.setStudentId(p.getStudentId());
        dto.setNombre(p.getNombre());
        dto.setCodigo(p.getCodigo());
        dto.setStudyGroup(p.getStudyGroup());
        dto.setFechaIntervencion(p.getFechaIntervencion());
        dto.setPretest(toScoreView(p.getPretest()));
        dto.setPostest(toScoreView(p.getPostest()));
        dto.setGanancia(toGainView(p.getPretest(), p.getPostest()));
        dto.setRubrica(toRubricView(p.getRubrica()));
        dto.setNotaPlataforma(p.getNotaPlataforma());
        dto.setFuentes(p.getFuentes());

        StudentDashboardDTO.Completitud completitud = new StudentDashboardDTO.Completitud();
        completitud.setPretest(p.getPretest() != null);
        completitud.setPostest(p.getPostest() != null);
        completitud.setRubrica(p.getRubrica() != null);
        completitud.setUsuarioSima(p.getStudentId() != null);
        dto.setCompletitud(completitud);

        if (includeTelemetry && p.getStudyGroup() == StudyGroup.EXPERIMENTAL) {
            dto.setTelemetria(loadTelemetry(p.getStudentId()));
        }
        return dto;
    }

    private StudentDashboardDTO.ScoreView toScoreView(TestScore score) {
        if (score == null) {
            return null;
        }
        StudentDashboardDTO.ScoreView view = new StudentDashboardDTO.ScoreView();
        view.setPuntaje(score.getPuntaje());
        view.setMaximo(score.getMaximo());
        view.setPorcentaje(percentage(score));
        view.setFechaRespuesta(score.getFechaRespuesta());
        return view;
    }

    private StudentDashboardDTO.GainView toGainView(TestScore pre, TestScore post) {
        StudentDashboardDTO.GainView view = new StudentDashboardDTO.GainView();
        if (pre == null || post == null) {
            view.setCalculable(false);
            view.setMotivo(pre == null ? "sin pretest" : "sin postest");
            return view;
        }
        view.setBruta(post.getPuntaje() - pre.getPuntaje());
        Double g = LearningMetrics.hakeGain(pre.getPuntaje(), post.getPuntaje(), post.getMaximo());
        view.setNormalizada(g);
        view.setNivel(LearningMetrics.gainLevel(g));
        view.setCalculable(g != null);
        if (g == null) {
            view.setMotivo("pretest en el puntaje maximo (efecto techo)");
        }
        return view;
    }

    private StudentDashboardDTO.RubricView toRubricView(RubricScore rubric) {
        if (rubric == null) {
            return null;
        }
        StudentDashboardDTO.RubricView view = new StudentDashboardDTO.RubricView();
        view.setNota(rubric.getNota());
        view.setPuntajeBruto(rubric.getPuntajeBruto());
        view.setPuntajeMaximoAplicable(rubric.getPuntajeMaximoAplicable());
        view.setPorcentaje(rubricPercentage(rubric));
        view.setNivelDesempeno(LearningMetrics.performanceLevel(rubric.getNota()));
        view.setBloques(rubric.getBloques());
        view.setHitosCumplidos(rubric.getHitosCumplidos());
        view.setHitosTotales(rubric.getHitosTotales());
        return view;
    }

    private StudentDashboardDTO.TelemetryView loadTelemetry(String studentId) {
        StudentDashboardDTO.TelemetryView view = new StudentDashboardDTO.TelemetryView();
        if (studentId == null) {
            view.setError("participante sin cuenta SIMA vinculada");
            return view;
        }
        try {
            List<SimulationResult> sessions = codeRedClientService.getSimulationsByStudent(studentId);
            view.setDisponible(true);
            view.setSesiones(sessions.size());
            if (!sessions.isEmpty()) {
                SimulationResult latest = sessions.get(sessions.size() - 1);
                view.setUltimaSesion(latest.getFechaSimulacion());
                view.setTiempoTotalSegundos(latest.getTiempoTotal());
                view.setDecisionesMedicas(latest.getDecisionesMedicas() == null ? 0 : latest.getDecisionesMedicas().size());
                view.setGananciaSimulador(round(learningGainService.calculate(latest).getGananciaTotal()));
            }
        } catch (RuntimeException e) {
            // El API de Code Red es externo: su caida no debe tumbar el dashboard
            view.setDisponible(false);
            view.setError("API de Code Red no disponible");
        }
        return view;
    }

    // ---------- Nivel grupal / por curso ----------

    public CourseDashboardDTO courseSummary(Course course) {
        List<StudyParticipant> participants = repository.findByCourseIdOrderByParticipantCodeAsc(course.getCourseId());

        CourseDashboardDTO dto = new CourseDashboardDTO();
        dto.setCourseId(course.getCourseId());
        dto.setCourseName(course.getCourseName());
        List<String> enrolled = course.getStudentIds() == null ? List.of() : course.getStudentIds();
        dto.setInscritosEnCurso(enrolled.size());
        dto.setParticipantesEstudio(participants.size());
        dto.setParticipantesInscritosEnCurso((int) participants.stream()
                .filter(p -> p.getStudentId() != null && enrolled.contains(p.getStudentId())).count());

        Map<StudyGroup, List<StudyParticipant>> byGroup = new EnumMap<>(StudyGroup.class);
        for (StudyGroup group : StudyGroup.values()) {
            byGroup.put(group, participants.stream().filter(p -> p.getStudyGroup() == group).toList());
        }
        Map<StudyGroup, GroupSummaryDTO> groups = new EnumMap<>(StudyGroup.class);
        byGroup.forEach((group, list) -> groups.put(group, groupSummary(group, list)));
        dto.setGrupos(groups);

        List<StudyParticipant> exp = byGroup.get(StudyGroup.EXPERIMENTAL);
        List<StudyParticipant> ctrl = byGroup.get(StudyGroup.CONTROL);
        List<ComparisonDTO> comparisons = new ArrayList<>();
        comparisons.add(compare("pretest_porcentaje", exp, ctrl, p -> percentage(p.getPretest())));
        comparisons.add(compare("postest_porcentaje", exp, ctrl, p -> percentage(p.getPostest())));
        comparisons.add(compare("ganancia_bruta", exp, ctrl, this::rawGain));
        comparisons.add(compare("ganancia_normalizada", exp, ctrl, this::hake));
        comparisons.add(compare("rubrica_nota", exp, ctrl, p -> p.getRubrica() == null ? null : p.getRubrica().getNota()));
        comparisons.add(compare("rubrica_porcentaje", exp, ctrl, p -> rubricPercentage(p.getRubrica())));
        comparisons.add(compare("rubrica_hitos", exp, ctrl, p -> p.getRubrica() == null || p.getRubrica().getHitosCumplidos() == null
                ? null : p.getRubrica().getHitosCumplidos().doubleValue()));
        dto.setComparaciones(comparisons);
        dto.setGeneradoEn(Instant.now());
        return dto;
    }

    GroupSummaryDTO groupSummary(StudyGroup group, List<StudyParticipant> list) {
        GroupSummaryDTO dto = new GroupSummaryDTO();
        dto.setStudyGroup(group);
        dto.setParticipantes(list.size());
        dto.setConPretest((int) list.stream().filter(p -> p.getPretest() != null).count());
        dto.setConPostest((int) list.stream().filter(p -> p.getPostest() != null).count());
        List<StudyParticipant> paired = list.stream().filter(p -> p.getPretest() != null && p.getPostest() != null).toList();
        dto.setPareados(paired.size());
        dto.setConRubrica((int) list.stream().filter(p -> p.getRubrica() != null).count());

        dto.setPretest(LearningMetrics.stats(values(list, p -> score(p.getPretest()))));
        dto.setPostest(LearningMetrics.stats(values(list, p -> score(p.getPostest()))));
        dto.setGananciaBruta(LearningMetrics.stats(values(paired, this::rawGain)));
        dto.setGananciaNormalizada(LearningMetrics.stats(values(paired, this::hake)));

        Double meanPre = LearningMetrics.stats(values(paired, p -> score(p.getPretest()))).getMedia();
        Double meanPost = LearningMetrics.stats(values(paired, p -> score(p.getPostest()))).getMedia();
        dto.setGananciaNormalizadaDelGrupo(LearningMetrics.hakeGainOfMeans(meanPre, meanPost, ITEMS_PRUEBA));

        Map<String, Integer> gainLevels = new LinkedHashMap<>();
        NIVELES_GANANCIA.forEach(level -> gainLevels.put(level, 0));
        paired.forEach(p -> {
            String level = LearningMetrics.gainLevel(hake(p));
            if (level != null) {
                gainLevels.merge(level, 1, Integer::sum);
            }
        });
        dto.setDistribucionNivelGanancia(gainLevels);

        List<RubricScore> rubrics = list.stream().map(StudyParticipant::getRubrica).filter(r -> r != null).toList();
        dto.setRubricaNota(LearningMetrics.stats(rubrics.stream().map(RubricScore::getNota).toList()));
        dto.setRubricaPorcentaje(LearningMetrics.stats(rubrics.stream().map(this::rubricPercentage).toList()));
        dto.setHitos(LearningMetrics.stats(rubrics.stream()
                .map(r -> r.getHitosCumplidos() == null ? null : r.getHitosCumplidos().doubleValue()).toList()));

        Map<String, Double> blocks = new LinkedHashMap<>();
        blocks.put("faseInicial", blockMean(rubrics, RubricBlocks::getFaseInicial));
        blocks.put("farmacologica", blockMean(rubrics, RubricBlocks::getFarmacologica));
        blocks.put("estabilizacion", blockMean(rubrics, RubricBlocks::getEstabilizacion));
        blocks.put("intervencionAvanzada", blockMean(rubrics, RubricBlocks::getIntervencionAvanzada));
        dto.setRubricaBloquesPromedio(blocks);

        Map<String, Integer> performance = new LinkedHashMap<>();
        NIVELES_DESEMPENO.forEach(level -> performance.put(level, 0));
        rubrics.forEach(r -> {
            String level = LearningMetrics.performanceLevel(r.getNota());
            if (level != null) {
                performance.merge(level, 1, Integer::sum);
            }
        });
        dto.setDistribucionNivelDesempeno(performance);
        dto.setNotaPlataforma(LearningMetrics.stats(values(list, StudyParticipant::getNotaPlataforma)));
        return dto;
    }

    private ComparisonDTO compare(String metric, List<StudyParticipant> exp, List<StudyParticipant> ctrl,
                                  Function<StudyParticipant, Double> extractor) {
        List<Double> a = values(exp, extractor);
        List<Double> b = values(ctrl, extractor);
        Double meanA = LearningMetrics.stats(a).getMedia();
        Double meanB = LearningMetrics.stats(b).getMedia();
        Double g = LearningMetrics.hedgesG(a, b);
        return new ComparisonDTO(metric, a.size(), b.size(), meanA, meanB,
                meanA == null || meanB == null ? null : round(meanA - meanB), g, LearningMetrics.effectMagnitude(g));
    }

    // ---------- Integridad ----------

    public IntegrityReportDTO integrity(String courseId) {
        List<StudyParticipant> participants = repository.findByCourseIdOrderByParticipantCodeAsc(courseId);
        IntegrityReportDTO report = new IntegrityReportDTO();
        report.setCourseId(courseId);
        report.setTotalParticipantes(participants.size());
        for (StudyGroup group : StudyGroup.values()) {
            report.getPorGrupo().put(group.name(), (int) participants.stream().filter(p -> p.getStudyGroup() == group).count());
        }
        Map<String, Integer> codes = new HashMap<>();
        for (StudyParticipant p : participants) {
            String id = p.getParticipantCode();
            if (p.getStudyGroup() == null) report.getSinGrupo().add(id);
            if (p.getPretest() == null) report.getSinPretest().add(id);
            if (p.getPostest() == null) report.getSinPostest().add(id);
            if (p.getRubrica() == null) report.getSinRubrica().add(id);
            if (p.getStudentId() == null) report.getSinUsuarioSima().add(id);
            if (p.getCodigo() != null) codes.merge(p.getCodigo(), 1, Integer::sum);
            checkRange(report, id, "pretest", p.getPretest());
            checkRange(report, id, "postest", p.getPostest());
            RubricScore r = p.getRubrica();
            if (r != null) {
                if (r.getNota() == null || r.getNota() < 0 || r.getNota() > 5) {
                    report.getValoresFueraDeRango().add(id + ": rubrica.nota=" + r.getNota());
                }
                if (r.getPuntajeBruto() != null && r.getPuntajeMaximoAplicable() != null && r.getNota() != null) {
                    double expected = 5.0 * r.getPuntajeBruto() / r.getPuntajeMaximoAplicable();
                    if (Math.abs(expected - r.getNota()) > 0.051) {
                        report.getRubricaInconsistente().add(id + ": nota " + r.getNota() + " vs calculada " + round(expected));
                    }
                }
            }
        }
        codes.forEach((code, count) -> {
            if (count > 1) report.getCodigosDuplicados().add(code);
        });
        report.setValido(report.getSinGrupo().isEmpty() && report.getCodigosDuplicados().isEmpty()
                && report.getValoresFueraDeRango().isEmpty() && report.getRubricaInconsistente().isEmpty());
        return report;
    }

    private void checkRange(IntegrityReportDTO report, String id, String field, TestScore s) {
        if (s != null && (s.getPuntaje() == null || s.getMaximo() == null || s.getPuntaje() < 0 || s.getPuntaje() > s.getMaximo())) {
            report.getValoresFueraDeRango().add(id + ": " + field + "=" + s.getPuntaje() + "/" + s.getMaximo());
        }
    }

    // ---------- Utilidades ----------

    private Double hake(StudyParticipant p) {
        if (p.getPretest() == null || p.getPostest() == null) return null;
        return LearningMetrics.hakeGain(p.getPretest().getPuntaje(), p.getPostest().getPuntaje(), p.getPostest().getMaximo());
    }

    private Double rawGain(StudyParticipant p) {
        if (p.getPretest() == null || p.getPostest() == null) return null;
        return (double) (p.getPostest().getPuntaje() - p.getPretest().getPuntaje());
    }

    private Double score(TestScore s) {
        return s == null || s.getPuntaje() == null ? null : s.getPuntaje().doubleValue();
    }

    private Double percentage(TestScore s) {
        if (s == null || s.getPuntaje() == null || s.getMaximo() == null || s.getMaximo() == 0) return null;
        return round((double) s.getPuntaje() / s.getMaximo());
    }

    private Double rubricPercentage(RubricScore r) {
        if (r == null || r.getPuntajeBruto() == null || r.getPuntajeMaximoAplicable() == null || r.getPuntajeMaximoAplicable() == 0) {
            return null;
        }
        return round(r.getPuntajeBruto() / r.getPuntajeMaximoAplicable());
    }

    private Double blockMean(List<RubricScore> rubrics, Function<RubricBlocks, Double> extractor) {
        return LearningMetrics.stats(rubrics.stream()
                .map(r -> r.getBloques() == null ? null : extractor.apply(r.getBloques())).toList()).getMedia();
    }

    private List<Double> values(List<StudyParticipant> list, Function<StudyParticipant, Double> extractor) {
        return list.stream().map(extractor).filter(v -> v != null).toList();
    }
}
