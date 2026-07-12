package com.proyectogrado.plataforma.simulation.Repository;

import com.proyectogrado.plataforma.simulation.Model.StudyEvaluation;
import org.springframework.data.mongodb.repository.MongoRepository;

import java.util.List;
import java.util.Optional;

public interface StudyEvaluationRepository extends MongoRepository<StudyEvaluation, String> {
    Optional<StudyEvaluation> findByStudentIdAndCourseId(String studentId, String courseId);
    List<StudyEvaluation> findByCourseId(String courseId);
}
