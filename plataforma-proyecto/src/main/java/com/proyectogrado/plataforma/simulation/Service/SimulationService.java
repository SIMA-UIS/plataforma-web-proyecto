package com.proyectogrado.plataforma.simulation.Service;

import com.proyectogrado.plataforma.grade.Model.ClassMoment;
import com.proyectogrado.plataforma.grade.Model.Grade;
import com.proyectogrado.plataforma.grade.Service.GradeService;
import com.proyectogrado.plataforma.simulation.Model.LearningGain;
import com.proyectogrado.plataforma.simulation.Model.SimulationResult;
import com.proyectogrado.plataforma.simulation.Repository.LearningGainRepository;
import lombok.AllArgsConstructor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Locale;
import java.util.Optional;

@Service
@AllArgsConstructor
public class SimulationService {

    // Escala academica de la nota inyectada en Grade (Colombia: 0.0 a 5.0)
    private static final double NOTA_MAXIMA = 5.0;

    @Autowired
    private CodeRedClientService codeRedClientService;

    @Autowired
    private LearningGainService learningGainService;

    @Autowired
    private GradeService gradeService;

    @Autowired
    private LearningGainRepository learningGainRepository;

    // Calcula la ganancia sobre la simulacion mas reciente del estudiante.
    // Code Red devuelve las sesiones en orden de insercion, por lo que la
    // ultima de la lista corresponde al intento mas reciente
    public Optional<LearningGain> getLearningGainForStudent(String studentId) {
        List<SimulationResult> simulations = codeRedClientService.getSimulationsByStudent(studentId);
        if (simulations.isEmpty()) {
            return Optional.empty();
        }
        SimulationResult latest = simulations.get(simulations.size() - 1);
        return Optional.of(learningGainService.calculate(latest));
    }

    // Inyecta la ganancia calculada en el componente Experiencia de Alta Fidelidad
    // (actividadExperiencial) de la entidad Grade, preservando su estructura:
    // solo se escribe el campo grade del ClassMoment, las questions se conservan
    public Optional<Grade> applyLearningGainToGrade(String studentId, String courseId) {
        Optional<LearningGain> learningGain = getLearningGainForStudent(studentId);
        if (learningGain.isEmpty()) {
            return Optional.empty();
        }

        LearningGain gain = learningGain.get();
        gain.setCourseId(courseId);
        learningGainRepository.save(gain);

        Grade grade = gradeService.findByStudentIdAndCourseId(studentId, courseId)
                .orElseGet(() -> {
                    Grade newGrade = new Grade();
                    newGrade.setStudentId(studentId);
                    newGrade.setCourseId(courseId);
                    return newGrade;
                });

        ClassMoment actividadExperiencial = grade.getActividadExperiencial();
        if (actividadExperiencial == null) {
            actividadExperiencial = new ClassMoment();
            grade.setActividadExperiencial(actividadExperiencial);
        }
        actividadExperiencial.setGrade(formatNota(gain.getGananciaTotal()));

        return Optional.of(gradeService.save(grade));
    }

    private String formatNota(double gananciaTotal) {
        return String.format(Locale.US, "%.1f", gananciaTotal * NOTA_MAXIMA);
    }
}
