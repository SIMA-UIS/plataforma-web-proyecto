package com.proyectogrado.plataforma.simulation.Repository;

import com.proyectogrado.plataforma.simulation.Model.LearningGain;
import org.springframework.data.mongodb.repository.MongoRepository;

import java.util.List;

public interface LearningGainRepository extends MongoRepository<LearningGain, String> {
    List<LearningGain> findByStudentIdAndCourseId(String studentId, String courseId);
}
