package com.proyectogrado.plataforma.simulation.Repository;

import com.proyectogrado.plataforma.simulation.Model.LearningGain;
import org.springframework.data.mongodb.repository.MongoRepository;

import java.util.List;
import java.util.Optional;

public interface LearningGainRepository extends MongoRepository<LearningGain, String> {
    List<LearningGain> findByStudentIdAndCourseId(String studentId, String courseId);
    Optional<LearningGain> findTopByStudentIdAndCourseIdOrderByFechaCalculoDesc(String studentId, String courseId);
}
